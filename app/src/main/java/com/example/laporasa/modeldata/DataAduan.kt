package com.example.laporasa.modeldata

import com.google.gson.annotations.JsonAdapter

object StatusAduan {
    const val SUBMITTED = "submitted"
    const val VERIFIED = "verified"
    const val IN_INVESTIGATION = "in_investigation"
    const val RESOLVED = "resolved"
    const val ESCALATED = "escalated"

    val SEMUA_STATUS = listOf(
        SUBMITTED,
        VERIFIED,
        IN_INVESTIGATION,
        RESOLVED,
        ESCALATED
    )

    fun opsiTransisiBerikutnya(statusSaatIni: String): List<String> = when (statusSaatIni) {
        VERIFIED -> listOf(IN_INVESTIGATION)
        IN_INVESTIGATION -> listOf(RESOLVED, ESCALATED)
        else -> emptyList()
    }

    fun labelTampilan(status: String): String = when (status) {
        SUBMITTED -> "Menunggu Verifikasi"
        VERIFIED -> "Terverifikasi"
        IN_INVESTIGATION -> "Dalam Investigasi"
        RESOLVED -> "Selesai"
        ESCALATED -> "Dieskalasi"
        else -> status
    }
}