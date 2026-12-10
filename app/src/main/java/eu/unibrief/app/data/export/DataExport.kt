package eu.unibrief.app.data.export

import eu.unibrief.app.data.local.BookmarkEntity
import eu.unibrief.app.data.local.FollowedFeedEntity
import org.json.JSONArray
import org.json.JSONObject

/** Serialises bookmarks + followed feeds to a portable JSON export, and OPML for feeds. */
object DataExport {

    fun buildExportJson(
        bookmarks: List<BookmarkEntity>,
        feeds: List<FollowedFeedEntity>
    ): String {
        val root = JSONObject()
        root.put("app", "unibrief")
        root.put("version", 1)

        val bookmarksJson = JSONArray()
        bookmarks.forEach { bookmark ->
            val item = JSONObject()
            item.put("link", bookmark.link)
            item.put("title", bookmark.title)
            item.put("description", bookmark.description)
            item.put("pubDate", bookmark.pubDate)
            item.put("formattedDate", bookmark.formattedDate)
            bookmark.imageUrl?.let { item.put("imageUrl", it) }
            bookmark.feedTitle?.let { item.put("feedTitle", it) }
            bookmark.universityName?.let { item.put("universityName", it) }
            bookmark.departmentName?.let { item.put("departmentName", it) }
            item.put("bookmarkedAt", bookmark.bookmarkedAt)
            bookmarksJson.put(item)
        }
        root.put("bookmarks", bookmarksJson)

        val feedsJson = JSONArray()
        feeds.forEach { feed ->
            val item = JSONObject()
            item.put("rssUrl", feed.rssUrl)
            item.put("universityName", feed.universityName)
            item.put("departmentName", feed.departmentName)
            item.put("name", feed.name)
            feed.nameEn?.let { item.put("nameEn", it) }
            item.put("type", feed.type)
            feedsJson.put(item)
        }
        root.put("followedFeeds", feedsJson)

        return root.toString(2)
    }

    fun buildOpml(feeds: List<FollowedFeedEntity>): String {
        val outlines = feeds.joinToString(separator = "\n") { feed ->
            val title = escapeXml(feed.displayName(false))
            val text = escapeXml("${feed.universityName} — ${feed.displayName(false)}")
            "        <outline type=\"rss\" text=\"$text\" title=\"$title\" xmlUrl=\"${escapeXml(feed.rssUrl)}\" />"
        }
        return """<?xml version="1.0" encoding="UTF-8"?>
<opml version="1.0">
    <head>
        <title>UniBrief followed feeds</title>
    </head>
    <body>
$outlines
    </body>
</opml>
"""
    }

    fun parseImportJson(text: String): Pair<List<BookmarkEntity>, List<FollowedFeedEntity>>? {
        return try {
            val root = JSONObject(text)
            if (root.optString("app") != "unibrief") return null

            val bookmarks = mutableListOf<BookmarkEntity>()
            val bookmarksJson = root.optJSONArray("bookmarks") ?: JSONArray()
            for (i in 0 until bookmarksJson.length()) {
                val item = bookmarksJson.optJSONObject(i) ?: continue
                val link = item.optString("link").takeIf { it.isNotBlank() } ?: continue
                bookmarks.add(
                    BookmarkEntity(
                        link = link,
                        title = item.optString("title"),
                        description = item.optString("description"),
                        pubDate = item.optLong("pubDate", 0L),
                        formattedDate = item.optString("formattedDate"),
                        imageUrl = item.optString("imageUrl").takeIf { it.isNotBlank() },
                        feedTitle = item.optString("feedTitle").takeIf { it.isNotBlank() },
                        universityName = item.optString("universityName").takeIf { it.isNotBlank() },
                        departmentName = item.optString("departmentName").takeIf { it.isNotBlank() },
                        bookmarkedAt = item.optLong("bookmarkedAt", System.currentTimeMillis())
                    )
                )
            }

            val feeds = mutableListOf<FollowedFeedEntity>()
            val feedsJson = root.optJSONArray("followedFeeds") ?: JSONArray()
            for (i in 0 until feedsJson.length()) {
                val item = feedsJson.optJSONObject(i) ?: continue
                val rssUrl = item.optString("rssUrl").takeIf { it.isNotBlank() } ?: continue
                val name = item.optString("name").takeIf { it.isNotBlank() }
                    ?: item.optString("departmentName").takeIf { it.isNotBlank() }
                    ?: continue
                feeds.add(
                    FollowedFeedEntity(
                        rssUrl = rssUrl,
                        universityName = item.optString("universityName"),
                        departmentName = item.optString("departmentName").ifBlank { name },
                        name = name,
                        nameEn = item.optString("nameEn").takeIf { it.isNotBlank() },
                        type = item.optString("type", "department")
                    )
                )
            }
            bookmarks to feeds
        } catch (e: Exception) {
            null
        }
    }

    private fun escapeXml(value: String): String = value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
}
