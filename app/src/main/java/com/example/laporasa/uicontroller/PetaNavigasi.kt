package com.example.laporasa.uicontroller

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.laporasa.modeldata.PeranPengguna
import com.example.laporasa.uicontroller.route.DestinasiNavigasi
import com.example.laporasa.view.HalamanArtikel
import com.example.laporasa.view.HalamanBerandaMahasiswa
import com.example.laporasa.view.HalamanBerandaSatgas
import com.example.laporasa.view.HalamanBerkasLokal
import com.example.laporasa.view.HalamanBukti
import com.example.laporasa.view.HalamanDaftarAduan
import com.example.laporasa.view.HalamanDetailAduan
import com.example.laporasa.view.HalamanDetailArtikel
import com.example.laporasa.view.HalamanFormAduan
import com.example.laporasa.view.HalamanFormArtikel
import com.example.laporasa.view.HalamanFormHotline
import com.example.laporasa.view.HalamanFormLog
import com.example.laporasa.view.HalamanHotline
import com.example.laporasa.view.HalamanKonsultasi
import com.example.laporasa.view.HalamanLinimasa
import com.example.laporasa.view.HalamanLogin
import com.example.laporasa.view.HalamanRegister
import com.example.laporasa.view.HalamanSplash
import com.example.laporasa.viewmodel.PenyediaViewModel
import com.example.laporasa.viewmodel.SesiViewModel
import com.example.laporasa.viewmodel.TabDaftarAduan

