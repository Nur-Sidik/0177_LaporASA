# LaporASA (Aplikasi Mobile Android — PAM)

> **Pemberitahuan Repositori Utama (Android Client):**
> Repositori **`0177_LaporASA`** ini merupakan **repositori utama aplikasi mobile Android LaporASA berbasis Kotlin & Jetpack Compose** untuk Project Akhir mata kuliah **Pengembangan Aplikasi Mobile (PAM) 2026**. Seluruh antarmuka pengguna (**Jetpack Compose** & Material 3), navigasi multihalaman (**Navigation Compose**), manajemen state (**MVVM**), validasi input sisi klien, enkripsi sesi, dan penyimpanan berkas lokal perangkat dikelola di repositori ini. Layanan backend REST API (**Node.js**, **Express 5**, **Sequelize**, dan **MySQL**) dikelola secara terpisah pada repositori pendamping **`0177_API_LaporASA`**.

Aplikasi mobile Android **LaporASA** — layanan pelaporan aduan mahasiswa, unggah bukti digital (*multipart*) beserta penyimpanan salinan & tanda terima tiket lokal, konsultasi anonim berbasis REST polling, linimasa/log advokasi, kontak darurat kampus, dan artikel edukasi PPKS.

- **Nama:** Nur Sidik Zainu Ahmad
- **NIM:** 20240140177
- **Program Studi:** Teknologi Informasi — Universitas Muhammadiyah Yogyakarta (UMY)
- **Repositori Utama (Android):** `0177_LaporASA`
- **Repositori Backend (Lanjutan):** `0177_API_LaporASA` (`https://github.com/Nur-Sidik/0177_API_LaporASA`)

## 1. Hubungan Repositori & Tautan Pengumpulan

- **Arsitektur Terpisah (Client–Server):**
  - **Repositori Ini (Android Client):** Menangani tampilan Jetpack Compose, navigasi antarhalaman dengan Navigation Compose (`PetaNavigasi`), manajemen state MVVM (`ViewModel` + `StateFlow`), validasi form sisi klien (`Validator`), penyimpanan sesi terenkripsi (`AndroidKeyStore` + DataStore), serta pembacaan/penyimpanan berkas lokal (`FileStorageHelper` & `FileProvider`).
  - **Repositori Pendamping (Backend API — `0177_API_LaporASA`):** Menangani autentikasi JWT (Access & Refresh Token), otorisasi peran (RBAC), logika bisnis, koneksi database MySQL via Sequelize ORM, serta penyimpanan berkas bukti server melalui Multer.
- **Tautan Repositori Backend:** `https://github.com/Nur-Sidik/0177_API_LaporASA`
- **Base URL Default Klien (`BuildConfig.BASE_URL`):** `http://10.0.2.2:3000/`
- **Health Check Backend:** `GET http://localhost:3000/api/health`

> Cantumkan tautan URL repositori utama ini (`0177_LaporASA`), dokumen SRS, serta tautan pendukung lainnya (misalnya video demo/slide) pada bagian ini sebelum pengumpulan akhir.

## 2. Tech Stack

- **Bahasa & Platform:** Kotlin, Android SDK (`compileSdk = 37`, `targetSdk = 37`, `minSdk = 26`, Java compatibility `11`)
- **UI & Navigasi:** Jetpack Compose, Material 3, Material Icons Extended (`androidx.compose.material:material-icons-extended`), Compose BOM (dikelola di `gradle/libs.versions.toml`), Navigation Compose (`2.8.5`), `enableEdgeToEdge()`
- **Arsitektur & State Management:** MVVM (`lifecycle-viewmodel-compose:2.8.7`, `lifecycle-runtime-compose:2.8.7`), Kotlin Coroutines (`kotlinx-coroutines-android:1.9.0`), `StateFlow`, manual Dependency Injection (`ContainerAppDefault` & `PenyediaViewModel.Factory`)
- **Networking & Serialisasi:** Retrofit (`2.11.0`), Converter Gson (`2.11.0`), OkHttp (`4.12.0`), OkHttp Logging Interceptor (`4.12.0` — `Level.BASIC` saat debug, `Level.NONE` saat rilis, header `Authorization` disamarkan)
- **Penyimpanan Lokal & Keamanan Sesi:** DataStore Preferences (`1.1.1`) terenkripsi menggunakan **AndroidKeyStore** (`AES/GCM/NoPadding`, kunci 256-bit) — **tanpa Room Database**; penyimpanan berkas lokal (`filesDir`, `cacheDir`, `FileProvider`, SAF `OpenDocument`)
- **Build & Konfigurasi:** Gradle Kotlin DSL (`build.gradle.kts`, `app/build.gradle.kts`, `settings.gradle.kts`), Foojay Toolchain Resolver (`1.0.0`), `buildConfig = true` (versi AGP, Kotlin, dan Compose BOM mengikuti `gradle/libs.versions.toml`)
- **Testing:** JUnit (`libs.junit`), Espresso (`libs.androidx.espresso.core`), Compose UI Test (`libs.androidx.compose.ui.test.junit4`)

## 3. Fitur Utama & Arsitektur Aplikasi

