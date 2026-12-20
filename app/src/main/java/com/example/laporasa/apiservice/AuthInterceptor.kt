package com.example.laporasa.apiservice

import com.example.laporasa.repositori.TokenManager
import okhttp3.Interceptor
import okhttp3.Response

class AuthInterceptor(
    private val tokenManager: TokenManager
) : Interceptor {

}