package com.example.laporasa.uicontroller.route

object DestinasiNavigasi {
    const val SPLASH = "splash"
    const val LOGIN = "login"
    const val REGISTER = "register"

    const val BERANDA_MAHASISWA = "beranda_mahasiswa"
    const val BERANDA_SATGAS = "beranda_satgas"

    const val DAFTAR_ADUAN = "daftar_aduan?tab={tab}"
    const val DETAIL_ADUAN = "detail_aduan/{reportId}"
    const val FORM_ADUAN = "form_aduan?reportId={reportId}"

    const val BUKTI = "bukti/{reportId}"
    const val KONSULTASI = "konsultasi/{reportId}"
    const val LINIMASA = "linimasa/{reportId}"
    const val FORM_LOG = "form_log/{reportId}?logId={logId}"

    const val HOTLINE = "hotline"
    const val FORM_HOTLINE = "form_hotline?hotlineId={hotlineId}"
    const val ARTIKEL = "artikel"
    const val DETAIL_ARTIKEL = "detail_artikel/{articleId}"
    const val FORM_ARTIKEL = "form_artikel?articleId={articleId}"
    const val BERKAS_LOKAL = "berkas_lokal"

    fun daftarAduan(tab: String? = null) =
        if (!tab.isNullOrBlank()) "daftar_aduan?tab=$tab" else "daftar_aduan"
    fun detailAduan(reportId: Int) = "detail_aduan/$reportId"
    fun formAduan(reportId: Int? = null) =
        if (reportId != null) "form_aduan?reportId=$reportId" else "form_aduan"
    fun bukti(reportId: Int) = "bukti/$reportId"
    fun konsultasi(reportId: Int) = "konsultasi/$reportId"
    fun linimasa(reportId: Int) = "linimasa/$reportId"
    fun formLog(reportId: Int, logId: Int? = null) =
        if (logId != null) "form_log/$reportId?logId=$logId" else "form_log/$reportId"
    fun formHotline(hotlineId: Int? = null) =
        if (hotlineId != null) "form_hotline?hotlineId=$hotlineId" else "form_hotline"
    fun detailArtikel(articleId: Int) = "detail_artikel/$articleId"
    fun formArtikel(articleId: Int? = null) =
        if (articleId != null) "form_artikel?articleId=$articleId" else "form_artikel"
}