Arsitektur kode dipisah menggunakan pola **MVVM** dan lapisan modular (`view/` → `viewmodel/` → `repositori/` → `apiservice/` → `modeldata/`, didukung `uicontroller/`, `util/`, dan `ui/theme/`). Inisialisasi dependensi dilakukan melalui `LaporAsaApp` → `ContainerAppDefault` → `PenyediaViewModel.Factory`, sedangkan seluruh respons jaringan dibungkus oleh sealed class `HasilApi<T>` (`Sukses` / `Gagal`) melalui `PemetaanError`.

1. **Autentikasi JWT, Sesi Terenkripsi & Auto-Refresh (`AuthApiService`, `RepositoriAuth`, `TokenManager`, `AuthInterceptor`, `TokenAuthenticator`)**
   - Pengecekan sesi awal melalui `HalamanSplash` (`SesiViewModel`), pendaftaran akun mahasiswa (`HalamanRegister`), dan masuk ke aplikasi (`HalamanLogin`).
   - Data sesi (`accessToken`, `refreshToken`, `role`, `userId`, `inisial`) disimpan di **DataStore Preferences** (`laporasa_secure_session`) dalam bentuk *ciphertext* menggunakan **AndroidKeyStore** (`AES/GCM/NoPadding`, 256-bit, IV 12 byte) tanpa Room Database.
   - `AuthInterceptor` menyisipkan header `Authorization: Bearer <accessToken>` otomatis pada endpoint terlindungi (melewati `/api/auth/register`, `/api/auth/login`, dan `/api/auth/refresh`).
   - `TokenAuthenticator` menjalankan *single-flight refresh* (`synchronized(refreshLock)`) memakai `OkHttpClient` terpisah tanpa interceptor/authenticator agar bebas rekursi (maks. 1 kali retry setelah HTTP `401`). Refresh yang ditolak (`400`/`401`/`403`/`404`) menghapus sesi dan memicu redirect otomatis ke `HalamanLogin` di `PetaNavigasi`; gangguan jaringan sementara (`IOException`) tidak menghapus sesi.
   - Logout memanggil `POST api/auth/logout` dan tetap membersihkan sesi lokal di blok `finally` meski server tidak terjangkau.
2. **Otorisasi Berbasis Peran / RBAC di UI (`PeranPengguna`, `PetaNavigasi`)**
   - Dua antarmuka terpisah: `HalamanBerandaMahasiswa` (`mahasiswa`) dan `HalamanBerandaSatgas` (`satgas_bem`).
   - Pembatasan tombol, aksi, dan form berdasarkan peran serta kepemilikan (misalnya edit/batal aduan hanya untuk pelapor saat status `submitted`, kelola log advokasi khusus penangan kasus, dan kelola hotline/artikel khusus `satgas_bem`).
3. **Manajemen Aduan, Masking Anonim & Validasi Ketat (`HalamanDaftarAduan`, `HalamanDetailAduan`, `HalamanFormAduan`, `DetailAduanViewModel`, `Validator`)**
   - Daftar aduan dilengkapi tab `Antrean` & `Kasus Saya` (khusus `satgas_bem`), pencarian, filter status (`FilterChip`), *pull-to-refresh*, serta paginasi (`page`, `limit` maks. `20`, tombol `Muat Lebih Banyak`).
   - Form tambah/edit aduan (`HalamanFormAduan`) mengunci pilihan kategori dengan `FilterChip` berbasis *whitelist* `KategoriAduan.DAFTAR` (`Pelecehan Verbal`, `Pelecehan Fisik`, `Pelecehan Siber`, `Kekerasan Seksual`, `Lainnya`), membatasi `DatePicker` pada rentang tahun `2020` hingga tahun berjalan WIB (tidak boleh tanggal masa depan), serta menerapkan sakelar `Kirim sebagai Anonim`.
   - Masking identitas: sisi `satgas_bem` menampilkan `Pelapor <INISIAL>` atau `Tiket <ticket_code>` (`DataAduan.identitasPelaporUntukSatgas()`); sisi `mahasiswa` menampilkan penanda `(Disamarkan ke Satgas)` pada `DetailAduanViewModel.identitasPelaporTampil` ketika mode anonim aktif.
   - Klaim kasus dan perubahan status satu arah (`verified` → `in_investigation` → `resolved` / `escalated`) mengikuti `StatusAduan.opsiTransisiBerikutnya()`. Saat klaim terkena konflik HTTP `409`, detail dimuat ulang otomatis.
