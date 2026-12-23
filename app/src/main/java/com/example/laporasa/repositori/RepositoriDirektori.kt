package com.example.laporasa.repositori

import com.example.laporasa.apiservice.ResourceApiService
import com.example.laporasa.modeldata.ArtikelRequest
import com.example.laporasa.modeldata.DataArtikel
import com.example.laporasa.modeldata.DataHotline
import com.example.laporasa.modeldata.HotlineRequest
import com.example.laporasa.util.HasilApi
import com.example.laporasa.util.PemetaanError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class RepositoriDirektori(
    private val resourceApiService: ResourceApiService
) {
    // --- HOTLINES ---
    suspend fun ambilHotline(query: String? = null): HasilApi<List<DataHotline>> =
        withContext(Dispatchers.IO) {
            val queryBersih = query?.trim()?.takeIf { it.isNotEmpty() }
            PemetaanError.eksekusiApi {
                resourceApiService.getHotlines(query = queryBersih)
            }
        }

    suspend fun buatHotline(request: HotlineRequest): HasilApi<DataHotline> =
        withContext(Dispatchers.IO) {
            PemetaanError.eksekusiApi {
                resourceApiService.createHotline(
                    request.copy(
                        unit_name = request.unit_name.trim(),
                        kategori = request.kategori.trim(),
                        phone_number = request.phone_number.trim(),
                        operational_hours = request.operational_hours.trim()
                    )
                )
            }
        }

    suspend fun perbaruiHotline(
        hotlineId: Int,
        request: HotlineRequest
    ): HasilApi<DataHotline> = withContext(Dispatchers.IO) {
        PemetaanError.eksekusiApi {
            resourceApiService.updateHotline(
                hotlineId = hotlineId,
                request = request.copy(
                    unit_name = request.unit_name.trim(),
                    kategori = request.kategori.trim(),
                    phone_number = request.phone_number.trim(),
                    operational_hours = request.operational_hours.trim()
                )
            )
        }
    }

    suspend fun hapusHotline(hotlineId: Int): HasilApi<Unit> =
        withContext(Dispatchers.IO) {
            PemetaanError.eksekusiApiTanpaData {
                resourceApiService.deleteHotline(hotlineId)
            }
        }

    // --- ARTICLES ---
    suspend fun ambilArtikel(query: String? = null): HasilApi<List<DataArtikel>> =
        withContext(Dispatchers.IO) {
            val queryBersih = query?.trim()?.takeIf { it.isNotEmpty() }
            PemetaanError.eksekusiApi {
                resourceApiService.getArticles(query = queryBersih)
            }
        }

    suspend fun buatArtikel(request: ArtikelRequest): HasilApi<DataArtikel> =
        withContext(Dispatchers.IO) {
            PemetaanError.eksekusiApi {
                resourceApiService.createArticle(
                    request.copy(
                        judul = request.judul.trim(),
                        kategori = request.kategori.trim(),
                        konten = request.konten.trim()
                    )
                )
            }
        }

    suspend fun perbaruiArtikel(
        articleId: Int,
        request: ArtikelRequest
    ): HasilApi<DataArtikel> = withContext(Dispatchers.IO) {
        PemetaanError.eksekusiApi {
            resourceApiService.updateArticle(
                articleId = articleId,
                request = request.copy(
                    judul = request.judul.trim(),
                    kategori = request.kategori.trim(),
                    konten = request.konten.trim()
                )
            )
        }
    }

    suspend fun hapusArtikel(articleId: Int): HasilApi<Unit> =
        withContext(Dispatchers.IO) {
            PemetaanError.eksekusiApiTanpaData {
                resourceApiService.deleteArticle(articleId)
            }
        }
}