package eu.unibrief.app.data.model

import com.google.gson.annotations.SerializedName

data class DepartmentFeed(
    @SerializedName("name") val name: String,
    @SerializedName("name_en") val nameEn: String? = null,
    @SerializedName("rss_url") val rssUrl: String,
    @SerializedName("type") val type: String = "department"
) {
    val isMain: Boolean
        get() = type.equals("main", ignoreCase = true)

    fun displayName(preferEnglish: Boolean): String {
        return if (preferEnglish && !nameEn.isNullOrBlank()) nameEn else name
    }

    fun secondaryName(preferEnglish: Boolean): String? {
        val primary = displayName(preferEnglish)
        val secondary = if (preferEnglish) name else nameEn
        return secondary?.takeIf { it.isNotBlank() && !it.equals(primary, ignoreCase = true) }
    }
}
