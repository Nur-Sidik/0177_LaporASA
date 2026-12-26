package com.example.laporasa.util

import com.example.laporasa.modeldata.DataApi
import com.example.laporasa.modeldata.MetaPaginasi
import com.google.gson.JsonParser
import kotlinx.coroutines.CancellationException
import retrofit2.Response
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

sealed class HasilApi<out T> {
    data class Sukses<T>(
        val data: T,
        val pesan: String = "",
        val meta: MetaPaginasi? = null
    ) : HasilApi<T>()

    data class Gagal(
        val kodeHttp: Int? = null,
        val pesan: String,
        val errorField: Map<String, String> = emptyMap(),
        val tanpaKoneksi: Boolean = false
    ) : HasilApi<Nothing>()
}

private data class DetailErrorServer(
    val pesan: String?,
    val errorField: Map<String, String>
)

object PemetaanError {

    suspend fun <T> eksekusiApi(
        pesan401Kustom: String? = null,
        pesan409Kustom: String? = null,
        blok: suspend () -> Response<DataApi<T>>
    ): HasilApi<T> {
        return try {
            val response = blok()
            if (response.isSuccessful) {
                val body = response.body()
                if (body == null) {
                    return HasilApi.Gagal(
                        kodeHttp = response.code(),
                        pesan = "Respons server kosong. Silakan coba lagi."
                    )
                }
                if (!body.success) {
                    return HasilApi.Gagal(
                        kodeHttp = response.code(),
                        pesan = body.message.ifBlank { "Permintaan gagal diproses server." },
                        errorField = body.errors.orEmpty()
                    )
                }
                val data = body.data
                    ?: return HasilApi.Gagal(
                        kodeHttp = response.code(),
                        pesan = "Data respons dari server tidak lengkap."
                    )
                HasilApi.Sukses(
                    data = data,
                    pesan = body.message,
                    meta = body.meta
                )
            } else {
                petakanResponsGagal(
                    kodeHttp = response.code(),
                    rawErrorBody = try {
                        response.errorBody()?.string()
                    } catch (_: Exception) {
                        null
                    },
                    pesan401Kustom = pesan401Kustom,
                    pesan409Kustom = pesan409Kustom
                )
            }
        } catch (e: CancellationException) {
            // Jangan telan pembatalan coroutine (misal saat polling dihentikan)
            throw e
        } catch (e: Exception) {
            petakanException(e)
        }
    }