4. **Unggah Bukti Digital & Berkas Lokal (`HalamanBukti`, `HalamanBerkasLokal`, `RepositoriBukti`, `FileStorageHelper`)**
   - Pemilihan berkas memakai Storage Access Framework (`ActivityResultContracts.OpenDocument`) dengan validasi ekstensi (`.jpg`, `.jpeg`, `.png`, `.pdf`), kecocokan MIME type, ukuran (`> 0 byte` hingga maks. `5 MB`), batas baca streaming `MAX + 1` byte, dan pemeriksaan *magic bytes* header berkas (`JPG`, `PNG`, `PDF`).
   - Unggah `multipart/form-data` ke `POST api/evidences` disertai opsi penyimpanan salinan lokal otomatis. Nama berkas disanitasi (`sanitasiNamaFile()`) dan dibuat unik (`buatNamaUnik()`).
   - Fitur **Tanda Terima Tiket** menyimpan berkas `.txt` luring ke `filesDir/laporasa_berkas/tanda_terima/`, sedangkan salinan bukti disimpan ke `filesDir/laporasa_berkas/bukti/`.
   - `HalamanBerkasLokal` mendukung filter kategori (`Semua`, `Salinan Bukti`, `Tanda Terima`), membuka berkas melalui `FileProvider` (`ACTION_VIEW` + `FLAG_GRANT_READ_URI_PERMISSION`), dan memvalidasi `canonicalPath` saat membuka atau menghapus berkas.
5. **Konsultasi Anonim Berbasis REST Polling (`HalamanKonsultasi`, `RepositoriPesan`)**
   - Polling otomatis setiap **3 detik** yang hanya aktif selama layar berada pada lifecycle `ON_RESUME` hingga `ON_PAUSE`.
   - Mendukung pencarian pesan, indikator baca (`is_read` dengan ikon centang satu/dua), *auto-reply* sistem dengan tombol pintasan ke `Kontak Darurat`, antrean pesan gagal kirim (`PesanGagalLokal`) dengan aksi `Kirim Ulang` & `Hapus`, serta penarikan pesan (*soft delete*, `is_deleted`).
   - Jumlah pesan belum dibaca dihitung di sisi klien (`!is_read && !is_deleted && sender_id != userIdSaatIni`) untuk badge pada Beranda, Daftar Aduan, dan Detail Aduan.
6. **Linimasa Penanganan & Log Advokasi (`HalamanLinimasa`, `HalamanFormLog`, `RepositoriLog`)**
   - Menampilkan `Log Resmi` dan `Draf Internal` (khusus `satgas_bem`) dengan pencarian, filter status log (`Semua`, `Resmi`, `Draf`), dan filter tanggal berbasis `DatePicker` (`yearRange` dibatasi mulai `2020` hingga tahun berjalan + 1).
   - `HalamanFormLog` menyediakan tambah/edit draf log, sakelar `Simpan sebagai Draf`, serta jadwal pendampingan opsional (`DatePicker` + `TimePicker` 24 jam).
   - `JsonSerializer<LogRequest>` khusus di `ContainerAppDefault` memastikan field `"next_schedule": null` tetap dikirim eksplisit saat menghapus jadwal pada edit draf.
7. **Kontak Darurat & Artikel Edukasi PPKS (`HalamanHotline`, `HalamanFormHotline`, `HalamanArtikel`, `HalamanDetailArtikel`, `HalamanFormArtikel`, `RepositoriDirektori`)**
   - Akses baca dan pencarian tersedia untuk semua peran; aksi tambah, edit, dan hapus hanya aktif untuk `satgas_bem`.
   - Kategori dikunci dengan `FilterChip` (`KategoriDirektori.HOTLINE`: `Keamanan`, `Medis`, `Advokasi`, `Konseling`; `KategoriDirektori.ARTIKEL`: `Regulasi`, `Hak Korban`, `Alur Pelaporan`).
   - Tombol nomor telepon pada `HalamanHotline` membuka aplikasi dialer perangkat melalui `Intent.ACTION_DIAL`.
8. **Navigasi Multihalaman & Komponen UI Reusable (`PetaNavigasi`, `DestinasiNavigasi`, `view/komponen/`)**
   - **18 layar composable** terhubung dalam satu `NavHost` (`PetaNavigasi`) dan **7 komponen UI reusable** (`ChipStatus`, `DialogKonfirmasi`, `SearchBar`, `TampilanError`, `TampilanKosong`, `TampilanLoading`, `TextFieldValidasi`).
9. **Validasi Input, Format Tanggal & Pemetaan Error (`Validator`, `PemetaanError`, `FormatTanggal`, `BooleanIntTypeAdapter`)**
   - Validasi lokal menyeluruh untuk F1–F8: NIM 11 digit, regex `nama_lengkap` (maks. `100`), regex `email` (maks. `120`), password (`8–72` karakter), judul aduan (`5–150` karakter, min. 3 huruf, filter spam huruf berulang), lokasi (`3–200` karakter, min. 2 huruf, filter spam huruf berulang), kronologi (maks. `60.000` byte UTF-8, min. 3 kata & 15 huruf), whitelist kategori aduan/hotline/artikel, berkas bukti, jadwal pendampingan tidak boleh waktu lampau, dan nomor telepon (`^\+?\d+$`).
   - `PemetaanError` memetakan kode HTTP (`400`, `401`, `403`, `404`, `409`, `5xx`), error per field (`errors`), exception jaringan, serta membiarkan `CancellationException` tetap terlempar.
   - `FormatTanggal` menangani zona waktu `Asia/Jakarta` (`WIB`) dan parsing `dateString` MySQL maupun ISO-8601. `BooleanIntTypeAdapter` mengonversi flag `TINYINT(1)` (`0`/`1`), boolean, maupun string dari backend ke `Boolean` secara aman di Gson.

