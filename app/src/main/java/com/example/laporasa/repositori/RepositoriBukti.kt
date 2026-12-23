package com.example.laporasa.repositori

import android.net.Uri
import com.example.laporasa.apiservice.EvidenceApiService
import com.example.laporasa.modeldata.DataAduan
import com.example.laporasa.modeldata.DataBerkasLokal
import com.example.laporasa.modeldata.DataBukti
import com.example.laporasa.modeldata.UpdateBuktiRequest
import com.example.laporasa.util.HasilApi
import com.example.laporasa.util.PemetaanError
import com.example.laporasa.util.Validator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody

class RepositoriBukti(
    private val evidenceApiService: EvidenceApiService,
    private val fileStorageHelper: FileStorageHelper,
    private val okHttpClient: OkHttpClient,
    private val baseUrl: String
) {
    suspend fun ambilDaftarBukti(
        reportId: Int? = null,
        query: String? = null
    ): HasilApi<List<DataBukti>> = withContext(Dispatchers.IO) {
        val queryBersih = query?.trim()?.takeIf { it.isNotEmpty() }
        PemetaanError.eksekusiApi {
            evidenceApiService.getEvidences(
                reportId = reportId,
                query = queryBersih
            )
        }
    }

    suspend fun unggahBukti(
        reportId: Int,
        uri: Uri,
        deskripsi: String
    ): HasilApi<DataBukti> = withContext(Dispatchers.IO) {
        val deskripsiBersih = deskripsi.trim()
        val errorDeskripsi = Validator.validasiDeskripsiBukti(deskripsiBersih)
        if (errorDeskripsi != null) {
            return@withContext HasilApi.Gagal(
                kodeHttp = 400,
                pesan = errorDeskripsi,
                errorField = mapOf("deskripsi" to errorDeskripsi)
            )
        }

        val hasilSiap = fileStorageHelper.siapkanBerkasUntukUpload(uri)
        if (hasilSiap is HasilApi.Gagal) return@withContext hasilSiap

        val siap = (hasilSiap as HasilApi.Sukses).data
        try {
            val fileBody = siap.fileTemp.asRequestBody(siap.mimeType.toMediaType())
            val filePart = MultipartBody.Part.createFormData("file", siap.namaAsli, fileBody)
            val reportIdBody = reportId.toString().toRequestBody("text/plain".toMediaType())
            val deskripsiBody = deskripsiBersih.toRequestBody("text/plain".toMediaType())

            PemetaanError.eksekusiApi {
                evidenceApiService.uploadEvidence(
                    file = filePart,
                    reportId = reportIdBody,
                    deskripsi = deskripsiBody
                )
            }
        } finally {
            siap.fileTemp.delete()
        }
    }

    suspend fun perbaruiDeskripsiBukti(
        evidenceId: Int,
        deskripsi: String
    ): HasilApi<DataBukti> = withContext(Dispatchers.IO) {
        PemetaanError.eksekusiApi {
            evidenceApiService.updateEvidence(
                evidenceId = evidenceId,
                request = UpdateBuktiRequest(deskripsi = deskripsi.trim())
            )
        }
    }

    suspend fun hapusBukti(evidenceId: Int): HasilApi<Unit> =
        withContext(Dispatchers.IO) {
            PemetaanError.eksekusiApiTanpaData {
                evidenceApiService.deleteEvidence(evidenceId)
            }
        }

    suspend fun simpanSalinanDariUri(
        uri: Uri,
        namaTujuan: String? = null
    ): HasilApi<DataBerkasLokal> = fileStorageHelper.simpanSalinanDariUri(uri, namaTujuan)

    suspend fun simpanSalinanDariServer(bukti: DataBukti): HasilApi<DataBerkasLokal> =
        fileStorageHelper.simpanSalinanDariServer(okHttpClient, baseUrl, bukti)

    suspend fun simpanTandaTerimaTiket(aduan: DataAduan): HasilApi<DataBerkasLokal> =
        fileStorageHelper.simpanTandaTerimaTiket(aduan)

    fun ambilDaftarBerkasLokal(): List<DataBerkasLokal> =
        fileStorageHelper.ambilDaftarBerkasLokal()

    fun hapusBerkasLokal(pathAbsolut: String): Boolean =
        fileStorageHelper.hapusBerkasLokal(pathAbsolut)
}