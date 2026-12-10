package eu.unibrief.app.data.model

import com.google.gson.annotations.SerializedName

data class University(
    @SerializedName("name") val name: String,
    @SerializedName("short") val short: String,
    @SerializedName("domain") val domain: String,
    @SerializedName("file") val file: String
) {
    val faviconUrl: String
        get() = "https://www.google.com/s2/favicons?domain=$domain&sz=128"
}
