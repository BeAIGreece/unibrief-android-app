package eu.unibrief.app.ui.navigation

import java.net.URLDecoder
import java.net.URLEncoder

sealed class NavRoutes(val route: String) {
    object Home : NavRoutes("home")

    object Settings : NavRoutes("settings")
    object Countries : NavRoutes("countries")

    object Universities : NavRoutes("universities/{file}/{countryName}") {
        fun createRoute(file: String, countryName: String): String {
            val encodedFile = encode(file)
            val encodedCountry = encode(countryName)
            return "universities/$encodedFile/$encodedCountry"
        }
    }

    object Departments : NavRoutes("departments/{file}/{universityName}") {
        fun createRoute(file: String, universityName: String): String {
            val encodedFile = encode(file)
            val encodedUni = encode(universityName)
            return "departments/$encodedFile/$encodedUni"
        }
    }

    object Articles : NavRoutes("articles/{rssUrl}/{universityName}/{departmentName}/{feedNameEn}/{feedType}") {
        fun createRoute(
            rssUrl: String,
            universityName: String,
            departmentName: String,
            feedNameEn: String = "",
            feedType: String = "department"
        ): String {
            val encodedUrl = encode(rssUrl)
            val encodedUni = encode(universityName)
            val encodedDep = encode(departmentName)
            val encodedNameEn = encode(feedNameEn)
            val encodedType = encode(feedType.ifBlank { "department" })
            return "articles/$encodedUrl/$encodedUni/$encodedDep/$encodedNameEn/$encodedType"
        }
    }

    object ArticleDetail : NavRoutes("article_detail/{url}/{title}") {
        fun createRoute(url: String, title: String): String {
            val encodedUrl = encode(url)
            val encodedTitle = encode(title.ifBlank { "Article" })
            return "article_detail/$encodedUrl/$encodedTitle"
        }
    }

    object Bookmarks : NavRoutes("bookmarks")

    companion object {
        fun encode(value: String): String {
            return try {
                URLEncoder.encode(value, "UTF-8").replace("+", "%20")
            } catch (e: Exception) {
                value
            }
        }

        fun decode(value: String): String {
            return try {
                URLDecoder.decode(value, "UTF-8")
            } catch (e: Exception) {
                value
            }
        }
    }
}
