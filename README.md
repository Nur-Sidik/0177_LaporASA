# LaporASA (Android Client — PAM)

> **Pemberitahuan Repositori Utama (Android Client):**
> Repositori **`0177_LaporASA`** ini merupakan **repositori utama aplikasi mobile Android LaporASA berbasis Kotlin & Jetpack Compose** untuk Project Akhir mata kuliah **Pengembangan Aplikasi Mobile (PAM) 2026**. Seluruh antarmuka pengguna (UI/UX Jetpack Compose), navigasi antarhalaman (Navigation Compose), manajemen state MVVM, validasi form sisi klien, enkripsi sesi lokal, serta pengelolaan berkas perangkat dikembangkan pada repositori ini. Layanan backend REST API (**Node.js**, **Express 5**, **Sequelize**, dan **MySQL**) dikelola terpisah pada repositori pendamping **`0177_API_LaporASA`**.

Aplikasi mobile **LaporASA** — layanan pelaporan aduan mahasiswa, unggah bukti digital & simpan berkas lokal, konsultasi anonim berbasis REST polling, log advokasi *append-only*, kontak darurat kampus, dan artikel edukasi PPKS.

* **Nama:** Nur Sidik Zainu Ahmad
* **NIM:** 20240140177
* **Program Studi:** Teknologi Informasi — Universitas Muhammadiyah Yogyakarta (UMY)
* **Repositori Utama (Android):** `0177_LaporASA`
* **Repositori Backend (Lanjutan):** `0177_API_LaporASA` (Node.js, Express 5, Sequelize, MySQL)

## 1. Hubungan Repositori & Tautan Pengumpulan

* **Arsitektur Terpisah (Client–Server):**
  * **Repositori Ini (Android Client):** Menangani tampilan Jetpack Compose, navigasi berbasis peran dengan Navigation Compose, manajemen state MVVM, validasi terpusat sisi klien (`Validator.kt`), penyimpanan sesi terenkripsi (`TokenManager`), serta akses berkas lokal melalui `FileProvider`.
  * **Repositori Pendamping (Backend API):** Menangani autentikasi JWT (Access & Refresh Token), otorisasi peran (RBAC), logika bisnis, koneksi database MySQL via Sequelize ORM, serta penyimpanan berkas bukti fisik melalui Multer.
* **Base URL Emulator:** `http://10.0.2.2:3000/`
* **Base URL Perangkat Fisik (Lokal):** `http://<IP_LAPTOP>:3000/` *(satu jaringan Wi-Fi / hotspot dengan laptop)*
* **Health Check Backend:** `GET http://localhost:3000/api/health`

> Cantumkan tautan URL repositori backend `0177_API_LaporASA`, dokumen SRS, serta tautan pendukung lainnya pada bagian ini sebelum pengumpulan akhir.

## 2. Tech Stack

* **Bahasa & UI Framework:** Kotlin, Jetpack Compose (Material 3)
* **Arsitektur & Navigasi:** MVVM (`ViewModel`, `StateFlow`), Navigation Compose (`NavHost`)
* **Networking & Serialisasi:** Retrofit 2, OkHttp 3, Gson Converter (dengan custom adapter boolean-integer)
* **Keamanan & Penyimpanan Lokal:**
  * Encrypted DataStore dengan **Android Keystore (`AES-256-GCM`)** untuk token sesi
  * `FileProvider` & `filesDir/laporasa_berkas/` untuk penyimpanan serta pembacaan tanda terima dan salinan bukti lokal
* **Konkurensi & Asinkron:** Kotlin Coroutines & Flow
* **Minimum SDK / Konfigurasi Jaringan:** `network_security_config.xml` untuk izin HTTP lokal (`cleartextTrafficPermitted`) khusus alamat pengujian lokal

## 3. Fitur Utama & Arsitektur Aplikasi

Arsitektur kode dipisah secara modular mengikuti pola MVVM:
`view/` (Compose UI) → `viewmodel/` (StateFlow & aksi bisnis) → `repositori/` (abstraksi data & error mapping) → `apiservice/` (Retrofit & OkHttp) → `modeldata/` (DTO & adapter) serta `util/` (validator, formatter, pemetaan error).

