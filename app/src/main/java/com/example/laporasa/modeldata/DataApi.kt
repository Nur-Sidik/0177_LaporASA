package com.example.laporasa.modeldata

import com.google.gson.TypeAdapter
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import com.google.gson.stream.JsonWriter

data class DataApi<T>(
    val success: Boolean = false,
    val message: String = "",
    val data: T? = null,
    val errors: Map<String, String>? = null,
    val meta: MetaPaginasi? = null
)

data class MetaPaginasi(
    val page: Int = 1,
    val limit: Int = 20,
    val total_data: Int = 0,
    val total_pages: Int = 1
)