## 4. Pemenuhan Ketentuan & Status Fitur (Pedoman Project Akhir PAM 2026)

Tabel berikut melacak status pemenuhan seluruh persyaratan minimal **Pedoman Project Akhir PAM 2026** dari sisi repositori utama Android terhadap repositori backend `0177_API_LaporASA`:

| No | Kategori Persyaratan | Implementasi / Cakupan | Status |
| :--- | :--- | :--- | :--- |
| 1 | **Authentication** | Register, login, splash cek sesi, `AuthInterceptor`, single-flight refresh (`TokenAuthenticator`), logout, sesi terenkripsi (`AndroidKeyStore` + DataStore) | Selesai (Client) |
| 2 | **Authorization** | Dual-role UI (`mahasiswa` & `satgas_bem`) beserta pembatasan tombol/aksi berdasarkan peran dan kepemilikan | Selesai (Client) |
| 3 | **Navigasi & Routing** | **18 layar** multihalaman menggunakan Navigation Compose (`PetaNavigasi` & `DestinasiNavigasi`) | Selesai (Client) |
| 4 | **State Management** | Arsitektur **MVVM** dengan `StateFlow` (13 ViewModel + `PenyediaViewModel.Factory`) terpisah dari UI | Selesai (Client) |
| 5 | **Tabel / Entitas Data** | **8 entitas utama berelasi** di backend, dipetakan ke **7 file DTO** di `modeldata/` | Dikelola di Repo Backend (`0177_API_LaporASA`) |
| 6 | **Fitur CRUDS Lengkap** | **5 fitur CRUDS penuh** (`Aduan`, `Bukti`, `Log Advokasi`, `Kontak Darurat`, `Artikel Edukasi`) + modul `Konsultasi` (*mark read* & *soft delete*) | Selesai (Client) |
| 7 | **REST API Integration** | **31 endpoint `/api/*`** diintegrasikan via 6 Retrofit service (`apiservice/`) | Selesai (Client) |
| 8 | **Database** | MySQL via backend Sequelize; klien Android **tidak menggunakan Room Database** (hanya DataStore terenkripsi untuk sesi) | Dikelola di Repo Backend (`0177_API_LaporASA`) |
| 9 | **File Storage** | SAF `OpenDocument`, validasi magic bytes & maks. 5 MB, upload multipart, tanda terima `.txt`, salinan lokal + `FileProvider` (`HalamanBerkasLokal`) | Selesai (Client) |
| 10 | **UI / UX** | Antarmuka **Jetpack Compose** & Material 3 (18 layar + 7 komponen reusable) | Selesai (Client) |
| 11 | **Laporan Progress GitHub** | **243 commit bertahap** lintas 20–30 Desember 2026 (melebihi syarat minimal 30 commit) | Selesai (Client) |

## 5. Peta Layar, Navigasi & Pemetaan Model Data

### Daftar Rute Aplikasi (`DestinasiNavigasi` — 18 Layar)

| Rute | Layar Composable | Akses Peran | ViewModel |
| :--- | :--- | :--- | :--- |
| `splash` | `HalamanSplash` | Publik | `SesiViewModel` (via `PetaNavigasi`) |
| `login` | `HalamanLogin` | Publik | `LoginViewModel` |
| `register` | `HalamanRegister` | Publik | `RegisterViewModel` |
| `beranda_mahasiswa` | `HalamanBerandaMahasiswa` | `mahasiswa` | `BerandaViewModel` |
| `beranda_satgas` | `HalamanBerandaSatgas` | `satgas_bem` | `BerandaViewModel` |
| `daftar_aduan?tab={tab}` | `HalamanDaftarAduan` | Terautentikasi | `DaftarAduanViewModel` |
| `detail_aduan/{reportId}` | `HalamanDetailAduan` | Terautentikasi | `DetailAduanViewModel` |
| `form_aduan?reportId={reportId}` | `HalamanFormAduan` | `mahasiswa` | `FormAduanViewModel` |
| `bukti/{reportId}` | `HalamanBukti` | Terautentikasi (kelola: `mahasiswa`) | `BuktiViewModel` |
| `konsultasi/{reportId}` | `HalamanKonsultasi` | Terautentikasi | `KonsultasiViewModel` |
| `linimasa/{reportId}` | `HalamanLinimasa` | Terautentikasi | `LinimasaViewModel` |
| `form_log/{reportId}?logId={logId}` | `HalamanFormLog` | `satgas_bem` (handler kasus) | `LinimasaViewModel` |
| `hotline` | `HalamanHotline` | Terautentikasi (kelola: `satgas_bem`) | `HotlineViewModel` |
| `form_hotline?hotlineId={hotlineId}` | `HalamanFormHotline` | `satgas_bem` | `HotlineViewModel` |
| `artikel` | `HalamanArtikel` | Terautentikasi (kelola: `satgas_bem`) | `ArtikelViewModel` |
| `detail_artikel/{articleId}` | `HalamanDetailArtikel` | Terautentikasi (kelola: `satgas_bem`) | `ArtikelViewModel` |
| `form_artikel?articleId={articleId}` | `HalamanFormArtikel` | `satgas_bem` | `ArtikelViewModel` |
| `berkas_lokal` | `HalamanBerkasLokal` | `mahasiswa` | `BerkasLokalViewModel` |

