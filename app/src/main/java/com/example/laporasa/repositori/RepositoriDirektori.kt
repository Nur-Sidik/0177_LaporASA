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

}