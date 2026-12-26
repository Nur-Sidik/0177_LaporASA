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

    /**
     * Khusus endpoint yang tidak mengembalikan field "data" (DELETE, logout, read).
     */
    suspend fun eksekusiApiTanpaData(
        pesan401Kustom: String? = null,
        pesan409Kustom: String? = null,
        blok: suspend () -> Response<DataApi<Unit>>
    ): HasilApi<Unit> {
        return try {
            val response = blok()
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null && !body.success) {
                    return HasilApi.Gagal(
                        kodeHttp = response.code(),
                        pesan = body.message.ifBlank { "Permintaan gagal diproses server." },
                        errorField = body.errors.orEmpty()
                    )
                }
                HasilApi.Sukses(
                    data = Unit,
                    pesan = body?.message.orEmpty()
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
            throw e
        } catch (e: Exception) {
            petakanException(e)
        }
    }

    fun petakanResponsGagal(
        kodeHttp: Int,
        rawErrorBody: String?,
        pesan401Kustom: String? = null,
        pesan409Kustom: String? = null
    ): HasilApi.Gagal {
        val parsed = uraiErrorBody(rawErrorBody)
        val pesanServer = parsed.pesan?.takeIf { it.isNotBlank() }

        val pesanFinal = when (kodeHttp) {
            400 -> pesanServer ?: "Data yang dikirim belum valid. Periksa kembali isian Anda."
            401 -> pesan401Kustom ?: pesanServer ?: "Sesi Anda telah berakhir. Silakan masuk kembali."
            403 -> pesanServer ?: "Anda tidak memiliki izin untuk melakukan tindakan ini."
            404 -> pesanServer ?: "Data yang diminta tidak ditemukan."
            409 -> pesan409Kustom ?: pesanServer ?: "Data bertentangan dengan kondisi terbaru. Silakan muat ulang."
            in 500..599 -> "Server sedang mengalami kendala. Mohon coba beberapa saat lagi."
            else -> pesanServer ?: "Terjadi kendala pada permintaan (kode $kodeHttp)."
        }

        return HasilApi.Gagal(
            kodeHttp = kodeHttp,
            pesan = pesanFinal,
            errorField = parsed.errorField
        )
    }

    fun petakanException(throwable: Throwable): HasilApi.Gagal {
        return when (throwable) {
            is SocketTimeoutException -> HasilApi.Gagal(
                pesan = "Koneksi melebihi batas waktu. Periksa jaringan lalu coba lagi.",
                tanpaKoneksi = true
            )
            is UnknownHostException,
            is ConnectException -> HasilApi.Gagal(
                pesan = "Tidak dapat terhubung ke server. Pastikan koneksi internet dan server aktif.",
                tanpaKoneksi = true
            )
            is IOException -> HasilApi.Gagal(
                pesan = "Gangguan jaringan terjadi. Periksa koneksi Anda lalu coba lagi.",
                tanpaKoneksi = true
            )
            else -> HasilApi.Gagal(
                pesan = "Terjadi kendala tak terduga. Silakan coba lagi."
            )
        }
    }

    private fun uraiErrorBody(raw: String?): DetailErrorServer {
        if (raw.isNullOrBlank()) return DetailErrorServer(null, emptyMap())
        return try {
            val root = JsonParser.parseString(raw)
            if (!root.isJsonObject) return DetailErrorServer(null, emptyMap())
            val obj = root.asJsonObject

            val pesan = obj.get("message")
                ?.takeIf { !it.isJsonNull && it.isJsonPrimitive }
                ?.asString
                ?.trim()

            val fieldMap = mutableMapOf<String, String>()
            val errorsObj = obj.get("errors")?.takeIf { it.isJsonObject }?.asJsonObject
            errorsObj?.entrySet()?.forEach { (key, value) ->
                if (!value.isJsonNull && value.isJsonPrimitive) {
                    val teks = value.asString.trim()
                    if (teks.isNotEmpty()) fieldMap[key] = teks
                }
            }
            DetailErrorServer(pesan, fieldMap)
        } catch (_: Exception) {
            DetailErrorServer(null, emptyMap())
        }
    }
}