### Pemetaan DTO Klien ke Entitas Backend

| File Model (`modeldata/`) | Entitas / Tabel Backend | Model / Wrapper Utama |
| :--- | :--- | :--- |
| `DataApi.kt` | Format respons & paginasi API | `DataApi<T>`, `MetaPaginasi`, `BooleanIntTypeAdapter` |
| `DataAuth.kt` | `users`, `refresh_tokens` | `DataUser`, `DataPenggunaRingkas`, `PeranPengguna`, request/response auth |
| `DataAduan.kt` | `reports` | `DataAduan`, `AduanRequest`, `UbahStatusRequest`, `StatusAduan`, `KategoriAduan` |
| `DataBukti.kt` | `evidences` + berkas perangkat | `DataBukti`, `UpdateBuktiRequest`, `DataBerkasLokal` |
| `DataPesan.kt` | `consultation_messages` | `DataPesan`, `KirimPesanRequest` |
| `DataLog.kt` | `advocacy_logs` | `DataLog`, `LogRequest` |
| `DataDirektori.kt` | `emergency_hotlines`, `education_articles` | `DataHotline`, `HotlineRequest`, `DataArtikel`, `ArtikelRequest`, `KategoriDirektori` |

## 6. Struktur Direktori

```text
0177_LaporASA/
├── README.md
├── build.gradle.kts
├── gradle.properties
├── gradlew
├── gradlew.bat
├── settings.gradle.kts
├── app/
│   ├── build.gradle.kts
│   └── src/
│       └── main/
│           ├── AndroidManifest.xml
│           ├── java/
│           │   └── com/example/laporasa/
│           │       ├── LaporAsaApp.kt
│           │       ├── MainActivity.kt
│           │       ├── apiservice/
│           │       │   ├── AuthApiService.kt
│           │       │   ├── AuthInterceptor.kt
│           │       │   ├── EvidenceApiService.kt
│           │       │   ├── LogApiService.kt
│           │       │   ├── MessageApiService.kt
│           │       │   ├── ReportApiService.kt
│           │       │   ├── ResourceApiService.kt
│           │       │   └── TokenAuthenticator.kt
│           │       ├── modeldata/
│           │       │   ├── DataAduan.kt
│           │       │   ├── DataApi.kt
│           │       │   ├── DataAuth.kt
│           │       │   ├── DataBukti.kt
│           │       │   ├── DataDirektori.kt
│           │       │   ├── DataLog.kt
│           │       │   └── DataPesan.kt
│           │       ├── repositori/
│           │       │   ├── ContainerApp.kt
│           │       │   ├── FileStorageHelper.kt
│           │       │   ├── RepositoriAduan.kt
│           │       │   ├── RepositoriAuth.kt
│           │       │   ├── RepositoriBukti.kt
│           │       │   ├── RepositoriDirektori.kt
│           │       │   ├── RepositoriLog.kt
│           │       │   ├── RepositoriPesan.kt
│           │       │   └── TokenManager.kt
│           │       ├── ui/
│           │       │   └── theme/
│           │       │       ├── Color.kt
│           │       │       ├── Theme.kt
│           │       │       └── Type.kt
│           │       ├── uicontroller/
│           │       │   ├── PetaNavigasi.kt
│           │       │   └── route/
│           │       │       └── DestinasiNavigasi.kt
│           │       ├── util/
│           │       │   ├── FormatTanggal.kt
│           │       │   ├── PemetaanError.kt
│           │       │   └── Validator.kt
│           │       ├── view/
│           │       │   ├── HalamanArtikel.kt
│           │       │   ├── HalamanBerandaMahasiswa.kt
│           │       │   ├── HalamanBerandaSatgas.kt
│           │       │   ├── HalamanBerkasLokal.kt
│           │       │   ├── HalamanBukti.kt
│           │       │   ├── HalamanDaftarAduan.kt
│           │       │   ├── HalamanDetailAduan.kt
│           │       │   ├── HalamanDetailArtikel.kt
│           │       │   ├── HalamanFormAduan.kt
│           │       │   ├── HalamanFormArtikel.kt
│           │       │   ├── HalamanFormHotline.kt
│           │       │   ├── HalamanFormLog.kt
│           │       │   ├── HalamanHotline.kt
│           │       │   ├── HalamanKonsultasi.kt
│           │       │   ├── HalamanLinimasa.kt
│           │       │   ├── HalamanLogin.kt
│           │       │   ├── HalamanRegister.kt
│           │       │   ├── HalamanSplash.kt
│           │       │   └── komponen/
│           │       │       ├── ChipStatus.kt
│           │       │       ├── DialogKonfirmasi.kt
│           │       │       ├── SearchBar.kt
│           │       │       ├── TampilanError.kt
│           │       │       ├── TampilanKosong.kt
│           │       │       ├── TampilanLoading.kt
│           │       │       └── TextFieldValidasi.kt
│           │       └── viewmodel/
│           │           ├── ArtikelViewModel.kt
│           │           ├── BerandaViewModel.kt
│           │           ├── BerkasLokalViewModel.kt
│           │           ├── BuktiViewModel.kt
│           │           ├── DaftarAduanViewModel.kt
│           │           ├── DetailAduanViewModel.kt
│           │           ├── FormAduanViewModel.kt
│           │           ├── HotlineViewModel.kt
│           │           ├── KonsultasiViewModel.kt
│           │           ├── LinimasaViewModel.kt
│           │           ├── LoginViewModel.kt
│           │           ├── PenyediaViewModel.kt
│           │           ├── RegisterViewModel.kt
│           │           └── SesiViewModel.kt
│           └── res/
│               ├── drawable/
│               ├── mipmap-anydpi-v26/
│               ├── mipmap-hdpi/
│               ├── mipmap-mdpi/
│               ├── mipmap-xhdpi/
│               ├── mipmap-xxhdpi/
│               ├── mipmap-xxxhdpi/
│               ├── values/
│               │   ├── colors.xml
│               │   ├── strings.xml
│               │   └── themes.xml
│               └── xml/
│                   ├── backup_rules.xml
│                   ├── data_extraction_rules.xml
│                   ├── file_paths.xml
│                   └── network_security_config.xml
└── gradle/
    ├── gradle-daemon-jvm.properties
    ├── libs.versions.toml
    └── wrapper/
        └── gradle-wrapper.properties
```