1. **Autentikasi, Sesi Terenkripsi & Auto-Refresh (`TokenManager`, `AuthInterceptor`, `TokenAuthenticator`)**
   * Registrasi mahasiswa baru (validasi NIM 11 digit, email otomatis huruf kecil, password 8–72 karakter) dan login dengan penanganan khusus error `401` dan `409`.
   * Penyimpanan Access Token & Refresh Token secara terenkripsi di DataStore menggunakan Android Keystore (`AES-256-GCM`).
   * Penyisipan header `Authorization: Bearer <token>` otomatis melalui `AuthInterceptor`.
   * *Single-flight token refresh* menggunakan `synchronized(refreshLock)` pada `TokenAuthenticator` agar beberapa request `401` yang terjadi bersamaan hanya memicu satu kali panggilan `POST /api/auth/refresh`.
2. **Validasi Terpusat & Error Handling (`Validator`, `PemetaanError`)**
   * Seluruh aturan validasi form diletakkan di `util/Validator.kt` dan dipanggil oleh ViewModel (`trim()` otomatis, menolak spasi saja, batas karakter/ukuran file, dan tanggal tidak boleh masa depan/lampau).
   * Error validasi server (`errors` per field) dipetakan langsung ke bawah input terkait, sedangkan error jaringan (`400`, `401`, `403`, `404`, `409`, `500`, timeout, tanpa internet) ditangani tanpa menghilangkan isian form.
   * Seluruh aksi destruktif dan kritikal (hapus, batal, klaim, ubah status, tarik pesan, logout) dilindungi dialog konfirmasi (`DialogKonfirmasi`).
3. **Navigasi & Otorisasi Berbasis Peran (`PetaNavigasi`, `DestinasiNavigasi`)**
   * Dua tampilan beranda terpisah sesuai peran: `HalamanBerandaMahasiswa` dan `HalamanBerandaSatgas`.
   * Pemisahan kontrol UI berdasarkan peran dan status kasus (edit/batal aduan hanya untuk pemilik saat `submitted`, klaim hanya saat `handler_id` kosong, dan identitas pelapor bagi `satgas_bem` selalu disamarkan menjadi inisial / kode tiket).
4. **Manajemen Aduan (`DaftarAduanViewModel`, `FormAduanViewModel`, `DetailAduanViewModel`)**
   * Pembuatan dan pengubahan aduan dengan `DatePickerDialog` (format `YYYY-MM-DD`, mencegah tanggal masa depan) dan `Switch` anonimitas (`is_anonymous`).
   * Pencarian kode tiket, judul, kategori, lokasi, filter chip status, dan pagination (`limit = 20`).
   * Transisi status ketat untuk penangan `satgas_bem` (`verified` → `in_investigation` → `resolved` / `escalated`) dengan catatan alasan wajib serta penanganan konflik klaim `409`.
5. **Bukti Digital & Berkas Lokal (`BuktiViewModel`, `BerkasLokalViewModel`, `FileStorageHelper`)**
   * Validasi ketat sebelum unggah multipart: hanya `.jpg`, `.jpeg`, `.png`, `.pdf`, pengecekan MIME type & *magic bytes*, menolak file `0 byte`, serta batas maks. **5 MB**.
   * Penyimpanan salinan tanda terima tiket dan berkas bukti ke internal storage (`laporasa_berkas/`) untuk dibuka kembali secara offline melalui `FileProvider` pada `HalamanBerkasLokal`.
6. **Konsultasi Anonim Real-Time Polling (`KonsultasiViewModel`)**
   * Polling inkremental setiap \~3 detik (`?after=<id>`) yang aktif hanya saat layar dibuka (`ON_RESUME`/`ON_PAUSE`) dan otomatis berhenti saat aplikasi di-*background*.
   * Sinkronisasi riwayat penuh berkala untuk memperbarui status baca (`is_read`) dan tarik pesan (`is_deleted`) tanpa duplikasi gelembung pesan.
   * Penanganan pesan gagal kirim (`PesanGagalLokal`) dengan tombol **Kirim Ulang**, tombol pintas ke **Kontak Darurat** pada pesan *auto-reply*, serta badge penanda pesan belum dibaca di Beranda dan Daftar Aduan.
7. **Linimasa Advokasi (`LinimasaViewModel`)**
   * Pencarian kata kunci dari server serta filter tanggal dan status (Resmi/Draf) di sisi Android.
   * Pemilihan jadwal pendampingan opsional (date & time picker, menolak waktu lampau).
   * Mode baca saja untuk `mahasiswa`, sedangkan `satgas_bem` penangan dapat menambah log dan mengelola draf miliknya.
