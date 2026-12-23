package com.example.laporasa.repositori

import com.example.laporasa.apiservice.LogApiService
import com.example.laporasa.modeldata.DataLog
import com.example.laporasa.modeldata.LogRequest
import com.example.laporasa.util.HasilApi
import com.example.laporasa.util.PemetaanError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class RepositoriLog(
    private val logApiService: LogApiService
) {
    suspend fun ambilLog(
        reportId: Int,
        query: String? = null
    ): HasilApi<List<DataLog>> = withContext(Dispatchers.IO) {
        val queryBersih = query?.trim()?.takeIf { it.isNotEmpty() }
        PemetaanError.eksekusiApi {
            logApiService.getLogs(
                reportId = reportId,
                query = queryBersih
            )
        }
    }

    suspend fun buatLog(
        reportId: Int,
        request: LogRequest
    ): HasilApi<DataLog> = withContext(Dispatchers.IO) {
        PemetaanError.eksekusiApi {
            logApiService.createLog(
                reportId = reportId,
                request = request.copy(
                    action_taken = request.action_taken.trim(),
                    notes = request.notes.trim(),
                    next_schedule = request.next_schedule?.trim()?.takeIf { it.isNotEmpty() }
                )
            )
        }
    }

    suspend fun perbaruiLog(
        logId: Int,
        request: LogRequest
    ): HasilApi<DataLog> = withContext(Dispatchers.IO) {
        PemetaanError.eksekusiApi {
            logApiService.updateLog(
                logId = logId,
                request = request.copy(
                    action_taken = request.action_taken.trim(),
                    notes = request.notes.trim(),
                    next_schedule = request.next_schedule?.trim()?.takeIf { it.isNotEmpty() }
                )
            )
        }
    }

    suspend fun hapusLog(logId: Int): HasilApi<Unit> =
        withContext(Dispatchers.IO) {
            PemetaanError.eksekusiApiTanpaData {
                logApiService.deleteLog(logId)
            }
        }
}