## 7. Cara Menjalankan di Lokal (Android Studio)

1. **Jalankan backend terlebih dahulu:** ikuti panduan pada repositori **`0177_API_LaporASA`** (nyalakan MySQL dengan database `laporasa_db`, jalankan `npm install`, konfigurasi `.env`, `npm run seed`, lalu `npm run dev`). Verifikasi server aktif di `GET http://localhost:3000/api/health`.
2. **Buka proyek di Android Studio:** clone repositori ini, buka folder proyek `0177_LaporASA`, lalu tunggu hingga **Gradle Sync** selesai.
3. **Atur alamat server (`BASE_URL`) pada `app/build.gradle.kts`:**
   - **Android Emulator:** gunakan nilai bawaan `http://10.0.2.2:3000/` (wajib diakhiri garis miring `/`).
   - **Perangkat fisik (HP Android):** ganti `10.0.2.2` dengan alamat IP Wi-Fi/hotspot laptop pada jaringan yang sama (misalnya `http://192.168.1.10:3000/`), lalu sesuaikan konfigurasi cleartext HTTP pada `app/src/main/res/xml/network_security_config.xml` bila diperlukan. Lakukan **Sync Now** setelah mengubah `BASE_URL`.
4. **Jalankan aplikasi (`Run`):** pilih emulator atau perangkat fisik dengan minimal **Android 8.0 / API 26** (`minSdk = 26`).
5. **Akun uji coba bawaan dari seeder backend (`0177_API_LaporASA`):**
   - **Akun `satgas_bem`:** `satgas@laporasa.umy.ac.id` / `Satgas12345!` (NIM `BEM2026001`, inisial `STG-01`)
   - **Akun `mahasiswa`:** `mahasiswa@umy.ac.id` / `Mahasiswa123!` (NIM `20240140177`, inisial `NS-01`)

## 8. Integrasi API & Skenario Pengujian Klien

### Alur Autentikasi & Sesi Otomatis
1. Pengguna masuk lewat `HalamanLogin` (`POST api/auth/login`); `access_token` dan `refresh_token` dienkripsi ke DataStore via `TokenManager`.
2. Setiap request terlindungi otomatis diberi header `Authorization: Bearer <access_token>` oleh `AuthInterceptor`.
3. Jika server membalas HTTP `401` karena access token kedaluwarsa, `TokenAuthenticator` memanggil `POST api/auth/refresh` secara sinkron (`refreshTokenCall`) lalu mengulangi request satu kali dengan token baru.
4. Jika refresh token tidak valid atau dicabut, sesi lokal dihapus dan `PetaNavigasi` mengarahkan ulang ke `HalamanLogin`.

### Daftar Endpoint yang Dikonsumsi (31 Endpoint `/api/*`)