8. **Direktori Kampus: Kontak Darurat & Artikel Edukasi (`HotlineViewModel`, `ArtikelViewModel`)**
   * Pencarian dan pembacaan untuk seluruh pengguna; CRUDS penuh hanya untuk `satgas_bem`.
   * Integrasi `Intent.ACTION_DIAL` pada nomor telepon hotline agar langsung membuka dialer perangkat.

## 4. Pemenuhan Ketentuan & Status Fitur (Pedoman Project Akhir PAM 2026)

| No | Kategori Persyaratan | Implementasi / Cakupan | Status |
| :--- | :--- | :--- | :--- |
| 1 | **Authentication** | Register, login, encrypted DataStore token, single-flight refresh token, logout (clear back stack) | Selesai |
| 2 | **Authorization** | Pemisahan peran `mahasiswa` & `satgas_bem` pada UI, navigasi, dan kontrol aksi | Selesai |
| 3 | **Navigasi & Routing** | Multi-page app menggunakan **Navigation Compose** (`PetaNavigasi.kt`) | Selesai |
| 4 | **State Management** | Arsitektur **MVVM** terpisah dari UI (`StateFlow` + `ViewModel`) | Selesai |
| 5 | **Tabel / Entitas Data** | Mengonsumsi **8 entitas utama berelasi** dari backend `0177_API_LaporASA` | Selesai (Integrasi) |
| 6 | **Fitur CRUDS Lengkap** | **5 fitur CRUDS penuh** (`Aduan`, `Bukti`, `Linimasa/Log`, `Hotline`, `Artikel`) + `Konsultasi` | Selesai |
| 7 | **REST API Integration** | Konsumsi 32 endpoint `/api/*` menggunakan Retrofit 2 + OkHttp 3 | Selesai |
| 8 | **Database** | Menggunakan REST API backend MySQL (tanpa Room Database lokal) | Dikelola di Repo Backend |
| 9 | **File Storage** | Pemilihan & validasi file perangkat, upload multipart, serta simpan/buka berkas lokal via `FileProvider` | Selesai |
| 10 | **UI / UX** | Antarmuka aplikasi menggunakan **Jetpack Compose** & Material 3 | Selesai |
| 11 | **Validasi Bagian F (F0–F9)** | Audit menyeluruh aturan umum form, batas karakter, status, polling, dan sesi | Selesai |

## 5. Struktur Direktori

