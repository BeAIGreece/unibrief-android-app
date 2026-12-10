package eu.unibrief.app.data.model

data class Article(
    val link: String,
    val title: String,
    val description: String,
    val pubDate: Long = 0L,
    val formattedDate: String = "",
    val imageUrl: String? = null,
    val feedTitle: String? = null,
    val universityName: String? = null,
    val departmentName: String? = null,
    val isBookmarked: Boolean = false,
    val isRead: Boolean = false,
    val rssUrl: String? = null,
    val departmentNameEn: String? = null
)
