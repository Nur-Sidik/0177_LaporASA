package com.example.laporasa.modeldata

import com.google.gson.annotations.JsonAdapter

data class DataPesan(
    val id: Int,
    val report_id: Int,
    val sender_id: Int? = null,
    @field:JsonAdapter(BooleanIntTypeAdapter::class)
    val is_auto_reply: Boolean = false,
    val message_text: String,
    @field:JsonAdapter(BooleanIntTypeAdapter::class)
    val is_read: Boolean = false,
    @field:JsonAdapter(BooleanIntTypeAdapter::class)
    val is_deleted: Boolean = false,
    val created_at: String? = null,
    val sender: DataPenggunaRingkas? = null
)

data class KirimPesanRequest(
    val message_text: String
)