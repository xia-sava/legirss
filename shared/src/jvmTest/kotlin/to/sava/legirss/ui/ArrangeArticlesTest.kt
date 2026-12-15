package to.sava.legirss.ui

import to.sava.legirss.model.ArticleRow
import to.sava.legirss.model.ArticleState
import kotlin.test.Test
import kotlin.test.assertEquals

class ArrangeArticlesTest {
    private fun article(title: String, sortAt: Long, fetchedAt: Long, state: ArticleState = ArticleState.READ) = ArticleRow(
        id = sortAt,
        channelId = 1,
        title = title,
        link = null,
        author = null,
        category = null,
        publishedAt = sortAt,
        sortAt = sortAt,
        fetchedAt = fetchedAt,
        state = state,
    )

    /** 発売日のように取得日より後の日時を持つ記事と、取得日より前の日時を持つ記事。 */
    private val articles = listOf(
        article("future", sortAt = 9_000, fetchedAt = 150),
        article("new", sortAt = 200, fetchedAt = 200),
        article("old", sortAt = 100, fetchedAt = 300),
        article("unread", sortAt = 50, fetchedAt = 50, state = ArticleState.UNREAD),
    )

    private fun titlesSortedBy(sort: ArticleSort) = arrangeArticles(articles, StateFilter.ALL, sort, channelNames = emptyMap()).map { it.title }

    /** 既定の並びでは、同じ閲覧状況の中で、取得日より後の日時を取得日として並べる。取得日より前の日時はそのまま使う。 */
    @Test
    fun placesFutureDatesAtFetchTimeInDefaultSort() {
        assertEquals(listOf("unread", "new", "future", "old"), titlesSortedBy(ArticleSort()))
    }

    /** 更新日の列で並べたときは、未来の日時もそのまま使う。 */
    @Test
    fun keepsFutureDatesWhenSortedByDate() {
        assertEquals(listOf("future", "new", "old", "unread"), titlesSortedBy(ArticleSort(ArticleColumn.DATE, descending = true)))
    }
}
