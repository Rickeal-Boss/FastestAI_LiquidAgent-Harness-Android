package com.rickeal.liquidharness.feature.tools

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.rickeal.liquidharness.core.model.safeCutChars
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 沙箱文件浏览的**数据层**（状态 / ViewModel / 文件系统读写）。与 [SandboxFilesScreen] 拆成两个文件
 * 只为守 G10（单文件 ≤600 行）与 G11（方法 ≤120 行）：这一半全是 IO 与状态，那一半全是 Compose，
 * 两者没有共享的私有符号。
 */

/** 沙箱目录中的一项。目录的 [sizeBytes] 恒为 0（不递归统计，见 [listDir]）。 */
data class SandboxEntry(
    val name: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModifiedMillis: Long,
)

/** 一次应用内预览。[text] 为 null ⇒ 不是文本 / 读不出来，界面只说明不支持预览。 */
data class SandboxPreview(
    val name: String,
    val text: String?,
    val truncated: Boolean,
    val sizeBytes: Long,
    val lastModifiedMillis: Long,
)

/** 读 / 删失败的原因码（中文文案由 strings.xml 映射，本模块禁中文字面量）。 */
enum class SandboxError { READ, DELETE }

/**
 * 树中的一个**可见**节点。[path] 是从沙箱根起的相对段（含自身名，空 = 根，故节点永不为空）。
 * 只存相对段、不存绝对路径：状态可以整份丢进日志排查而不会泄漏应用私有目录的绝对位置，
 * 也让「越界判定」在 IO 侧只有两处闸（[SandboxFilesViewModel.resolve] 与 `listDir` 的
 * canonical 前缀判定），任何路径消费都必须经过其中之一。
 */
data class SandboxTreeNode(
    val path: List<String>,
    val entry: SandboxEntry,
    /** 根层子节点 depth=0；每深一层 +1（UI 只拿它算左缩进）。 */
    val depth: Int,
    /** 目录是否展开。文件恒 false（没有「展开一个文件」这回事）。 */
    val expanded: Boolean,
)

/**
 * 沙箱浏览状态。[nodes] 是**扁平化后的可见节点序列**（深度优先、父在子前）而不是树对象：
 * `LazyColumn` 要的就是一维列表，把树摊平放在纯函数里也才能用 JVM 单测钉住顺序与截断。
 * [capped] 表示触达 [MAX_VISIBLE_NODES]（界面必须说清「还有更多，折叠后再看」）。
 */
data class SandboxUiState(
    val nodes: List<SandboxTreeNode> = emptyList(),
    val loading: Boolean = false,
    val error: SandboxError? = null,
    val preview: SandboxPreview? = null,
    val capped: Boolean = false,
    /** W213：删除在途——删除确认键据它禁用（IO 慢于退场动画时防重开弹窗二次确认）。 */
    val deleting: Boolean = false,
)

/**
 * 一次最多渲染多少个可见节点。300 ≈ 一屏能滚到底的量级：再大的目录树（模型可能写出上千个文件的
 * `node_modules` 式结构）一次性摊平会同时吃掉「重组开销」与「用户的耐心」。触顶**不是错误**，
 * 界面提示折叠即可；超过上限的部分**仍然在缓存里**（[SandboxFilesViewModel.children]），折叠后照样能展开。
 */
internal const val MAX_VISIBLE_NODES = 300

/** 预览字符上限：够看清是什么文件，又不至于把弹窗撑成阅读器。 */
internal const val PREVIEW_LIMIT_CHARS = 8000

/**
 * 可应用内预览的扩展名。**白名单**：黑名单会把 `.log` / 无扩展名的日志漏出去。
 * `internal` 而非 private：[SandboxShare.sandboxMime] 要复用同一张表 —— 分享与预览对
 * 「什么是文本」必须同口径，各抄一份表迟早会漂。**表内容一个字都没改**（22 项），只放开了可见性。
 */
internal val TEXT_EXTENSIONS = setOf(
    "txt", "md", "markdown", "json", "jsonl", "csv", "tsv", "xml", "yml", "yaml",
    "kt", "java", "js", "ts", "py", "sh", "html", "css", "log", "ini", "toml", "properties",
)