| Retrofit Service | Method | Endpoint | Catatan / Parameter |
| :--- | :--- | :--- | :--- |
| **`AuthApiService`** | `POST` | `api/auth/register` | Registrasi akun `mahasiswa` |
| **`AuthApiService`** | `POST` | `api/auth/login` | Simpan sesi & token terenkripsi |
| **`AuthApiService`** | `POST` | `api/auth/refresh` | `refresh` (`suspend`) & `refreshTokenCall` (sinkron OkHttp) |
| **`AuthApiService`** | `POST` | `api/auth/logout` | Cabut sesi di server & bersihkan DataStore |
| **`ReportApiService`** | `POST` | `api/reports` | Kirim aduan baru (`is_anonymous`) |
| **`ReportApiService`** | `GET` | `api/reports` | Query: `q`, `status`, `page`, `limit` (maks. `20`) |
| **`ReportApiService`** | `GET` | `api/reports/{id}` | Detail aduan beserta `evidences` |
| **`ReportApiService`** | `PUT` | `api/reports/{id}` | Edit aduan pemilik saat status `submitted` |
| **`ReportApiService`** | `PATCH` | `api/reports/{id}/claim` | Klaim kasus oleh `satgas_bem` (refresh otomatis saat `409`) |
| **`ReportApiService`** | `PATCH` | `api/reports/{id}/status` | Transisi `in_investigation` / `resolved` / `escalated` |
| **`ReportApiService`** | `DELETE` | `api/reports/{id}` | Batalkan aduan pemilik saat status `submitted` |
| **`EvidenceApiService`** | `POST` | `api/evidences` | `@Multipart` (`file`, `report_id`, `deskripsi`, maks. `5 MB`) |
| **`EvidenceApiService`** | `GET` | `api/evidences` | Query: `report_id`, `q` |
| **`EvidenceApiService`** | `PUT` | `api/evidences/{id}` | Edit deskripsi bukti |
| **`EvidenceApiService`** | `DELETE` | `api/evidences/{id}` | Hapus bukti digital |
| **`MessageApiService`** | `GET` | `api/reports/{id}/messages` | Query: `after` (polling 3 detik), `q` |
| **`MessageApiService`** | `POST` | `api/reports/{id}/messages` | Kirim pesan konsultasi |
| **`MessageApiService`** | `PUT` | `api/reports/{id}/messages/read` | Tandai pesan lawan bicara terbaca |
| **`MessageApiService`** | `DELETE` | `api/messages/{id}` | Tarik pesan (*soft delete*) |
| **`LogApiService`** | `GET` | `api/reports/{id}/logs` | Query: `q` |
| **`LogApiService`** | `POST` | `api/reports/{id}/logs` | Buat log resmi atau draf (khusus handler kasus) |
| **`LogApiService`** | `PUT` | `api/logs/{id}` | Edit draf log (`next_schedule: null` dikirim eksplisit) |
| **`LogApiService`** | `DELETE` | `api/logs/{id}` | Hapus draf log |
| **`ResourceApiService`** | `GET` | `api/hotlines` | Query: `q` |
| **`ResourceApiService`** | `POST` | `api/hotlines` | Tambah kontak darurat (`satgas_bem`) |
| **`ResourceApiService`** | `PUT` | `api/hotlines/{id}` | Edit kontak darurat (`satgas_bem`) |
| **`ResourceApiService`** | `DELETE` | `api/hotlines/{id}` | Hapus kontak darurat (`satgas_bem`) |
| **`ResourceApiService`** | `GET` | `api/articles` | Query: `q` |
| **`ResourceApiService`** | `POST` | `api/articles` | Tambah artikel edukasi (`satgas_bem`) |
| **`ResourceApiService`** | `PUT` | `api/articles/{id}` | Edit artikel edukasi (`satgas_bem`) |
| **`ResourceApiService`** | `DELETE` | `api/articles/{id}` | Hapus artikel edukasi (`satgas_bem`) |

### Skenario Pengujian Utama Sisi Klien
- **Validasi Register & Aduan (`Validator`):** input NIM non-11 digit, `nama_lengkap` berisi angka/simbol, format email tidak valid (mis. diawali titik), judul angka murni, kronologi full emoji, atau kategori di luar whitelist `KategoriAduan` ditolak di sisi klien sebelum request dikirim.
- **Validasi Berkas Bukti (`FileStorageHelper`):** berkas `0 byte`, ukuran `> 5 MB`, ekstensi selain `.jpg`/`.jpeg`/`.png`/`.pdf`, serta berkas palsu (*rename* ekstensi tanpa *magic bytes* valid) ditolak langsung di UI.
- **Masking & Transisi Status:** akun `satgas_bem` hanya melihat `Pelapor <INISIAL>` / `Tiket <ticket_code>`, sementara akun `mahasiswa` melihat label `(Disamarkan ke Satgas)` pada mode anonim. Transisi status tidak dapat mundur ataupun melompati alur.
- **Penyimpanan Lokal & Offline Receipt:** tombol `Simpan Lokal` pada `Detail Aduan` membuat `TandaTerima_<KODE_TIKET>.txt` dan dapat dibuka lewat `HalamanBerkasLokal` menggunakan `FileProvider`.

## 9. Progress Pengembangan (Weekly Progress)

Seluruh riwayat berikut direkonstruksi dari commit bertahap repositori (**total 243 commit** lintas 20–30 Desember 2026):

### Tahap 1 (20 Desember 2026) — Lapisan Networking & Autentikasi API (24 commit)
- **Service Autentikasi & Interceptor** (`6ea51a3`–`7e63faa`): Inisialisasi `AuthApiService.kt` (endpoint register, login, refresh, logout) dan `AuthInterceptor.kt` (`intercept` & `isPublicAuthEndpoint`).
- **Service Bukti, Pesan & Aduan** (`454503e`–`22c9e29`): Pembuatan `EvidenceApiService.kt` (upload/get/update/delete), `MessageApiService.kt`, dan `ReportApiService.kt`.
- **Service Resource & Auto-Refresh Token** (`6f46aa1`–`aac2384`): Implementasi `ResourceApiService.kt` (CRUD hotline & artikel) serta `TokenAuthenticator.kt` lengkap dengan logika refresh token, `isNoRefreshEndpoint`, dan batas retry.