@Composable
fun PetaNavigasi(
    navController: NavHostController = rememberNavController(),
    sesiViewModel: SesiViewModel = viewModel(factory = PenyediaViewModel.Factory)
) {
    val sesiUiState by sesiViewModel.uiState.collectAsState()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val routeAktif = backStackEntry?.destination?.route

    var pesanAwalLogin by remember { mutableStateOf<String?>(null) }
    var sedangLogoutManual by remember { mutableStateOf(false) }

    // Redirect otomatis ke Login bila refresh token gagal dan menghapus sesi lokal (F9)
    val routePublik = setOf(
        DestinasiNavigasi.SPLASH,
        DestinasiNavigasi.LOGIN,
        DestinasiNavigasi.REGISTER
    )
    LaunchedEffect(
        sesiUiState.memuatAwal,
        sesiUiState.sesi.sudahLogin,
        routeAktif,
        sedangLogoutManual
    ) {
        if (routeAktif == DestinasiNavigasi.LOGIN && sedangLogoutManual) {
            sedangLogoutManual = false
        } else if (!sesiUiState.memuatAwal &&
            !sesiUiState.sesi.sudahLogin &&
            !sedangLogoutManual &&
            routeAktif != null &&
            routeAktif !in routePublik
        ) {
            pesanAwalLogin = "Sesi Anda telah berakhir. Silakan masuk kembali."
            navController.navigate(DestinasiNavigasi.LOGIN) {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    val aksiLogout: () -> Unit = {
        sedangLogoutManual = true
        sesiViewModel.logout {
            pesanAwalLogin = "Anda telah keluar dari LaporASA."
            navController.navigate(DestinasiNavigasi.LOGIN) {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = DestinasiNavigasi.SPLASH
    ) {
        composable(DestinasiNavigasi.SPLASH) {
            HalamanSplash(
                sesiUiState = sesiUiState,
                onArahkan = { tujuan ->
                    navController.navigate(tujuan) {
                        popUpTo(DestinasiNavigasi.SPLASH) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(DestinasiNavigasi.LOGIN) {
            HalamanLogin(
                onSuksesLogin = { role ->
                    val target = if (role == PeranPengguna.SATGAS_BEM) {
                        DestinasiNavigasi.BERANDA_SATGAS
                    } else {
                        DestinasiNavigasi.BERANDA_MAHASISWA
                    }
                    navController.navigate(target) {
                        popUpTo(DestinasiNavigasi.LOGIN) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onKeRegister = {
                    navController.navigate(DestinasiNavigasi.REGISTER)
                },
                pesanAwal = pesanAwalLogin,
                onKonsumsiPesanAwal = { pesanAwalLogin = null }
            )
        }

        composable(DestinasiNavigasi.REGISTER) {
            HalamanRegister(
                onRegisterBerhasil = { pesanSukses ->
                    pesanAwalLogin = pesanSukses
                    navController.popBackStack()
                },
                onKembaliLogin = { navController.popBackStack() }
            )
        }

        composable(DestinasiNavigasi.BERANDA_MAHASISWA) {
            HalamanBerandaMahasiswa(
                inisialPengguna = sesiUiState.sesi.inisial.orEmpty(),
                sedangLogout = sesiUiState.sedangLogout,
                onBukaDaftarAduan = {
                    navController.navigate(DestinasiNavigasi.daftarAduan())
                },
                onBuatAduan = {
                    navController.navigate(DestinasiNavigasi.formAduan())
                },
                onBukaDetailAduan = { id ->
                    navController.navigate(DestinasiNavigasi.detailAduan(id))
                },
                onBukaHotline = {
                    navController.navigate(DestinasiNavigasi.HOTLINE)
                },
                onBukaArtikel = {
                    navController.navigate(DestinasiNavigasi.ARTIKEL)
                },
                onBukaBerkasLokal = {
                    navController.navigate(DestinasiNavigasi.BERKAS_LOKAL)
                },
                onLogout = aksiLogout
            )
        }

        composable(DestinasiNavigasi.BERANDA_SATGAS) {
            HalamanBerandaSatgas(
                inisialPengguna = sesiUiState.sesi.inisial.orEmpty(),
                sedangLogout = sesiUiState.sedangLogout,
                onBukaAntrean = {
                    navController.navigate(DestinasiNavigasi.daftarAduan(TabDaftarAduan.ANTREAN.name))
                },
                onBukaKasusSaya = {
                    navController.navigate(DestinasiNavigasi.daftarAduan(TabDaftarAduan.KASUS_SAYA.name))
                },
                onBukaDetailAduan = { id ->
                    navController.navigate(DestinasiNavigasi.detailAduan(id))
                },
                onBukaHotline = {
                    navController.navigate(DestinasiNavigasi.HOTLINE)
                },
                onBukaArtikel = {
                    navController.navigate(DestinasiNavigasi.ARTIKEL)
                },
                onLogout = aksiLogout
            )
        }

        composable(
            route = DestinasiNavigasi.DAFTAR_ADUAN,
            arguments = listOf(
                navArgument("tab") {
                    type = NavType.StringType
                    defaultValue = TabDaftarAduan.ANTREAN.name
                }
            )
        ) { backStack ->
            val tabNama = backStack.arguments?.getString("tab")
            val tabAwal = when (tabNama) {
                TabDaftarAduan.KASUS_SAYA.name -> TabDaftarAduan.KASUS_SAYA
                else -> TabDaftarAduan.ANTREAN
            }
            HalamanDaftarAduan(
                onKembali = { navController.popBackStack() },
                onBukaDetail = { id ->
                    navController.navigate(DestinasiNavigasi.detailAduan(id))
                },
                onTambahAduan = {
                    navController.navigate(DestinasiNavigasi.formAduan())
                },
                tabAwal = tabAwal
            )
        }

        composable(
            route = DestinasiNavigasi.DETAIL_ADUAN,
            arguments = listOf(navArgument("reportId") { type = NavType.IntType })
        ) {
            HalamanDetailAduan(
                onKembali = { navController.popBackStack() },
                onEditAduan = { id ->
                    navController.navigate(DestinasiNavigasi.formAduan(id))
                },
                onBukaBukti = { id ->
                    navController.navigate(DestinasiNavigasi.bukti(id))
                },
                onBukaKonsultasi = { id ->
                    navController.navigate(DestinasiNavigasi.konsultasi(id))
                },
                onBukaLinimasa = { id ->
                    navController.navigate(DestinasiNavigasi.linimasa(id))
                },
                onBukaBerkasLokal = {
                    navController.navigate(DestinasiNavigasi.BERKAS_LOKAL)
                }
            )
        }

        composable(
            route = DestinasiNavigasi.FORM_ADUAN,
            arguments = listOf(
                navArgument("reportId") {
                    type = NavType.IntType
                    defaultValue = -1
                }
            )
        ) {
            HalamanFormAduan(
                onKembali = { navController.popBackStack() },
                onBerhasilSimpan = { aduan, modeEdit ->
                    if (modeEdit) {
                        navController.popBackStack()
                    } else {
                        navController.navigate(DestinasiNavigasi.detailAduan(aduan.id)) {
                            popUpTo(DestinasiNavigasi.FORM_ADUAN) { inclusive = true }
                        }
                    }
                }
            )
        }

        composable(
            route = DestinasiNavigasi.BUKTI,
            arguments = listOf(navArgument("reportId") { type = NavType.IntType })
        ) {
            HalamanBukti(
                onKembali = { navController.popBackStack() },
                onBukaBerkasLokal = {
                    navController.navigate(DestinasiNavigasi.BERKAS_LOKAL)
                }
            )
        }

        composable(
            route = DestinasiNavigasi.KONSULTASI,
            arguments = listOf(navArgument("reportId") { type = NavType.IntType })
        ) {
            HalamanKonsultasi(
                onKembali = { navController.popBackStack() },
                onBukaHotline = {
                    navController.navigate(DestinasiNavigasi.HOTLINE)
                }
            )
        }

        composable(
            route = DestinasiNavigasi.LINIMASA,
            arguments = listOf(navArgument("reportId") { type = NavType.IntType })
        ) {
            HalamanLinimasa(
                onKembali = { navController.popBackStack() },
                onTambahLog = { reportId ->
                    navController.navigate(DestinasiNavigasi.formLog(reportId))
                },
                onEditLog = { reportId, logId ->
                    navController.navigate(DestinasiNavigasi.formLog(reportId, logId))
                }
            )
        }

        composable(
            route = DestinasiNavigasi.FORM_LOG,
            arguments = listOf(
                navArgument("reportId") { type = NavType.IntType },
                navArgument("logId") {
                    type = NavType.IntType
                    defaultValue = -1
                }
            )
        ) {
            HalamanFormLog(
                onKembali = { navController.popBackStack() },
                onBerhasilSimpan = { navController.popBackStack() }
            )
        }

        composable(DestinasiNavigasi.HOTLINE) {
            HalamanHotline(
                onKembali = { navController.popBackStack() },
                onTambahHotline = {
                    navController.navigate(DestinasiNavigasi.formHotline())
                },
                onEditHotline = { id ->
                    navController.navigate(DestinasiNavigasi.formHotline(id))
                }
            )
        }

        composable(
            route = DestinasiNavigasi.FORM_HOTLINE,
            arguments = listOf(
                navArgument("hotlineId") {
                    type = NavType.IntType
                    defaultValue = -1
                }
            )
        ) { backStack ->
            val id = backStack.arguments?.getInt("hotlineId")?.takeIf { it > 0 }
            HalamanFormHotline(
                hotlineId = id,
                onKembali = { navController.popBackStack() },
                onBerhasilSimpan = { navController.popBackStack() }
            )
        }

        composable(DestinasiNavigasi.ARTIKEL) {
            HalamanArtikel(
                onKembali = { navController.popBackStack() },
                onBukaDetail = { id ->
                    navController.navigate(DestinasiNavigasi.detailArtikel(id))
                },
                onTambahArtikel = {
                    navController.navigate(DestinasiNavigasi.formArtikel())
                },
                onEditArtikel = { id ->
                    navController.navigate(DestinasiNavigasi.formArtikel(id))
                }
            )
        }

        composable(
            route = DestinasiNavigasi.DETAIL_ARTIKEL,
            arguments = listOf(navArgument("articleId") { type = NavType.IntType })
        ) { backStack ->
            val id = backStack.arguments?.getInt("articleId") ?: 0
            HalamanDetailArtikel(
                articleId = id,
                onKembali = { navController.popBackStack() },
                onEditArtikel = { articleId ->
                    navController.navigate(DestinasiNavigasi.formArtikel(articleId))
                }
            )
        }

        composable(
            route = DestinasiNavigasi.FORM_ARTIKEL,
            arguments = listOf(
                navArgument("articleId") {
                    type = NavType.IntType
                    defaultValue = -1
                }
            )
        ) { backStack ->
            val id = backStack.arguments?.getInt("articleId")?.takeIf { it > 0 }
            HalamanFormArtikel(
                articleId = id,
                onKembali = { navController.popBackStack() },
                onBerhasilSimpan = {
                    // Kembali ke daftar artikel agar konten selalu segar dari server
                    val poppedToList = navController.popBackStack(
                        DestinasiNavigasi.ARTIKEL,
                        inclusive = false
                    )
                    if (!poppedToList) {
                        navController.popBackStack()
                    }
                }
            )
        }

        composable(DestinasiNavigasi.BERKAS_LOKAL) {
            HalamanBerkasLokal(
                onKembali = { navController.popBackStack() }
            )
        }
    }
}