/**
 * 把「根层列表 + 每个已展开目录的缓存子项 + 展开集合」扁平化成可见节点序列。深度优先、父节点在子节点
 * **之前**（`LazyColumn` 逐行渲染，子项必须紧跟父项，否则缩进表达的层级关系会与视觉顺序矛盾）。
 * 排序语义由调用方保证：`entries` 必须已经是 [listDir] 的顺序（目录在前、名字升序）；本函数刻意
 * **不再排序**——排序只有一个实现，才不会两处漂移。触达 [cap] ⇒ 立刻停手并返回 `capped=true`
 * （目录树可能有上千个兄弟，「先摊完再截断」等于白跑）；`cap` 可注入，单测才能在 3 个节点上验证截断。
 * @return `(可见节点, 是否被截断)`。
 */
internal fun flattenTree(
    rootEntries: List<SandboxEntry>,
    children: Map<List<String>, List<SandboxEntry>>,
    expanded: Set<List<String>>,
    cap: Int = MAX_VISIBLE_NODES,
): Pair<List<SandboxTreeNode>, Boolean> {
    val out = ArrayList<SandboxTreeNode>(minOf(cap, 64))
    var capped = false
    // 局部递归：任何一层触顶都让整轮遍历停下，靠 out.size 判定而非递归返回值，父层不会把「子层已触顶」误当成「继续加兄弟」。
    fun visit(entries: List<SandboxEntry>, parent: List<String>, depth: Int) {
        for (entry in entries) {
            if (out.size >= cap) {
                capped = true
                return
            }
            val path = parent + entry.name
            val open = entry.isDirectory && path in expanded
            out += SandboxTreeNode(
                path = path,
                entry = entry,
                depth = depth,
                expanded = open,
            )
            if (open) visit(children[path].orEmpty(), path, depth + 1)
        }
    }
    visit(rootEntries, emptyList(), 0)
    return out to capped
}

/**
 * 展开这个目录时要不要发一次 IO。缓存命中即「不要」—— 折叠只从 [flattenTree] 的 `expanded` 集合里
 * 移除、**不清缓存**，所以「折叠再展开」不该再读一次盘（同一屏里反复点开合不该产生 IO 抖动）；
 * 只有 [SandboxFilesViewModel.refresh] / `delete` 会主动丢弃缓存。抽成纯函数是为了让这条「缓存语义」
 * 能被单测直接钉住（VM 需要协程 + 真实文件系统才能测）。
 */
internal fun needsLoad(
    children: Map<List<String>, List<SandboxEntry>>,
    path: List<String>,
): Boolean = path !in children

/**
 * 沙箱浏览的 ViewModel。[sandboxRoot] 由 `:app` 组装导航时以 **suspend provider** 传入（`AppContainer`
 * 的数据目录下 `sandboxes/<sid>/workspace`）。本模块**刻意不依赖 `:core-data`**（见 `feature-tools/build.gradle.kts`
 * 的模块边界注释），所以这里只认一个挂起取根的 lambda——也就顺带让本类可以在 JVM 单测里用临时目录直接构造。
 * W118（外审 P1 收口）：provider 是 suspend——首次取根前先等会话引导收口（冷启指针未拨定不得读 `default`
 * 沙箱根），与 W117 工具页 `ToolsViewModel` 的 `registryProvider` 同一条纪律。根在 [refresh] 的 IO 段内
 * 解析后缓存为 [root]，VM 生命周期内不再漂移（沙箱是 Agent 随时在写的目录，但根本身按会话固定）。
 * 能力边界：列一层目录、**按需**列已展开的子目录、读一个文件的前 N 字符、删一项。**不做递归扫描**——
 * 沙箱里可能有模型写出的深层目录树，递归统计会把「打开这一页」变成全盘遍历；[children] 只在用户真正
 * 展开某个目录时才填那一层。失败一律折成 [SandboxError] 原因码，不抛给界面：读不到目录时必须能说清
 * 「是读不了」而不是「0 项」（后者会被读成「沙箱被清空了」）。
 */
class SandboxFilesViewModel(private val sandboxRoot: suspend () -> File) : ViewModel() {

    private val _state = MutableStateFlow(SandboxUiState())
    val state: StateFlow<SandboxUiState> = _state.asStateFlow()