```text
0177_LaporASA/
├── app/
│   ├── src/main/
│   │   ├── java/com/example/laporasa/
│   │   │   ├── apiservice/
│   │   │   │   ├── AuthApiService.kt
│   │   │   │   ├── AuthInterceptor.kt
│   │   │   │   ├── EvidenceApiService.kt
│   │   │   │   ├── LogApiService.kt
│   │   │   │   ├── MessageApiService.kt
│   │   │   │   ├── ReportApiService.kt
│   │   │   │   ├── ResourceApiService.kt
│   │   │   │   └── TokenAuthenticator.kt
│   │   │   ├── modeldata/
│   │   │   │   ├── DataAduan.kt
│   │   │   │   ├── DataApi.kt
│   │   │   │   ├── DataAuth.kt
│   │   │   │   ├── DataBukti.kt
│   │   │   │   ├── DataDirektori.kt
│   │   │   │   ├── DataLog.kt
│   │   │   │   └── DataPesan.kt
│   │   │   ├── repositori/
│   │   │   │   ├── ContainerApp.kt
│   │   │   │   ├── FileStorageHelper.kt
│   │   │   │   ├── RepositoriAduan.kt
│   │   │   │   ├── RepositoriAuth.kt
│   │   │   │   ├── RepositoriBukti.kt
│   │   │   │   ├── RepositoriDirektori.kt
│   │   │   │   ├── RepositoriLog.kt
│   │   │   │   ├── RepositoriPesan.kt
│   │   │   │   └── TokenManager.kt
│   │   │   ├── uicontroller/
│   │   │   │   ├── PetaNavigasi.kt
│   │   │   │   └── route/
│   │   │   │       └── DestinasiNavigasi.kt
│   │   │   ├── util/
│   │   │   │   ├── FormatTanggal.kt
│   │   │   │   ├── PemetaanError.kt
│   │   │   │   └── Validator.kt
│   │   │   ├── view/
│   │   │   │   ├── komponen/
│   │   │   │   │   ├── ChipStatus.kt
│   │   │   │   │   ├── DialogKonfirmasi.kt
│   │   │   │   │   ├── KomponenSearchBar.kt
│   │   │   │   │   └── TextFieldValidasi.kt
│   │   │   │   ├── HalamanArtikel.kt
│   │   │   │   ├── HalamanBerandaMahasiswa.kt
│   │   │   │   ├── HalamanBerandaSatgas.kt
│   │   │   │   ├── HalamanBerkasLokal.kt
│   │   │   │   ├── HalamanBukti.kt
│   │   │   │   ├── HalamanDaftarAduan.kt
│   │   │   │   ├── HalamanDetailAduan.kt
│   │   │   │   ├── HalamanDetailArtikel.kt
│   │   │   │   ├── HalamanFormAduan.kt
│   │   │   │   ├── HalamanFormArtikel.kt
│   │   │   │   ├── HalamanFormHotline.kt
│   │   │   │   ├── HalamanFormLog.kt
│   │   │   │   ├── HalamanHotline.kt
│   │   │   │   ├── HalamanKonsultasi.kt
│   │   │   │   ├── HalamanLinimasa.kt
│   │   │   │   ├── HalamanLogin.kt
│   │   │   │   ├── HalamanRegister.kt
│   │   │   │   └── HalamanSplash.kt
│   │   │   ├── viewmodel/
│   │   │   │   ├── ArtikelViewModel.kt
│   │   │   │   ├── BerandaViewModel.kt
│   │   │   │   ├── BerkasLokalViewModel.kt
│   │   │   │   ├── BuktiViewModel.kt
│   │   │   │   ├── DaftarAduanViewModel.kt
│   │   │   │   ├── DetailAduanViewModel.kt
│   │   │   │   ├── FormAduanViewModel.kt
│   │   │   │   ├── HotlineViewModel.kt
│   │   │   │   ├── KonsultasiViewModel.kt
│   │   │   │   ├── LinimasaViewModel.kt
│   │   │   │   ├── LoginViewModel.kt
│   │   │   │   ├── PenyediaViewModel.kt
│   │   │   │   ├── RegisterViewModel.kt
│   │   │   │   └── SesiViewModel.kt
│   │   │   ├── LaporAsaApp.kt
│   │   │   └── MainActivity.kt
│   │   ├── res/
│   │   │   └── xml/
│   │   │       ├── file_paths.xml
│   │   │       └── network_security_config.xml
│   │   └── AndroidManifest.xml
│   └── build.gradle.kts
├── gradle/
│   └── libs.versions.toml
└── README.md
```

## 6. Cara Menjalankan di Lokal (Emulator & Perangkat Fisik)

1. **Jalankan Backend `0177_API_LaporASA` terlebih dahulu:**
   * Nyalakan MySQL di **Laragon**, pastikan database `laporasa_db` sudah di-seed (`npm run seed`).
   * Jalankan server Node.js (`npm run dev`) pada port `3000`.
2. **Konfigurasi `BASE_URL` di `app/build.gradle.kts`:**
   * **Untuk Android Emulator:**

     ```kotlin
     buildConfigField("String", "BASE_URL", "\"http://10.0.2.2:3000/\"")
     ```

   * **Untuk Perangkat Fisik (satu hotspot / Wi-Fi dengan laptop):**
     1. Cek alamat **IPv4 Address** laptop menggunakan perintah `ipconfig`.
     2. Ganti `BASE_URL` menjadi `"http://<IP_LAPTOP>:3000/"`.
     3. Tambahkan domain IP laptop pada `app/src/main/res/xml/network_security_config.xml`:

        ```xml
        <network-security-config>
            <domain-config cleartextTrafficPermitted="true">
                <domain includeSubdomains="true">10.0.2.2</domain>
                <domain includeSubdomains="true"><IP_LAPTOP></domain>
            </domain-config>
        </network-security-config>
        ```

     4. Pastikan Windows Firewall mengizinkan trafik masuk pada port `3000` untuk jaringan *Private*.
3. **Sync & Build di Android Studio:**
   * Klik **Sync Now** pada Gradle.
   * Jalankan ke emulator atau perangkat fisik melalui USB Debugging (atau ekspor APK lewat **Build → Build Bundle(s) / APK(s) → Build APK(s)** untuk demo 2 perangkat).

## 7. Akun Uji Coba & Skenario Demonstrasi

Gunakan akun hasil seeder backend (`0177_API_LaporASA`):

* **Akun `satgas_bem`:** `satgas@laporasa.umy.ac.id` / `Satgas12345!`
* **Akun `mahasiswa`:** `mahasiswa@umy.ac.id` / `Mahasiswa123!`

**Skenario Demo 2 Peran:**

