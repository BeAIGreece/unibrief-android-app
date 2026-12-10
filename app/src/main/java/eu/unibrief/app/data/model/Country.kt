package eu.unibrief.app.data.model

import com.google.gson.annotations.SerializedName

data class Country(
    @SerializedName("name") val name: String,
    @SerializedName("code") val code: String,
    @SerializedName("file") val file: String
)
