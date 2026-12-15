package to.sava.legirss.ui

import to.sava.legirss.feed.FeedCandidate
import to.sava.legirss.html.HtmlBlock
import to.sava.legirss.model.AppSettings
import to.sava.legirss.model.ArticleCount
import to.sava.legirss.model.ArticleRow
import to.sava.legirss.model.ArticleState
import to.sava.legirss.model.NodeKind
import to.sava.legirss.model.TreeNode
import to.sava.legirss.ui.component.TreeDropPlace
import to.sava.legirss.ui.component.TreeIcon
import to.sava.legirss.ui.component.TreeRow
import to.sava.legirss.update.UpdateProgress

/** ツリーで選んでいるもの。 */
sealed interface NodeSelection {
    /** 先頭の「全ての記事」。 */
    data object All : NodeSelection

    data class Node(val id: Long) : NodeSelection
}

enum class StateFilter(val label: String) {
    ALL("全て"),
    UNREAD("未読"),
    READ("既読"),
    ;

    fun accepts(state: ArticleState): Boolean = when (this) {
        ALL -> true
        UNREAD -> state == ArticleState.UNREAD
        READ -> state == ArticleState.READ
    }
}

/**
 * 一覧の列。
 *
 * @param hideable 利用者が隠せるか。状態の印とタイトルは、一覧として読めるよう常に出す。
 */
enum class ArticleColumn(val title: String, val hideable: Boolean = true) {
    STATE("", hideable = false),
    DATE("更新日"),
    FETCHED("取得日"),
    TITLE("タイトル", hideable = false),
    CHANNEL("チャンネル"),
    CATEGORY("カテゴリ"),
    AUTHOR("作者"),
}

/**
 * 一覧の並べ替え。既定は閲覧状況順（未読が先）で、同じ状況の中は新しい順。
 * 同じ状況の中では、取得日より後の日時を取得日として並べる。
 */
data class ArticleSort(
    val column: ArticleColumn = ArticleColumn.STATE,
    val descending: Boolean = false,
) {
    /** 同じ列を選んだら向きを反転し、別の列を選んだら向きはそのままにする。 */
    fun toggledBy(clicked: ArticleColumn): ArticleSort =
        if (clicked == column) copy(descending = !descending) else copy(column = clicked)
}

/** 記事からクリップボードへ写す内容。 */
enum class CopyContent {
    URL,
    TITLE,
    TITLE_AND_URL,
}

/** 表示用に解釈した記事の本文。 */
data class ArticleContent(
    val articleId: Long,
    val blocks: List<HtmlBlock>,
)

/** 画面の手前に出して、入力や確認を求めるダイアログ。 */
sealed interface DialogState {
    /** チャンネルの追加。 */
    data class AddChannel(
        /** 入力された URL を確かめている最中か。 */
        val busy: Boolean = false,
        val message: String? = null,
        /** 入力されたページが案内していたフィード。ここから選ばせる。 */
        val candidates: List<FeedCandidate> = emptyList(),
        /** 登録済みだと知らせたフィードの URL。同じフィードをもう一度指定されたら、重ねて登録する。 */
        val duplicateUrl: String? = null,
    ) : DialogState

    /** 1 行の文字の入力。 */
    data class EditText(
        val target: EditTarget,
        /** 開いたときに入力欄へ入れておく文字。 */
        val initialText: String,
    ) : DialogState

    /** 設定の変更。 */
    data object Settings : DialogState

    /** ノードの削除の確認。 */
    data class ConfirmDelete(
        val nodeId: Long,
        val name: String,
        val kind: NodeKind,
    ) : DialogState
}

/** 入力した文字を何に使うか。 */
sealed interface EditTarget {
    /** 新しく作るグループの名前。 */
    data object NewGroup : EditTarget

    data class NodeName(val nodeId: Long) : EditTarget

    data class FeedUrl(val channelId: Long) : EditTarget
}

