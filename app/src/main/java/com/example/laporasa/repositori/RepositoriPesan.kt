package com.example.laporasa.repositori

import com.example.laporasa.apiservice.MessageApiService
import com.example.laporasa.modeldata.DataPesan
import com.example.laporasa.modeldata.KirimPesanRequest
import com.example.laporasa.util.HasilApi
import com.example.laporasa.util.PemetaanError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class RepositoriPesan(
    private val messageApiService: MessageApiService
) {
    suspend fun ambilPesan(
        reportId: Int,
        afterId: Int? = null,
        query: String? = null
    ): HasilApi<List<DataPesan>> = withContext(Dispatchers.IO) {
        val afterValid = afterId?.takeIf { it > 0 }
        val queryBersih = query?.trim()?.takeIf { it.isNotEmpty() }
        PemetaanError.eksekusiApi {
            messageApiService.getMessages(
                reportId = reportId,
                afterId = afterValid,
                query = queryBersih
            )
        }
    }

    suspend fun kirimPesan(
        reportId: Int,
        isiPesan: String
    ): HasilApi<DataPesan> = withContext(Dispatchers.IO) {
        PemetaanError.eksekusiApi {
            messageApiService.sendMessage(
                reportId = reportId,
                request = KirimPesanRequest(message_text = isiPesan.trim())
            )
        }
    }

    suspend fun tandaiSudahDibaca(reportId: Int): HasilApi<Unit> =
        withContext(Dispatchers.IO) {
            PemetaanError.eksekusiApiTanpaData {
                messageApiService.markMessagesRead(reportId)
            }
        }

    suspend fun tarikPesan(messageId: Int): HasilApi<Unit> =
        withContext(Dispatchers.IO) {
            PemetaanError.eksekusiApiTanpaData {
                messageApiService.deleteMessage(messageId)
            }
        }

    /**
     * Aturan F6 (penanganan celah backend #7): hitung unread dari is_read = false
     * dan bukan pesan milik pengguna sendiri.
     */
    suspend fun hitungPesanBelumDibaca(
        reportId: Int,
        userIdSaatIni: Int
    ): Int = withContext(Dispatchers.IO) {
        when (val hasil = ambilPesan(reportId)) {
            is HasilApi.Sukses -> hasil.data.count { pesan ->
                !pesan.is_read && !pesan.is_deleted && pesan.sender_id != userIdSaatIni
            }
            is HasilApi.Gagal -> 0
        }
    }
}