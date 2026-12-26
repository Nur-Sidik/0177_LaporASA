package com.example.laporasa.util

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

object FormatTanggal {

    val ZONA_WIB: ZoneId = ZoneId.of("Asia/Jakarta")
    private val LOCALE_ID: Locale = Locale.forLanguageTag("id-ID")

    private val FORMAT_API_TANGGAL = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    private val FORMAT_API_WAKTU = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
    private val FORMAT_API_WAKTU_MENIT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
    private val FORMAT_API_ISO_LOKAL = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")
    private val FORMAT_API_ISO_MENIT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm")

    private val FORMAT_TAMPIL_TANGGAL = DateTimeFormatter.ofPattern("d MMMM yyyy", LOCALE_ID)
    private val FORMAT_TAMPIL_WAKTU = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm 'WIB'", LOCALE_ID)
    private val FORMAT_TAMPIL_JAM = DateTimeFormatter.ofPattern("HH:mm", LOCALE_ID)

    fun tanggalHariIniWib(): LocalDate = LocalDate.now(ZONA_WIB)

    fun waktuSekarangWib(): LocalDateTime = LocalDateTime.now(ZONA_WIB)

    fun millisKeTanggalApi(epochMillis: Long): String {
        val localDate = Instant.ofEpochMilli(epochMillis)
            .atZone(ZoneId.of("UTC"))
            .toLocalDate()
        return localDate.format(FORMAT_API_TANGGAL)
    }

    fun keTanggalApi(tanggal: LocalDate): String = tanggal.format(FORMAT_API_TANGGAL)

    /**
     * Format kirim ke backend untuk next_schedule (kolom Sequelize DATE, timezone +07:00).
     */
    fun keWaktuApi(tanggal: LocalDate, jam: Int, menit: Int): String {
        val dt = LocalDateTime.of(tanggal, LocalTime.of(jam, menit, 0))
        return ZonedDateTime.of(dt, ZONA_WIB).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
    }

    fun parseTanggalApi(raw: String?): LocalDate? {
        val bersih = raw?.trim().orEmpty()
        if (bersih.isEmpty()) return null
        val bagianTanggal = bersih.take(10)
        return try {
            LocalDate.parse(bagianTanggal, FORMAT_API_TANGGAL)
        } catch (_: DateTimeParseException) {
            null
        }
    }

    /**
     * Mendukung dateString MySQL ("YYYY-MM-DD HH:mm:ss") maupun ISO-8601
     * ("2026-12-30T12:00:00.000Z" / "+07:00") dari respons Sequelize.
     */
    fun parseWaktuApi(raw: String?): LocalDateTime? {
        val bersih = raw?.trim().orEmpty()
        if (bersih.isEmpty()) return null

        // Format dengan offset atau akhiran Z
        try {
            return OffsetDateTime.parse(bersih).atZoneSameInstant(ZONA_WIB).toLocalDateTime()
        } catch (_: DateTimeParseException) {
        }
        try {
            return Instant.parse(bersih).atZone(ZONA_WIB).toLocalDateTime()
        } catch (_: DateTimeParseException) {
        }

        // Format dateString MySQL lokal (+07:00)
        val kandidat = listOf(
            FORMAT_API_WAKTU,
            FORMAT_API_WAKTU_MENIT,
            FORMAT_API_ISO_LOKAL,
            FORMAT_API_ISO_MENIT
        )
        for (formatter in kandidat) {
            try {
                return LocalDateTime.parse(bersih, formatter)
            } catch (_: DateTimeParseException) {
            }
        }

        // Fallback jika hanya ada bagian tanggal
        return parseTanggalApi(bersih)?.atStartOfDay()
    }

    fun formatTanggalTampilan(raw: String?): String {
        val tanggal = parseTanggalApi(raw) ?: return raw?.takeIf { it.isNotBlank() } ?: "-"
        return tanggal.format(FORMAT_TAMPIL_TANGGAL)
    }

    fun formatWaktuTampilan(raw: String?): String {
        val waktu = parseWaktuApi(raw) ?: return raw?.takeIf { it.isNotBlank() } ?: "-"
        return waktu.format(FORMAT_TAMPIL_WAKTU)
    }

    fun formatJamPesan(raw: String?): String {
        val waktu = parseWaktuApi(raw) ?: return ""
        return waktu.format(FORMAT_TAMPIL_JAM)
    }

    fun formatTanggalSingkat(raw: String?): String {
        val waktu = parseWaktuApi(raw) ?: return ""
        return waktu.toLocalDate().format(FORMAT_API_TANGGAL)
    }

    fun formatUkuranBerkas(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(LOCALE_ID, "%.1f KB", kb)
        val mb = kb / 1024.0
        return String.format(LOCALE_ID, "%.2f MB", mb)
    }
}