data class MainUiState(
    val treeRows: List<TreeRow<NodeSelection>> = emptyList(),
    val selectedNode: NodeSelection = NodeSelection.All,
    val selectedNodeName: String = ALL_ARTICLES_LABEL,
    val selectedNodeCount: ArticleCount = ArticleCount.ZERO,
    /** 全チャンネルを合わせた記事数。 */
    val totalCount: ArticleCount = ArticleCount.ZERO,
    val articles: List<ArticleRow> = emptyList(),
    /** 表示している記事の位置。 */
    val selectedArticleIndex: Int? = null,
    /** まとめて操作するために印を付けた記事。空なら、操作は表示している記事だけに及ぶ。 */
    val markedArticleIds: Set<Long> = emptySet(),
    /** 範囲で印を付けたときの、範囲の終わりの位置。範囲で付けていなければ null。 */
    val markRangeEndIndex: Int? = null,
    val channelNames: Map<Long, String> = emptyMap(),
    val filter: StateFilter = StateFilter.ALL,
    val sort: ArticleSort = ArticleSort(),
    /** 選んでいる記事の本文。読み出しが済むまでと、記事を選んでいない間は null。 */
    val articleContent: ArticleContent? = null,
    /** 実行中の更新の進み具合。実行していなければ null。 */
    val updateProgress: UpdateProgress? = null,
    /** 直近の更新の結果など、ステータスバーに出すメッセージ。 */
    val statusMessage: String? = null,
    /** 値が変わるたびに、記事の一覧へフォーカスを移す。 */
    val listFocusRequest: Int = 0,
    /**
     * 一覧を並べ直すたびに変わる値。変わったら、一覧の表示を、読み始める記事が見える位置へ移す。
     * 未読が無ければ、表示している記事が見える位置へ移す。
     */
    val listArrangement: Int = 0,
    /**
     * 一覧の外のキー操作（Space など）で記事を選ぶたびに変わる値。
     * 変わったら、一覧の中のキーで選択を動かしたときと同じく、選んだ記事が見える位置へ一覧の表示を移す。
     */
    val selectionRevealRequest: Int = 0,
    /** 手前に出しているダイアログ。出していなければ null。 */
    val dialog: DialogState? = null,
    val settings: AppSettings = AppSettings(),
) {
    val selectedArticle: ArticleRow? get() = selectedArticleIndex?.let(articles::getOrNull)

    /** 状態の変更・削除・コピーなどの操作が及ぶ記事。印を付けた記事があればそれら、無ければ表示している記事。 */
    val targetArticles: List<ArticleRow>
        get() = if (markedArticleIds.isEmpty()) listOfNotNull(selectedArticle) else articles.filter { it.id in markedArticleIds }

    /**
     * 一覧で一番下にある未読の記事の位置。未読が無ければ null。
     *
     * 既定の並びでは未読が新しい順に上へ集まるので、これが読み始める記事（一番古い未読）になる。
     * 日時が同じ記事が並んでいても迷わないよう、日時ではなく一覧での位置で決める。
     */
    val lastUnreadIndex: Int?
        get() = articles.indexOfLast { it.state == ArticleState.UNREAD }.takeIf { it >= 0 }
}

/** 未読なら既読、既読なら未読。 */
fun ArticleState.toggled(): ArticleState = when (this) {
    ArticleState.UNREAD -> ArticleState.READ
    ArticleState.READ -> ArticleState.UNREAD
}

/** 購読状況の絞り込みを 全て → 未読 → 既読 → 全て の順で 1 つ進めた値。 */
fun StateFilter.next(): StateFilter = StateFilter.entries[(ordinal + 1) % StateFilter.entries.size]

const val ALL_ARTICLES_LABEL = "全ての記事"

/** ノードの移動先。[index] は、移すノードを除いた兄弟の並びでの位置。 */
data class MoveDestination(
    /** 移動先の親。最上位なら null。 */
    val parentId: Long?,
    val index: Int,
)

