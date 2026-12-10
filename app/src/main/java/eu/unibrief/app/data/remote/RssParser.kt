package eu.unibrief.app.data.remote

import android.os.Build
import android.text.Html
import com.rometools.rome.feed.synd.SyndEntry
import com.rometools.rome.feed.synd.SyndFeed
import com.rometools.rome.io.SyndFeedInput
import com.rometools.rome.io.XmlReader
import eu.unibrief.app.data.model.Article
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object RssParser {

    private val dateFormatter = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

    fun parse(inputStream: InputStream, feedTitleOverride: String? = null): List<Article> {
        return try {
            // Read bytes to allow string inspection / encoding fallback if needed
            val bytes = inputStream.readBytes()
            if (bytes.isEmpty()) return emptyList()

            val xmlReader = XmlReader(ByteArrayInputStream(bytes))
            val feedInput = SyndFeedInput()
            val feed: SyndFeed = feedInput.build(xmlReader)

            val channelTitle = feedTitleOverride ?: feed.title

            feed.entries.mapNotNull { entry ->
                parseEntry(entry, channelTitle)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    private fun parseEntry(entry: SyndEntry, feedTitle: String?): Article? {
        val rawTitle = entry.title ?: entry.titleEx?.value ?: "No Title"
        val cleanTitle = stripHtmlAndUnescape(rawTitle)

        val link = entry.link ?: entry.uri ?: entry.links.firstOrNull()?.href ?: return null

        val pubDateObj: Date? = entry.publishedDate ?: entry.updatedDate
        val pubTimestamp = pubDateObj?.time ?: System.currentTimeMillis()
        val formattedDate = if (pubDateObj != null) dateFormatter.format(pubDateObj) else ""

        // Extract description
        val rawDescription = entry.description?.value
            ?: entry.contents.firstOrNull()?.value
            ?: ""
        val cleanDescription = stripHtmlAndUnescape(rawDescription).take(280)

        // Extract thumbnail image
        val imageUrl = extractImageUrl(entry, rawDescription)

        return Article(
            link = link,
            title = cleanTitle.ifBlank { "Untitled Article" },
            description = cleanDescription,
            pubDate = pubTimestamp,
            formattedDate = formattedDate,
            imageUrl = imageUrl,
            feedTitle = feedTitle
        )
    }

    private fun extractImageUrl(entry: SyndEntry, rawContent: String): String? {
        // 1. Enclosures
        entry.enclosures?.firstOrNull { enclosure ->
            enclosure.type?.startsWith("image/") == true ||
                    enclosure.url?.endsWith(".jpg", true) == true ||
                    enclosure.url?.endsWith(".png", true) == true ||
                    enclosure.url?.endsWith(".webp", true) == true
        }?.url?.let { return it }

        // 2. Foreign markup (e.g. media:thumbnail or media:content)
        entry.foreignMarkup?.forEach { element ->
            if (element.name.equals("thumbnail", ignoreCase = true) ||
                element.name.equals("content", ignoreCase = true)
            ) {
                val urlAttr = element.getAttributeValue("url")
                if (!urlAttr.isNullOrBlank()) {
                    return urlAttr
                }
            }
        }

        // 3. First <img> tag src in content/description
        val imgRegex = Regex("""<img[^>]+src=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
        val match = imgRegex.find(rawContent)
        match?.groupValues?.get(1)?.let { url ->
            if (url.startsWith("http://") || url.startsWith("https://")) {
                return url
            }
        }

        return null
    }

    private fun stripHtmlAndUnescape(htmlText: String): String {
        if (htmlText.isBlank()) return ""
        val unescaped = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            Html.fromHtml(htmlText, Html.FROM_HTML_MODE_LEGACY).toString()
        } else {
            @Suppress("DEPRECATION")
            Html.fromHtml(htmlText).toString()
        }

        return unescaped
            .replace(Regex("""<[^>]*>"""), "") // Remove any leftover XML tags
            .replace(Regex("""\s+"""), " ")    // Normalize whitespace
            .trim()
    }
}
