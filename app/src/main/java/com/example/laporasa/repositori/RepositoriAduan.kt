package com.example.laporasa.repositori

import com.example.laporasa.apiservice.ReportApiService
import com.example.laporasa.modeldata.AduanRequest
import com.example.laporasa.modeldata.DataAduan
import com.example.laporasa.modeldata.UbahStatusRequest
import com.example.laporasa.util.HasilApi
import com.example.laporasa.util.PemetaanError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

class RepositoriAduan(
    private val reportApiService: ReportApiService
) {
    suspend fun ambilDaftarAduan(
        query: String? = null,
        status: String? = null,
        page: Int = 1,
        limit: Int = 20
    ): HasilApi<List<DataAduan>> = withContext(Dispatchers.IO) {
        val queryBersih = query?.trim()?.takeIf { it.isNotEmpty() }
        val statusBersih = status?.trim()?.lowercase(Locale.ROOT)?.takeIf { it.isNotEmpty() }
        val pageValid = page.coerceAtLeast(1)
        val limitValid = limit.coerceIn(1, 20)

        PemetaanError.eksekusiApi {
            reportApiService.getReports(
                query = queryBersih,
                status = statusBersih,
                page = pageValid,
                limit = limitValid
            )
        }
    }

    suspend fun ambilDetailAduan(reportId: Int): HasilApi<DataAduan> =
        withContext(Dispatchers.IO) {
            PemetaanError.eksekusiApi {
                reportApiService.getReportById(reportId)
            }
        }

    suspend fun buatAduan(request: AduanRequest): HasilApi<DataAduan> =
        withContext(Dispatchers.IO) {
            PemetaanError.eksekusiApi {
                reportApiService.createReport(
                    request.copy(
                        judul = request.judul.trim(),
                        kategori = request.kategori.trim(),
                        tanggal_kejadian = request.tanggal_kejadian.trim(),
                        lokasi_kejadian = request.lokasi_kejadian.trim(),
                        kronologi = request.kronologi.trim()
                    )
                )
            }
        }

    suspend fun perbaruiAduan(
        reportId: Int,
        request: AduanRequest
    ): HasilApi<DataAduan> = withContext(Dispatchers.IO) {
        PemetaanError.eksekusiApi {
            reportApiService.updateReport(
                reportId = reportId,
                request = request.copy(
                    judul = request.judul.trim(),
                    kategori = request.kategori.trim(),
                    tanggal_kejadian = request.tanggal_kejadian.trim(),
                    lokasi_kejadian = request.lokasi_kejadian.trim(),
                    kronologi = request.kronologi.trim()
                )
            )
        }
    }

    suspend fun hapusAduan(reportId: Int): HasilApi<Unit> =
        withContext(Dispatchers.IO) {
            PemetaanError.eksekusiApiTanpaData {
                reportApiService.deleteReport(reportId)
            }
        }

    suspend fun klaimAduan(reportId: Int): HasilApi<DataAduan> =
        withContext(Dispatchers.IO) {
            PemetaanError.eksekusiApi(
                pesan409Kustom = "Kasus ini sudah diklaim oleh staf advokasi lain."
            ) {
                reportApiService.claimReport(reportId)
            }
        }

    suspend fun ubahStatusAduan(
        reportId: Int,
        statusTujuan: String,
        catatan: String
    ): HasilApi<DataAduan> = withContext(Dispatchers.IO) {
        PemetaanError.eksekusiApi {
            reportApiService.updateReportStatus(
                reportId = reportId,
                request = UbahStatusRequest(
                    status = statusTujuan.trim().lowercase(Locale.ROOT),
                    notes = catatan.trim()
                )
            )
        }
    }
}