/** ツリーの構造から、表示用の行と記事数を求める。 */
class TreeModel(
    nodes: List<TreeNode>,
    private val channelCounts: Map<Long, ArticleCount>,
) {
    private val byId = nodes.associateBy { it.id }
    private val childrenByParent = nodes.groupBy { it.parentId }.mapValues { (_, children) -> children.sortedBy { it.position } }
    private val countsById = mutableMapOf<Long, ArticleCount>()

    val totalCount: ArticleCount = topLevel().fold(ArticleCount.ZERO) { total, node -> total + countOf(node) }

    val channelNames: Map<Long, String> = nodes.filter { it.kind == NodeKind.CHANNEL }.associate { it.id to it.name }

    fun nameOf(selection: NodeSelection): String = when (selection) {
        NodeSelection.All -> ALL_ARTICLES_LABEL
        is NodeSelection.Node -> byId[selection.id]?.name.orEmpty()
    }

    fun countOf(selection: NodeSelection): ArticleCount = when (selection) {
        NodeSelection.All -> totalCount
        is NodeSelection.Node -> byId[selection.id]?.let(::countOf) ?: ArticleCount.ZERO
    }

    fun nodeOf(selection: NodeSelection): TreeNode? = (selection as? NodeSelection.Node)?.let { byId[it.id] }

    /**
     * [selection] を選んでいるときに足すノードの親。最上位に足すなら null。
     *
     * グループを選んでいればその中に、チャンネルを選んでいればそれと同じ親の下に足す。
     */
    fun parentForNewNode(selection: NodeSelection): Long? =
        nodeOf(selection)?.let { node -> if (node.kind == NodeKind.GROUP) node.id else node.parentId }

    /**
     * [source] のノードを [target] の行の [place] へ落としたときの移動先。移せない組み合わせなら null。
     *
     * 「全ての記事」へ落としたら最上位の末尾に、チャンネルの中へ落としたらそのチャンネルの直後に置く。
     * 自分自身と、自分の配下へは移せない。
     */
    fun moveDestination(source: NodeSelection, target: NodeSelection, place: TreeDropPlace): MoveDestination? {
        val moving = nodeOf(source) ?: return null
        val targetNode = nodeOf(target) ?: return MoveDestination(parentId = null, index = (topLevel() - moving).size)
        if (targetNode.id == moving.id) return null
        val intoGroup = place == TreeDropPlace.INTO && targetNode.kind == NodeKind.GROUP
        val parentId = if (intoGroup) targetNode.id else targetNode.parentId
        if (isSelfOrDescendant(parentId, ancestorId = moving.id)) return null
        val siblings = childrenByParent[parentId].orEmpty() - moving
        val index = when {
            intoGroup -> siblings.size
            place == TreeDropPlace.BEFORE -> siblings.indexOf(targetNode)
            else -> siblings.indexOf(targetNode) + 1
        }
        return MoveDestination(parentId, index)
    }

    /** [nodeId] が [ancestorId] 自身か、その配下にあるか。 */
    private fun isSelfOrDescendant(nodeId: Long?, ancestorId: Long): Boolean =
        generateSequence(nodeId) { byId[it]?.parentId }.any { it == ancestorId }

    /** 登録されている全てのチャンネルのフィードの URL。 */
    val feedUrls: Set<String> = nodes.mapNotNull { it.channel?.feedUrl }.toSet()

    /** [feedUrl] のフィードを購読するチャンネルが登録されているか。 */
    fun hasFeed(feedUrl: String): Boolean = feedUrl in feedUrls

    /** [selection] の配下にあるチャンネルの ID。「全ての記事」なら null（絞り込まない）。 */
    fun channelIdsUnder(selection: NodeSelection): List<Long>? = when (selection) {
        NodeSelection.All -> null
        is NodeSelection.Node -> byId[selection.id]?.let(::channelsUnder).orEmpty()
    }

    /**
     * 表示用の行を、開いているノードの子だけをたどって作る。
     *
     * @param updating いま更新している最中のチャンネル。アイコンで示す。
     */
    fun rows(expanded: Set<NodeSelection>, updating: Set<Long> = emptySet()): List<TreeRow<NodeSelection>> = buildList {
        val rootExpanded = NodeSelection.All in expanded
        add(
            TreeRow(
                key = NodeSelection.All,
                depth = 0,
                label = labelOf(ALL_ARTICLES_LABEL, totalCount),
                bold = totalCount.unread > 0,
                icon = TreeIcon.ALL,
                expandable = topLevel().isNotEmpty(),
                expanded = rootExpanded,
            ),
        )
        if (rootExpanded) topLevel().forEach { addRows(it, depth = 1, expanded, updating) }
    }

    private fun MutableList<TreeRow<NodeSelection>>.addRows(
        node: TreeNode,
        depth: Int,
        expanded: Set<NodeSelection>,
        updating: Set<Long>,
    ) {
        val key = NodeSelection.Node(node.id)
        val children = childrenOf(node)
        val count = countOf(node)
        add(
            TreeRow(
                key = key,
                depth = depth,
                label = labelOf(node.name, count),
                bold = count.unread > 0,
                icon = if (node.id in updating) TreeIcon.CHANNEL_UPDATING else iconOf(node),
                expandable = children.isNotEmpty(),
                expanded = key in expanded,
            ),
        )
        if (key in expanded) children.forEach { addRows(it, depth + 1, expanded, updating) }
    }

    private fun topLevel(): List<TreeNode> = childrenByParent[null].orEmpty()

    private fun childrenOf(node: TreeNode): List<TreeNode> = childrenByParent[node.id].orEmpty()

    private fun countOf(node: TreeNode): ArticleCount = countsById.getOrPut(node.id) {
        when (node.kind) {
            NodeKind.CHANNEL -> channelCounts[node.id] ?: ArticleCount.ZERO
            NodeKind.GROUP -> childrenOf(node).fold(ArticleCount.ZERO) { total, child -> total + countOf(child) }
        }
    }

    private fun channelsUnder(node: TreeNode): List<Long> = when (node.kind) {
        NodeKind.CHANNEL -> listOf(node.id)
        NodeKind.GROUP -> childrenOf(node).flatMap(::channelsUnder)
    }

    private fun iconOf(node: TreeNode): TreeIcon = when {
        node.channel == null -> TreeIcon.GROUP
        node.channel.paused -> TreeIcon.CHANNEL_PAUSED
        node.channel.hasError -> TreeIcon.CHANNEL_ERROR
        else -> TreeIcon.CHANNEL
    }

    private fun labelOf(name: String, count: ArticleCount): String =
        if (count.total == 0) name else "$name (${count.unread}/${count.total})"
}

