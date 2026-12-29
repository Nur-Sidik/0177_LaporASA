package com.example.laporasa.viewmodel

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.laporasa.LaporAsaApp

object PenyediaViewModel {
    val Factory = viewModelFactory {
        initializer {
            val container = aplikasiLaporAsa().container
            SesiViewModel(container.repositoriAuth)
        }
        initializer {
            val container = aplikasiLaporAsa().container
            LoginViewModel(container.repositoriAuth)
        }
        initializer {
            val container = aplikasiLaporAsa().container
            RegisterViewModel(container.repositoriAuth)
        }
        initializer {
            val container = aplikasiLaporAsa().container
            BerandaViewModel(
                repositoriAuth = container.repositoriAuth,
                repositoriAduan = container.repositoriAduan,
                repositoriPesan = container.repositoriPesan
            )
        }
        initializer {
            val container = aplikasiLaporAsa().container
            DaftarAduanViewModel(
                repositoriAuth = container.repositoriAuth,
                repositoriAduan = container.repositoriAduan,
                repositoriPesan = container.repositoriPesan
            )
        }
        initializer {
            val container = aplikasiLaporAsa().container
            DetailAduanViewModel(
                savedStateHandle = createSavedStateHandle(),
                repositoriAuth = container.repositoriAuth,
                repositoriAduan = container.repositoriAduan,
                repositoriBukti = container.repositoriBukti,
                repositoriPesan = container.repositoriPesan
            )
        }
        initializer {
            val container = aplikasiLaporAsa().container
            FormAduanViewModel(
                savedStateHandle = createSavedStateHandle(),
                repositoriAuth = container.repositoriAuth,
                repositoriAduan = container.repositoriAduan
            )
        }
        initializer {
            val container = aplikasiLaporAsa().container
            BuktiViewModel(
                savedStateHandle = createSavedStateHandle(),
                repositoriAuth = container.repositoriAuth,
                repositoriAduan = container.repositoriAduan,
                repositoriBukti = container.repositoriBukti,
                fileStorageHelper = container.fileStorageHelper
            )
        }
        initializer {
            val container = aplikasiLaporAsa().container
            KonsultasiViewModel(
                savedStateHandle = createSavedStateHandle(),
                repositoriAuth = container.repositoriAuth,
                repositoriAduan = container.repositoriAduan,
                repositoriPesan = container.repositoriPesan
            )
        }
        initializer {
            val container = aplikasiLaporAsa().container
            LinimasaViewModel(
                savedStateHandle = createSavedStateHandle(),
                repositoriAuth = container.repositoriAuth,
                repositoriAduan = container.repositoriAduan,
                repositoriLog = container.repositoriLog
            )
        }
        initializer {
            val container = aplikasiLaporAsa().container
            HotlineViewModel(
                repositoriAuth = container.repositoriAuth,
                repositoriDirektori = container.repositoriDirektori
            )
        }
        initializer {
            val container = aplikasiLaporAsa().container
            ArtikelViewModel(
                repositoriAuth = container.repositoriAuth,
                repositoriDirektori = container.repositoriDirektori
            )
        }
        initializer {
            val container = aplikasiLaporAsa().container
            BerkasLokalViewModel(
                repositoriBukti = container.repositoriBukti,
                fileStorageHelper = container.fileStorageHelper
            )
        }
    }
}

fun CreationExtras.aplikasiLaporAsa(): LaporAsaApp =
    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as LaporAsaApp