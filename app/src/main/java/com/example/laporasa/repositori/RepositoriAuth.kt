package com.example.laporasa.repositori

import com.example.laporasa.apiservice.AuthApiService
import com.example.laporasa.modeldata.LoginData
import com.example.laporasa.modeldata.LoginRequest
import com.example.laporasa.modeldata.LogoutRequest
import com.example.laporasa.modeldata.RegisterData
import com.example.laporasa.modeldata.RegisterRequest
import com.example.laporasa.util.HasilApi
import com.example.laporasa.util.PemetaanError
import com.example.laporasa.util.Validator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
