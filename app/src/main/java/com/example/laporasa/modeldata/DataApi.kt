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

/**
 * Mengatasi kolom TINYINT(1) MySQL/Sequelize yang bisa datang sebagai angka 0/1
 * maupun boolean true/false dari backend agar Gson tidak lempar JsonSyntaxException.
 */
class BooleanIntTypeAdapter : TypeAdapter<Boolean>() {
    override fun write(out: JsonWriter, value: Boolean?) {
        if (value == null) {
            out.nullValue()
        } else {
            out.value(value)
        }
    }

    override fun read(reader: JsonReader): Boolean {
        return when (reader.peek()) {
            JsonToken.BOOLEAN -> reader.nextBoolean()
            JsonToken.NUMBER -> reader.nextInt() != 0
            JsonToken.STRING -> {
                val teks = reader.nextString().trim().lowercase()
                teks == "true" || teks == "1"
            }
            JsonToken.NULL -> {
                reader.nextNull()
                false
            }
            else -> {
                reader.skipValue()
                false
            }
        }
    }
}