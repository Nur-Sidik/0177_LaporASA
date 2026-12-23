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
}