package com.example.laporasa.repositori

import android.content.Context
import com.example.laporasa.BuildConfig
import com.example.laporasa.apiservice.AuthApiService
import com.example.laporasa.apiservice.AuthInterceptor
import com.example.laporasa.apiservice.EvidenceApiService
import com.example.laporasa.apiservice.LogApiService
import com.example.laporasa.apiservice.MessageApiService
import com.example.laporasa.apiservice.ReportApiService
import com.example.laporasa.apiservice.ResourceApiService
import com.example.laporasa.apiservice.TokenAuthenticator
import com.example.laporasa.modeldata.LogRequest
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonNull
import com.google.gson.JsonObject
import com.google.gson.JsonSerializer
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

interface ContainerApp {
    val baseUrl: String
    val tokenManager: TokenManager
    val fileStorageHelper: FileStorageHelper
    val repositoriAuth: RepositoriAuth
    val repositoriAduan: RepositoriAduan
    val repositoriBukti: RepositoriBukti
    val repositoriPesan: RepositoriPesan
    val repositoriLog: RepositoriLog
    val repositoriDirektori: RepositoriDirektori
}

class ContainerAppDefault(context: Context) : ContainerApp {

    private val appContext = context.applicationContext

    override val baseUrl: String = BuildConfig.BASE_URL
    override val tokenManager: TokenManager = TokenManager(appContext)
    override val fileStorageHelper: FileStorageHelper = FileStorageHelper(appContext)

    /**
     * Serializer khusus LogRequest agar saat mengosongkan jadwal pendampingan pada
     * edit draf, key "next_schedule": null tetap terkirim (backend memeriksa !== undefined).
     */
    private val gson: Gson = GsonBuilder()
        .registerTypeAdapter(
            LogRequest::class.java,
            JsonSerializer<LogRequest> { src, _, _ ->
                JsonObject().apply {
                    addProperty("action_taken", src.action_taken)
                    addProperty("notes", src.notes)
                    if (src.next_schedule == null) {
                        add("next_schedule", JsonNull.INSTANCE)
                    } else {
                        addProperty("next_schedule", src.next_schedule)
                    }
                    addProperty("is_draft", src.is_draft)
                }
            },
        )
        .create()

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        redactHeader("Authorization")
        // Pakai BASIC di debug agar upload file 5 MB tidak membebani memori/Logcat
        level = if (BuildConfig.DEBUG) {
            HttpLoggingInterceptor.Level.BASIC
        } else {
            HttpLoggingInterceptor.Level.NONE
        }
    }

    // Client terpisah tanpa AuthInterceptor & TokenAuthenticator khusus endpoint refresh
    private val refreshOkHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .addInterceptor(loggingInterceptor)
        .build()

    private val refreshRetrofit: Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(refreshOkHttpClient)
        .addConverterFactory(GsonConverterFactory.create(gson))
        .build()

    private val refreshAuthApiService: AuthApiService =
        refreshRetrofit.create(AuthApiService::class.java)

    // Client utama dengan Bearer header otomatis dan single-flight refresh token
    private val apiOkHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .addInterceptor(AuthInterceptor(tokenManager))
        .authenticator(TokenAuthenticator(tokenManager, refreshAuthApiService))
        .addInterceptor(loggingInterceptor)
        .build()

    private val apiRetrofit: Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(apiOkHttpClient)
        .addConverterFactory(GsonConverterFactory.create(gson))
        .build()

    private val authApiService: AuthApiService =
        apiRetrofit.create(AuthApiService::class.java)
    private val reportApiService: ReportApiService =
        apiRetrofit.create(ReportApiService::class.java)
    private val evidenceApiService: EvidenceApiService =
        apiRetrofit.create(EvidenceApiService::class.java)
    private val messageApiService: MessageApiService =
        apiRetrofit.create(MessageApiService::class.java)
    private val logApiService: LogApiService =
        apiRetrofit.create(LogApiService::class.java)
    private val resourceApiService: ResourceApiService =
        apiRetrofit.create(ResourceApiService::class.java)

    override val repositoriAuth: RepositoriAuth by lazy {
        RepositoriAuth(authApiService, tokenManager)
    }
    override val repositoriAduan: RepositoriAduan by lazy {
        RepositoriAduan(reportApiService)
    }
    override val repositoriBukti: RepositoriBukti by lazy {
        RepositoriBukti(evidenceApiService, fileStorageHelper, apiOkHttpClient, baseUrl)
    }
    override val repositoriPesan: RepositoriPesan by lazy {
        RepositoriPesan(messageApiService)
    }
    override val repositoriLog: RepositoriLog by lazy {
        RepositoriLog(logApiService)
    }
    override val repositoriDirektori: RepositoriDirektori by lazy {
        RepositoriDirektori(resourceApiService)
    }
}