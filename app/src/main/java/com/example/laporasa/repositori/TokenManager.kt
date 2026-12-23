package com.example.laporasa.repositori

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private val Context.sesiDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "laporasa_secure_session"
)

data class SesiPengguna(
    val accessToken: String? = null,
    val refreshToken: String? = null,
    val role: String? = null,
    val userId: Int? = null,
    val inisial: String? = null
) {
    val sudahLogin: Boolean
        get() = !accessToken.isNullOrBlank() &&
                !refreshToken.isNullOrBlank() &&
                !role.isNullOrBlank()
}

class TokenManager(context: Context) {

    private val dataStore: DataStore<Preferences> = context.applicationContext.sesiDataStore
    private val gson = Gson()
    private val stateLock = Any()

    private val _sesiFlow = MutableStateFlow(SesiPengguna())
    val sesiFlow: StateFlow<SesiPengguna> = _sesiFlow.asStateFlow()

    @Volatile
    private var sudahDimuat = false

    private fun ambilAtauBuatKunci(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private fun enkripsi(plainText: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, ambilAtauBuatKunci())
        val iv = cipher.iv
        val cipherBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val gabungan = ByteArray(iv.size + cipherBytes.size)
        System.arraycopy(iv, 0, gabungan, 0, iv.size)
        System.arraycopy(cipherBytes, 0, gabungan, iv.size, cipherBytes.size)
        return Base64.encodeToString(gabungan, Base64.NO_WRAP)
    }

    private fun dekripsi(encoded: String): String? {
        return try {
            val gabungan = Base64.decode(encoded, Base64.NO_WRAP)
            if (gabungan.size <= GCM_IV_LENGTH) return null
            val iv = gabungan.copyOfRange(0, GCM_IV_LENGTH)
            val cipherBytes = gabungan.copyOfRange(GCM_IV_LENGTH, gabungan.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, ambilAtauBuatKunci(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun bacaDariDisk(): SesiPengguna {
        val prefs = dataStore.data.first()
        val payloadTerenkripsi = prefs[KEY_SESI_PAYLOAD] ?: return SesiPengguna()
        val json = dekripsi(payloadTerenkripsi)
        if (json.isNullOrBlank()) {
            // Payload rusak atau kunci keystore berubah -> bersihkan agar user bisa login ulang aman
            dataStore.edit { it.remove(KEY_SESI_PAYLOAD) }
            return SesiPengguna()
        }
        return try {
            gson.fromJson(json, SesiPengguna::class.java) ?: SesiPengguna()
        } catch (_: Exception) {
            dataStore.edit { it.remove(KEY_SESI_PAYLOAD) }
            SesiPengguna()
        }
    }

    private fun simpanKeDiskSinkron(sesi: SesiPengguna) {
        val payloadTerenkripsi = enkripsi(gson.toJson(sesi))
        runBlocking(Dispatchers.IO) {
            dataStore.edit { prefs ->
                prefs[KEY_SESI_PAYLOAD] = payloadTerenkripsi
            }
        }
    }

    private fun pastikanDimuat() {
        if (sudahDimuat) return
        synchronized(stateLock) {
            if (sudahDimuat) return
            val hasil = runBlocking(Dispatchers.IO) { bacaDariDisk() }
            _sesiFlow.value = hasil
            sudahDimuat = true
        }
    }

    /**
     * Panggil dari SplashViewModel agar pemuatan awal DataStore tidak menahan main thread.
     */
    suspend fun muatSesiAwal(): SesiPengguna = withContext(Dispatchers.IO) {
        pastikanDimuat()
        _sesiFlow.value
    }

    fun simpanSesi(
        accessToken: String,
        refreshToken: String,
        role: String,
        userId: Int,
        inisial: String
    ) {
        synchronized(stateLock) {
            val baru = SesiPengguna(
                accessToken = accessToken,
                refreshToken = refreshToken,
                role = role,
                userId = userId,
                inisial = inisial
            )
            simpanKeDiskSinkron(baru)
            _sesiFlow.value = baru
            sudahDimuat = true
        }
    }

    fun perbaruiAccessToken(accessToken: String) {
        pastikanDimuat()
        synchronized(stateLock) {
            val terbaru = _sesiFlow.value.copy(accessToken = accessToken)
            simpanKeDiskSinkron(terbaru)
            _sesiFlow.value = terbaru
        }
    }

    fun ambilAccessToken(): String? {
        pastikanDimuat()
        return _sesiFlow.value.accessToken
    }

    fun ambilRefreshToken(): String? {
        pastikanDimuat()
        return _sesiFlow.value.refreshToken
    }

    fun ambilRole(): String? {
        pastikanDimuat()
        return _sesiFlow.value.role
    }

    fun ambilUserId(): Int? {
        pastikanDimuat()
        return _sesiFlow.value.userId
    }

    fun ambilInisial(): String? {
        pastikanDimuat()
        return _sesiFlow.value.inisial
    }

    fun hapusSesi() {
        synchronized(stateLock) {
            runBlocking(Dispatchers.IO) {
                dataStore.edit { it.clear() }
            }
            _sesiFlow.value = SesiPengguna()
            sudahDimuat = true
        }
    }

    companion object {
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEY_ALIAS = "laporasa_session_aes256_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_IV_LENGTH = 12
        private val KEY_SESI_PAYLOAD = stringPreferencesKey("sesi_terenkripsi")
    }
}