    /**
     * 沙箱根（首次 [refresh] 时由 [sandboxRoot] 解析；VM 生命周期内不变）。`@Volatile`：
     * [refresh] 在 viewModelScope 写、UI 线程读（[fileFor] 分享用）；挂起解析完成前为 `default`
     * 兜底（与 `ActiveSessionRegistry` 初值语义一致 —— 引导失败 settle 兜底路径读到它 = 旧行为，不崩）。
     */
    @Volatile private var root: File = File("sandbox-pending")

    /** 目录 → 该层子项。key 是**相对沙箱根**的段（根层 = 空 list）。展开过才存在。 */
    private val children = mutableMapOf<List<String>, List<SandboxEntry>>()

    /** 当前展开的目录集合（只放目录，文件的 path 永远进不来）。 */
    private val expanded = mutableSetOf<List<String>>()

    init {
        refresh()
    }

    /**
     * 重读**根层**并丢弃全部缓存。刷新按钮的语义是「外面可能变了」：子目录缓存与展开集合一起清，
     * 否则模型刚写进去的深层文件会藏在旧缓存后面；展开态一并收起是代价，但它诚实——刷新后不假装
     * 还记得你展开过什么。W118：取根经 [sandboxRoot]（suspend——等会话引导收口）在**协程体内**完成
     * （`ioOrNull` 的 lambda 非挂起，provider 不得塞进去）；失败降级 READ，与目录读失败同态。门闩未开前不触任何目录读取。
     */
    fun refresh() = viewModelScope.launch {
        _state.update { it.copy(loading = true, error = null) }
        children.clear()
        expanded.clear()
        root = try {
            sandboxRoot()
        } catch (c: CancellationException) {
            throw c
        } catch (t: Throwable) {
            rebuild(error = SandboxError.READ)
            return@launch
        }
        val entries = ioOrNull { listDir(root, root) }
        if (entries == null) {
            rebuild(error = SandboxError.READ)
        } else {
            children[emptyList()] = entries
            rebuild()
        }
    }

    /**
     * 展开 / 折叠一个目录。文件调用是 no-op（界面只给目录画箭头）。读失败**不展开**：留一个展开了但
     * 空着的目录比报错更糟——用户会以为那目录真没东西。W91 审查 P2-5 双击竞态守卫：两次点击都在
     * 第一次 IO 返回前读到旧 `expanded`，会并发两次读盘且最终态与最后一次点击意图相反；in-flight
     * 集合把同一路径的第二次点击挡在门外（`finally` 保证协程取消也清理）。
     */
    private val toggling = mutableSetOf<List<String>>()

    fun toggle(node: SandboxTreeNode) = viewModelScope.launch {
        if (!node.entry.isDirectory) return@launch
        if (!toggling.add(node.path)) return@launch
        try {
            if (expanded.remove(node.path)) {
                rebuild()
                return@launch
            }
            if (needsLoad(children, node.path)) {
                val entries = ioOrNull { listDir(root, dirOf(node.path)) }
                if (entries == null) {
                    rebuild(error = SandboxError.READ)
                    return@launch
                }
                children[node.path] = entries
            }
            expanded.add(node.path)
            rebuild()
        } finally {
            toggling.remove(node.path)
        }
    }

    fun onPreview(node: SandboxTreeNode) = viewModelScope.launch {
        // W181：resolve 的 canonicalFile 是磁盘 IO —— 与 readPreview 一起收进 ioOrNull（IO 段）。
        val file = ioOrNull { resolve(node.path.dropLast(1), node.entry.name) }
        if (file == null) {
            _state.update { it.copy(error = SandboxError.READ) }
            return@launch
        }
        val preview = ioOrNull { readPreview(file, node.entry) }
        _state.update { it.copy(preview = preview) }
    }

    fun dismissPreview() {
        _state.update { it.copy(preview = null) }
    }