### Tahap 2 (23 Desember 2026) — Model Data, Repositori, Keamanan Sesi & Navigasi (65 commit)
- **Model Data / DTO** (`4153754`–`a2c8569`): Pembuatan `DataAduan.kt` (`StatusAduan`, `DataAduan`, `AduanRequest`, `UbahStatusRequest`), `DataApi.kt` (`MetaPaginasi`, `BooleanIntTypeAdapter`), `DataAuth.kt`, `DataBukti.kt`, `DataDirektori.kt`, `DataLog.kt`, dan `DataPesan.kt` (18 commit).
- **Dependency Injection & Penyimpanan Berkas** (`11c6e07`–`1f6b99d`): Konfigurasi `ContainerApp.kt` (custom Gson serializer `LogRequest`, logging interceptor, dual `OkHttpClient` & `Retrofit`, inisialisasi service & repositori) serta `FileStorageHelper.kt` (11 commit).
- **Lapisan Repositori & TokenManager** (`8a791b6`–`00cc4c1`): Implementasi `RepositoriAduan.kt`, `RepositoriAuth.kt`, `RepositoriBukti.kt`, `RepositoriDirektori.kt`, `RepositoriLog.kt`, `RepositoriPesan.kt`, serta `TokenManager.kt` berbasis DataStore terenkripsi (34 commit).
- **Rute & Graf Navigasi** (`a0e1711`, `8dec044`): Pembuatan `DestinasiNavigasi.kt` dan `PetaNavigasi.kt` (2 commit).

### Tahap 3 (26 Desember 2026) — Utilitas, Komponen Reusable & Antarmuka Compose (58 commit)
- **Utilitas & Validasi** (`29be9b8`–`ecbb927`): Pembuatan `FormatTanggal.kt`, `PemetaanError.kt`, dan `Validator.kt` (4 commit).
- **Komponen UI Reusable** (`8d511fb`–`3d59f84`): Pembuatan `ChipStatus.kt`, `DialogKonfirmasi.kt`, `KomponenSearchBar.kt`, `TampilanError.kt`, `TampilanKosong.kt`, `TampilanLoading.kt`, dan `TextFieldValidasi.kt` (7 commit).
- **Layar Utama, Aduan & Direktori** (`29ce8fa`–`47243f3`): Implementasi `HalamanArtikel.kt`, `HalamanBerandaMahasiswa.kt`, `HalamanBerandaSatgas.kt`, `HalamanBerkasLokal.kt`, `HalamanBukti.kt`, `HalamanDaftarAduan.kt`, `HalamanDetailAduan.kt`, `HalamanDetailArtikel.kt`, `HalamanFormAduan.kt`, `HalamanFormArtikel.kt`, dan `HalamanFormHotline.kt` (13 commit).
- **Layar Log, Konsultasi, Linimasa & Auth** (`c02860a`–`71129c2`): Implementasi `HalamanFormLog.kt`, `HalamanHotline.kt`, `HalamanKonsultasi.kt` (beserta polling & `GelembungPesan`), `HalamanLinimasa.kt`, `HalamanLogin.kt`, `HalamanRegister.kt`, dan `HalamanSplash.kt` (34 commit).

### Tahap 4 (29 Desember 2026) — ViewModel, Konfigurasi Proyek & Finalisasi Validasi (95 commit)
- **Lapisan ViewModel (MVVM)** (`2f71f4d`–`bca8692`): Implementasi 13 ViewModel (`ArtikelViewModel`, `BerandaViewModel`, `BerkasLokalViewModel`, `BuktiViewModel`, `DaftarAduanViewModel`, `DetailAduanViewModel`, `FormAduanViewModel`, `HotlineViewModel`, `KonsultasiViewModel`, `LinimasaViewModel`, `LoginViewModel`, `RegisterViewModel`, `SesiViewModel`) dan `PenyediaViewModel.kt` (82 commit).
- **Entry Point & Konfigurasi Android** (`fb5700a`–`90ec879`): Konfigurasi `LaporAsaApp.kt`, `MainActivity.kt`, `AndroidManifest.xml`, `app/build.gradle.kts`, `file_paths.xml`, dan `network_security_config.xml` (6 commit).
- **Perbaikan Akhir & Kelengkapan Repo** (`a74b94d`–`189c0d3`): Wiring `PetaNavigasi` di `MainActivity.kt`, penambahan whitelist `KategoriAduan`, penguatan aturan `Validator.kt`, perubahan kategori aduan ke `FilterChip` dan pembatasan `yearRange` `DatePicker` (`HalamanFormAduan.kt` & `HalamanLinimasa.kt`), label anonim `(Disamarkan ke Satgas)` di `DetailAduanViewModel.kt`, serta penambahan konfigurasi Gradle, theme, resource, dan `.gitignore` (7 commit).

### Dokumentasi (30 Desember 2026) — Inisialisasi README (1 commit)
- **Dokumentasi Awal** (`1bb5bb5`): Pembuatan `README.md`.
