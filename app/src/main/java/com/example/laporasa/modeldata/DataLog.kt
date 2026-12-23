package com.example.laporasa.modeldata

import com.google.gson.annotations.JsonAdapter

data class DataLog(
    val id: Int,
    val report_id: Int,
    val handler_id: Int,
    val action_taken: String,
    val notes: String? = null,
    val next_schedule: String? = null,
    @field:JsonAdapter(BooleanIntTypeAdapter::class)
    val is_draft: Boolean = false,
    val created_at: String? = null,
    val handler: DataPenggunaRingkas? = null
)

data class LogRequest(
    val action_taken: String,
    val notes: String,
    val next_schedule: String? = null,
    val is_draft: Boolean = false
)