/** 一覧に出す記事を絞り込み、並べ替える。 */
fun arrangeArticles(
    rows: List<ArticleRow>,
    filter: StateFilter,
    sort: ArticleSort,
    channelNames: Map<Long, String>,
): List<ArticleRow> {
    val primary: Comparator<ArticleRow> = when (sort.column) {
        ArticleColumn.STATE -> compareBy { if (it.state == ArticleState.UNREAD) 0 else 1 }
        ArticleColumn.DATE -> compareBy { it.sortAt }
        ArticleColumn.FETCHED -> compareBy { it.fetchedAt }
        ArticleColumn.TITLE -> compareBy { it.title }
        ArticleColumn.CHANNEL -> compareBy { channelNames[it.channelId].orEmpty() }
        ArticleColumn.CATEGORY -> compareBy { it.category.orEmpty() }
        ArticleColumn.AUTHOR -> compareBy { it.author.orEmpty() }
    }
    val ordered = if (sort.descending) primary.reversed() else primary
    // 既定の並びでは、発売日などの未来の日時を持つ記事が先頭に並び続けないよう、取得日より後の日時は取得日として並べる。
    val withinState = if (sort.column == ArticleColumn.STATE) ordered.thenByDescending { minOf(it.sortAt, it.fetchedAt) } else ordered
    return rows
        .filter { filter.accepts(it.state) }
        .sortedWith(withinState.thenByDescending { it.sortAt }.thenBy { it.id })
}