1. Login sebagai **Mahasiswa** → buat aduan baru → unggah bukti (`.jpg`/`.png`/`.pdf`, maks. 5 MB) → simpan salinan tanda terima ke penyimpanan lokal → kirim pesan konsultasi pertama untuk memicu *auto-reply*.
2. Login sebagai **Satgas BEM** (melalui perangkat kedua, Dual App, atau logout/login) → pastikan identitas pelapor hanya tampil sebagai inisial/kode tiket → klaim kasus → ubah status beserta catatan alasan → tambahkan log advokasi (draf & resmi) → balas pesan konsultasi.
3. Kembali ke akun **Mahasiswa** → cek badge pesan belum dibaca → buka ruang konsultasi (status `is_read` terbarui otomatis) → cek linimasa (log draf Satgas tidak tampil) → buka menu **Berkas Lokal** untuk melihat tanda terima dan bukti secara offline.

## 8. Progress Pengembangan (Weekly Progress)

Pengembangan repositori aplikasi mobile **`0177_LaporASA`** dilaksanakan secara bertahap dengan pembagian commit berikut:

* **20 Desember 2026 — Layer Jaringan & API Service (`apiservice/`):**
  * Implementasi 6 Retrofit API Service (`AuthApiService.kt`, `ReportApiService.kt`, `EvidenceApiService.kt`, `MessageApiService.kt`, `LogApiService.kt`, `ResourceApiService.kt`).
  * Implementasi `AuthInterceptor.kt` untuk injeksi Bearer Token serta `TokenAuthenticator.kt` dengan mekanisme *single-flight refresh token*.
* **23 Desember 2026 — Model Data & Repositori (`modeldata/`, `repositori/`):**
  * Implementasi seluruh DTO dan adapter tipe boolean-integer (`DataAduan.kt`, `DataApi.kt`, `DataAuth.kt`, `DataBukti.kt`, `DataDirektori.kt`, `DataLog.kt`, `DataPesan.kt`).
  * Implementasi `ContainerApp.kt`, `TokenManager.kt` (Encrypted DataStore + Android Keystore `AES-256-GCM`), `FileStorageHelper.kt` (`FileProvider`), serta 6 repositori data (`RepositoriAduan`, `RepositoriAuth`, `RepositoriBukti`, `RepositoriDirektori`, `RepositoriLog`, `RepositoriPesan`).
* **26 Desember 2026 — Utilitas, Navigasi, Komponen UI & Halaman Utama (`util/`, `uicontroller/`, `view/komponen/`, `view/`):**
  * Implementasi `Validator.kt` terpusat, `FormatTanggal.kt`, dan `PemetaanError.kt`.
  * Implementasi navigasi berbasis peran (`PetaNavigasi.kt`, `DestinasiNavigasi.kt`), komponen reusable (`ChipStatus.kt`, `DialogKonfirmasi.kt`, `KomponenSearchBar.kt`, `TextFieldValidasi.kt`), serta halaman inti aduan, bukti, artikel, beranda, dan berkas lokal.
* **28 Desember 2026 — Finalisasi Halaman UI Lanjutan (`view/`):**
  * Push dan integrasi halaman form, direktori, konsultasi, linimasa, dan autentikasi:
    * `HalamanFormHotline.kt`
    * `HalamanFormLog.kt`
    * `HalamanHotline.kt`
    * `HalamanKonsultasi.kt`
    * `HalamanLinimasa.kt`
    * `HalamanLogin.kt`
    * `HalamanRegister.kt`
    * `HalamanSplash.kt`
* **29 Desember 2026 — State Management, Konfigurasi Gradle & Manifest (`viewmodel/`, `res/xml/`, root):**
  * Push seluruh **ViewModel** (`ArtikelViewModel`, `BerandaViewModel`, `BerkasLokalViewModel`, `BuktiViewModel`, `DaftarAduanViewModel`, `DetailAduanViewModel`, `FormAduanViewModel`, `HotlineViewModel`, `KonsultasiViewModel`, `LinimasaViewModel`, `LoginViewModel`, `PenyediaViewModel`, `RegisterViewModel`, `SesiViewModel`).
  * Push konfigurasi proyek dan aplikasi: `build.gradle.kts`, `gradle/libs.versions.toml`, `AndroidManifest.xml`, `res/xml/file_paths.xml`, `res/xml/network_security_config.xml`, `LaporAsaApp.kt`, `MainActivity.kt`, serta file konfigurasi Gradle pendukung lainnya.