    /**
     * 删除一项，然后重读**它所在的那一层**（不整树 refresh：用户展开的其它分支不该因为删了
     * 一个文件而全部收起）。顺手清掉被删项的整棵子树缓存 —— 删掉目录后再在同名位置出现新目录时，
     * 复用一个已经失效的 children 缓存会显示「本来不存在」的内容。
     */
    fun delete(node: SandboxTreeNode) = viewModelScope.launch {
        // W214：在途互斥早退（防连点 / 重开弹窗二次确认）。
        if (_state.value.deleting) return@launch
        // W213：删除在途置位 + finally 收口（viewModelScope 取消也复位，不 catch CE）——
        // 与 MCP / 记忆 / 端点两屏的 deleting 守卫同型。
        _state.update { it.copy(deleting = true) }
        try {
            val removed = ioOrNull { resolve(node.path.dropLast(1), node.entry.name)?.delete() } == true
            if (!removed) {
                rebuild(error = SandboxError.DELETE)
                return@launch
            }
            val parent = node.path.dropLast(1)
            forgetSubtree(node.path)
            children.remove(parent)
            if (parent.isEmpty() || parent in expanded) {
                ioOrNull { listDir(root, dirOf(parent)) }?.let { children[parent] = it }
            }
            rebuild()
        } finally {
            _state.update { it.copy(deleting = false) }
        }
    }

    /**
     * 取节点的真实文件（分享用）。与 [onPreview] 同一条 `resolve` 路径（canonical 越界判定），
     * 越界返回 null；调用方（分享出口）必须把 null 当失败提示，不得静默。注：`canonicalFile`
     * 会做一次文件系统解析（量级：几段路径，无递归），当前在点击线程调用；若将来开 StrictMode
     * 磁盘读罚则需改为 suspend + IO。
     */
    fun fileFor(node: SandboxTreeNode): File? = resolve(node.path.dropLast(1), node.entry.name)

    /**
     * 解析并**做 canonical 越界判定**；不在沙箱根之下返回 null。🔴 W54 · P1-2：旧实现只做字符串拼路径，
     * 而 `listDir` 已有 canonical 校验 ⇒ 同一份沙箱，工具侧封死、浏览 / 预览侧开旁路（`adb push` 一个
     * 符号链接就能把应用私有文件读上屏）。判定必须与 `SandboxPath` 工具侧同型：`canonicalFile` +
     * `base + File.separator` 边界（裸 `startsWith` 会让 `/sandbox-evil` 通过）。
     */
    private fun resolve(path: List<String>, name: String): File? {
        val base = root.canonicalFile
        val target = File(path.fold(root) { dir, segment -> File(dir, segment) }, name).canonicalFile
        return if (target.path == base.path || target.path.startsWith(base.path + File.separator)) {
            target
        } else {
            null
        }
    }

    /** 相对段 → 沙箱根下的 `File`。只做拼接；越界判定仍由 [listDir] / [resolve] 负责。 */
    private fun dirOf(path: List<String>): File =
        path.fold(root) { dir, segment -> File(dir, segment) }

    /** 丢掉 [path] 自身及其所有后代的缓存（删除后才需要：那些 key 已不可能再被展开到）。 */
    private fun forgetSubtree(path: List<String>) {
        children.keys.removeAll { it.size >= path.size && it.subList(0, path.size) == path }
        expanded.removeAll { it.size >= path.size && it.subList(0, path.size) == path }
    }

    /**
     * 用当前 [children] / [expanded] 重算可见节点并写回状态。[error] / [loading] 显式传：
     * 成功路径一律清错（`rebuild()`），失败路径把原因码带进来 —— 否则「上次读失败」的红字
     * 会一直挂在一棵正常的树上。[preview] 不动：重算树不该顺手关掉用户正在看的预览弹层。
     */
    private fun rebuild(error: SandboxError? = null, loading: Boolean = false) {
        val (nodes, capped) = flattenTree(children[emptyList()].orEmpty(), children, expanded)
        _state.update {
            it.copy(nodes = nodes, capped = capped, loading = loading, error = error)
        }
    }

    class Factory(private val sandboxRoot: suspend () -> File) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            SandboxFilesViewModel(sandboxRoot) as T
    }
}

/**
 * 列**一层**目录，按「目录在前、名字升序」排序（顺序稳定，用户下次进来位置不变）。
 * 🔒 越界防护：目标目录 canonical 化后必须仍在沙箱根之下，否则当空目录返回 —— 沙箱里的
 * 符号链接可以指向根外（模型写不出来，但用户 `adb push` 可以），浏览面不该成为走出沙箱的
 * 通道。隐藏文件（`.` 开头）不列 —— 与 `file_list` 工具同口径。
 */
private fun listDir(root: File, dir: File): List<SandboxEntry> {
    val canonical = dir.canonicalFile
    val rootPath = root.canonicalFile.path
    // 裸 startsWith 会让 /sandbox-evil 这类兄弟目录前缀通过（工具侧 SandboxPath 的注释同款）。
    if (canonical.path != rootPath && !canonical.path.startsWith(rootPath + File.separator)) {
        return emptyList()
    }
    return canonical.listFiles().orEmpty()
        .filterNot { it.name.startsWith(".") }
        .map {
            SandboxEntry(
                name = it.name,
                isDirectory = it.isDirectory,
                sizeBytes = if (it.isDirectory) 0L else it.length(),
                lastModifiedMillis = it.lastModified(),
            )
        }
        .sortedWith(compareByDescending<SandboxEntry> { it.isDirectory }.thenBy { it.name.lowercase() })
}

/** 文本文件白名单判定。目录永远不可预览。 */
internal fun isPreviewable(entry: SandboxEntry): Boolean =
    !entry.isDirectory && entry.name.substringAfterLast('.', "").lowercase() in TEXT_EXTENSIONS

/**
 * 读前 [PREVIEW_LIMIT_CHARS] 个字符（多读 1 个用来判「是否被截断」）。用 `reader.read(CharArray)`
 * 而不是 `readText()`：后者会把整个文件读进内存 —— 沙箱里一个 50MB 的日志就能把预览变成 OOM。
 * 非法 UTF-8 由 reader 替换为 U+FFFD（`InputStreamReader` 默认行为），不抛异常；真抛（IO 错）
 * 时按「不是文本」处理，比崩掉诚实。
 */
private fun readPreview(file: File, entry: SandboxEntry): SandboxPreview {
    val meta = SandboxPreview(
        name = entry.name,
        text = null,
        truncated = false,
        sizeBytes = entry.sizeBytes,
        lastModifiedMillis = entry.lastModifiedMillis,
    )
    if (!isPreviewable(entry)) return meta
    val head = runCatching { readPreviewHead(file) }.getOrNull() ?: return meta
    return meta.copy(text = head.first, truncated = head.second)
}

/**
 * 读前 [PREVIEW_LIMIT_CHARS] 个字符，返回「文本 + 是否被截断」。`internal` 而非 private：
 * 截断判据是这一屏唯一会**静默出错**的地方（少截一个字符没人看得出来，多读整个文件就是 OOM），
 * 必须能在 JVM 单测里直接钉住。
 */
internal fun readPreviewHead(file: File): Pair<String, Boolean> = file.reader().use { reader ->
    val buffer = CharArray(PREVIEW_LIMIT_CHARS + 1)
    var total = 0
    while (total < buffer.size) {
        val read = reader.read(buffer, total, buffer.size - total)
        if (read <= 0) break
        total += read
    }
    if (total > PREVIEW_LIMIT_CHARS) {
        safeCutChars(buffer.concatToString(0, PREVIEW_LIMIT_CHARS), PREVIEW_LIMIT_CHARS) to true
    } else {
        buffer.concatToString(0, total) to false
    }
}

/** 协程内 IO 的失败降级。**必须显式重抛 [CancellationException]**（AGENTS §五.4）。 */
private suspend fun <T> ioOrNull(block: () -> T): T? = try {
    withContext(Dispatchers.IO) { block() }
} catch (c: CancellationException) {
    throw c
} catch (t: Throwable) {
    null
}

/** 文件大小。只用 ASCII 单位，中文由 UI 承担（本模块禁中文字面量）。 */
internal fun formatBytes(bytes: Long): String = when {
    bytes < 1024L -> bytes.toString() + " B"
    bytes < 1024L * 1024L -> (bytes / 1024L).toString() + " KB"
    else -> String.format(Locale.US, "%.1f MB", bytes / 1024.0 / 1024.0)
}

internal fun formatTime(millis: Long): String =
    SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(millis))
