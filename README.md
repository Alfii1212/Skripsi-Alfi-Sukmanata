# AturDana

Aplikasi Android untuk mencatat keuangan pribadi, mengatur anggaran, dan mengingat tagihan rutin. Transaksi dapat diisi manual atau dibantu scan struk dan bukti pembayaran.

**[Unduh AturDana.apk](https://github.com/Bilcode-Technology/aturdana-joki-kotlin-november2026/releases/download/Release/AturDana.apk)** · **[Cara menggunakan](#cara-menggunakan)** · **[Menjalankan proyek](#menjalankan-proyek)**

Mendukung **Android 7.0 (Nougat / API 24) atau lebih baru**.

## Fitur utama

| Fitur | Kegunaan |
| --- | --- |
| Catatan keuangan | Mencatat pendapatan dan pengeluaran, melihat saldo, serta meninjau riwayat transaksi. |
| Edit transaksi | Mengubah nominal, kategori, tanggal, waktu, dan catatan tanpa menghapus transaksi. |
| Pencarian dan filter | Mencari catatan serta menggabungkan filter tanggal, kategori, nominal, dan sumber manual/scan. |
| Scan bukti transaksi | Mengisi form dari foto struk, bukti transfer, atau screenshot e-wallet, lalu memeriksa hasilnya sebelum disimpan. |
| Anggaran bulanan | Membatasi pengeluaran per kategori dan menyalin anggaran bulan sebelumnya dengan nominal yang bisa disesuaikan. |
| Tagihan dan pemasukan rutin | Membuat jadwal sekali saja, mingguan, atau bulanan, dengan konfirmasi sebelum pencatatan. |
| Analisis AI | Melihat grafik dan ringkasan keuangan, disertai analisis dari Gemini. |
| Panduan interaktif | Belajar melalui enam misi dengan data contoh yang terpisah dari keuangan asli. |
| Personalisasi | Mengubah profil, memilih tema terang/gelap, dan menyembunyikan nominal saldo di Beranda. |

## Cara menggunakan

Setelah memasang APK, daftar atau masuk menggunakan email dan kata sandi. Gunakan menu **Beranda**, **Anggaran**, **Catat**, **Pengingat**, dan **Akun** untuk berpindah fitur.

### Mencatat dan memperbaiki transaksi

1. Buka **Catat**, lalu pilih **Pendapatan** atau **Pengeluaran**.
2. Isi kategori, nominal, catatan bila perlu, serta tanggal dan waktu.
3. Tekan **Simpan Transaksi**.

Untuk memperbaiki data, buka transaksi dari riwayat, pilih **Edit Transaksi**, ubah isinya, lalu tekan **Simpan Perubahan**. Transaksi yang sama akan diperbarui.

### Mencari transaksi

Dari Beranda, ketuk kartu **Pendapatan** atau **Pengeluaran** untuk membuka riwayatnya. Isi kolom pencarian untuk mencari catatan atau keterangan.

Gunakan **Filter lanjutan** untuk memilih kategori, sumber transaksi, dan rentang nominal. Filter ini dapat digabung dengan rentang tanggal. Total yang ditampilkan mengikuti hasil pencarian; **Reset semua filter** menampilkan kembali seluruh transaksi pada jenis yang dipilih.

### Scan struk atau bukti pembayaran

1. Pilih **Scan bukti** di Beranda, atau **Scan bukti transaksi** pada form Catat.
2. Ambil foto atau pilih gambar, lalu tekan **Baca bukti**.
3. Periksa nominal, kategori, tanggal, waktu, dan catatan hasil scan.
4. Untuk bukti transfer/e-wallet, tentukan apakah transaksi merupakan pendapatan atau pengeluaran.
5. Centang konfirmasi pemeriksaan, lalu simpan.

Satu struk menjadi satu transaksi. Rincian barang, diskon, dan pajak yang terbaca masuk ke catatan. Data yang tidak terbaca perlu dilengkapi sendiri. Perhatikan juga transfer antar rekening sendiri agar tidak salah dicatat sebagai pengeluaran.

Scan mendukung rupiah (IDR). Bukti pembayaran yang terdeteksi gagal/tertunda, gambar yang bukan bukti pembayaran, dan beberapa bukti dalam satu gambar akan ditolak. Hasil pembacaan tetap perlu diperiksa, terutama jika gambar buram atau terpotong.

### Membuat dan menyalin anggaran

Buka **Anggaran → Tambah anggaran** untuk menentukan kategori, batas nominal, bulan, dan tahun.

Untuk memakai anggaran bulan sebelumnya:

1. Pilih **Salin anggaran bulan sebelumnya**.
2. Tentukan bulan dan tahun tujuan, lalu tekan **Muat anggaran bulan sebelumnya**.
3. Sesuaikan nominal pada pratinjau.
4. Tekan **Simpan anggaran bulan baru**.

Contoh: memilih Januari 2027 akan mengambil anggaran Desember 2026. Kategori yang sudah memiliki anggaran pada bulan tujuan dilewati, dan anggaran sumber tetap tersimpan. Jika periode tujuan diubah, muat kembali pratinjaunya.

### Menjadwalkan tagihan dan pemasukan rutin

1. Buka **Pengingat → Tambah pengingat**.
2. Isi nama, nominal, jenis pendapatan/pengeluaran, kategori, frekuensi, dan tanggal jatuh tempo.
3. Simpan jadwal. Saat jatuh tempo, buka pengingat dari daftar atau notifikasi.
4. Tekan **Konfirmasi & catat transaksi**, periksa rinciannya, lalu konfirmasikan.

**Membuat jadwal atau menerima notifikasi belum mencatat transaksi.** Pencatatan baru dilakukan setelah konfirmasi pengguna.

| Jadwal | Setelah dikonfirmasi |
| --- | --- |
| Sekali saja | Pengingat ditandai selesai. |
| Mingguan | Jatuh tempo maju tujuh hari. |
| Bulanan | Jatuh tempo maju satu bulan dengan mempertahankan tanggal asal. Bulan yang lebih pendek memakai hari terakhirnya. |

Jadwal yang terlambat maju satu periode setiap konfirmasi agar periode yang terlewat tetap bisa diperiksa. Menghapus pengingat menghentikan jadwal berikutnya dan tetap mempertahankan transaksi yang sudah dicatat.

Untuk menerima notifikasi, aktifkan izin notifikasi Android dan pengaturan notifikasi di **Akun**. Pemeriksaan berjalan sekitar setiap 30 menit saat ada koneksi, serta ketika aplikasi dibuka atau jadwal disimpan. Android dapat menundanya untuk menghemat baterai, sehingga pengingat tidak berbunyi pada jam yang presisi. Setiap jadwal/periode mendapat maksimal satu notifikasi per hari pada perangkat yang sama.

### Belajar dengan data contoh

Buka **Akun → Panduan interaktif**, lalu pilih salah satu dari enam misi. Semua misi bebas dipilih dan diulang. Gunakan **Butuh petunjuk?** saat perlu bantuan; petunjuk juga muncul ketika percobaan belum sesuai misi.

Latihan menampilkan hasil langsung, seperti perubahan saldo, hasil filter, atau jadwal berikutnya. Data contoh tidak mengubah keuangan akun, tidak memakai kamera atau Gemini, dan tidak mengirim notifikasi. Progres disimpan lokal di perangkat. Tanggal contoh sengaja tetap agar latihan dapat diulang dengan hasil yang sama.

### Mengubah tema dan profil

Di **Akun**, pilih pengaturan **Tema** untuk menggunakan **Ikuti perangkat**, **Terang**, atau **Gelap**. Pilihan tema disimpan di perangkat. Gunakan **Edit profil** untuk mengubah nama dan foto profil.

## Menjalankan proyek

Bagian ini ditujukan untuk pengembang yang ingin menjalankan kode sumber atau membuat APK sendiri.

### Prasyarat

| Kebutuhan | Konfigurasi proyek |
| --- | --- |
| IDE | Android Studio yang mendukung Android Gradle Plugin 8.4.1. |
| Java | JDK 17 untuk menjalankan Gradle. |
| Android SDK | Platform API 34 dan Build Tools 34.0.0. |
| Gradle | Versi 8.6, sudah tersedia melalui Gradle Wrapper. |
| Firebase | Authentication, Realtime Database, dan Cloud Storage. |
| Gemini | API key untuk fitur scan dan analisis AI. |
| Perangkat uji | Android 7.0+ atau emulator Android. |

Versi build mengikuti [kompatibilitas Android Gradle Plugin 8.4](https://developer.android.com/build/releases/agp-8-4-0-release-notes#compatibility).

### 1. Clone dan buka proyek

```bash
git clone https://github.com/Bilcode-Technology/aturdana-joki-kotlin-november2026.git aturdana
cd aturdana
```

Buka folder tersebut di Android Studio sebagai proyek yang sudah ada.

### 2. Hubungkan Firebase

Buat proyek di [Firebase Console](https://console.firebase.google.com/), lalu daftarkan aplikasi Android dengan package name **`com.yuch.aturdana`**.

Aktifkan layanan berikut:

| Layanan | Pengaturan dan penggunaan |
| --- | --- |
| Authentication | Aktifkan metode masuk **Email/Password**. |
| Realtime Database | Menyimpan profil, kategori, transaksi, anggaran, dan pengingat. |
| Cloud Storage | Menyimpan foto profil di `images/{uid}/avatar.jpg`. |

Unduh `google-services.json` dari pengaturan aplikasi Firebase, lalu letakkan di **`app/google-services.json`**. Ikuti [panduan resmi menghubungkan Firebase ke Android](https://firebase.google.com/docs/android/setup) jika memerlukan rincian langkahnya.

Aplikasi memakai node database berikut. Perhatikan bahwa nama node transaksi adalah **`transaction`**, dalam bentuk tunggal.

```text
users/{uid}                         Profil pengguna
users/{uid}/categories/{categoryId}  Kategori pengguna
transaction/{transactionId}          Transaksi
budgets/{budgetId}                   Anggaran bulanan
reminders/{reminderId}               Pengingat dan jadwal berulang
```

Atur akses berdasarkan UID pengguna. Daftar transaksi, anggaran, dan pengingat dibaca menggunakan query `orderByChild("user_id").equalTo(uid)`, sehingga aturan akses perlu mendukung query tersebut. Penjelasannya ada pada [aturan berbasis query](https://firebase.google.com/docs/database/security/rules-conditions#query-based_rules) dan [indeks Realtime Database](https://firebase.google.com/docs/database/security/indexing-data).

<details>
<summary>Contoh aturan akses Realtime Database</summary>

Contoh ini membatasi akses ke data milik pengguna dan menyediakan indeks untuk query aplikasi. Uji aturan pada proyek Firebase Anda, termasuk operasi tambah, edit, hapus, dan konfirmasi pengingat.

```json
{
  "rules": {
    ".read": false,
    ".write": false,
    "users": {
      "$uid": {
        ".read": "auth != null && auth.uid == $uid",
        ".write": "auth != null && auth.uid == $uid",
        "categories": {
          ".indexOn": ["type"]
        }
      }
    },
    "transaction": {
      ".indexOn": ["user_id"],
      ".read": "auth != null && query.orderByChild == 'user_id' && query.equalTo == auth.uid",
      "$transactionId": {
        ".read": "auth != null && data.child('user_id').val() == auth.uid",
        ".write": "auth != null && ((!data.exists() && newData.child('user_id').val() == auth.uid) || (data.child('user_id').val() == auth.uid && (!newData.exists() || newData.child('user_id').val() == auth.uid)))"
      }
    },
    "budgets": {
      ".indexOn": ["user_id"],
      ".read": "auth != null && query.orderByChild == 'user_id' && query.equalTo == auth.uid",
      "$budgetId": {
        ".read": "auth != null && data.child('user_id').val() == auth.uid",
        ".write": "auth != null && ((!data.exists() && newData.child('user_id').val() == auth.uid) || (data.child('user_id').val() == auth.uid && (!newData.exists() || newData.child('user_id').val() == auth.uid)))"
      }
    },
    "reminders": {
      ".indexOn": ["user_id"],
      ".read": "auth != null && query.orderByChild == 'user_id' && query.equalTo == auth.uid",
      "$reminderId": {
        ".read": "auth != null && data.child('user_id').val() == auth.uid",
        ".write": "auth != null && ((!data.exists() && newData.child('user_id').val() == auth.uid) || (data.child('user_id').val() == auth.uid && (!newData.exists() || newData.child('user_id').val() == auth.uid)))"
      }
    }
  }
}
```

</details>

<details>
<summary>Contoh aturan akses Cloud Storage untuk foto profil</summary>

```text
rules_version = '2';
service firebase.storage {
  match /b/{bucket}/o {
    match /images/{userId}/{fileName} {
      allow read, write: if request.auth != null
                         && request.auth.uid == userId;
    }
  }
}
```

Lihat [aturan akses Cloud Storage berdasarkan pengguna](https://firebase.google.com/docs/storage/security/rules-conditions#authentication) untuk penjelasan lebih lanjut.

</details>

### 3. Konfigurasi Gemini

Buat API key melalui [Google AI Studio](https://aistudio.google.com/apikey). Informasi autentikasinya tersedia dalam [panduan API key Gemini](https://ai.google.dev/gemini-api/docs/api-key).

Tambahkan konfigurasi berikut ke `local.properties` di root proyek. Pertahankan baris `sdk.dir` yang dibuat Android Studio bila sudah ada.

```properties
GEMINI_API_KEY=isi_api_key_anda
GEMINI_MODEL=gemini-2.5-flash-lite
```

Scan dan analisis AI memakai API key serta model yang sama. Nilai default proyek untuk `GEMINI_MODEL` adalah `gemini-2.5-flash-lite`; jika menggantinya, pilih model yang mendukung input gambar dan keluaran JSON terstruktur. Kedua fitur memerlukan koneksi internet dan akses API yang aktif. Setelah mengubah konfigurasi, build ulang aplikasi.

`local.properties` dan `google-services.json` sudah masuk `.gitignore`. API key saat ini dimasukkan ke APK melalui `BuildConfig`, sehingga untuk distribusi publik pemanggilan Gemini perlu dipindahkan ke backend agar key tidak disertakan dalam aplikasi.

### 4. Jalankan aplikasi

Tunggu **Gradle Sync** selesai, hubungkan perangkat atau jalankan emulator, pilih modul **app**, lalu tekan **Run** di Android Studio. Buat akun uji melalui halaman pendaftaran untuk mencoba fitur yang menggunakan Firebase.

## Build dan lokasi APK

Jalankan perintah dari root proyek:

```bash
# APK untuk pengembangan
./gradlew :app:assembleDebug

# APK release
./gradlew :app:assembleRelease
```

| Build | Lokasi hasil |
| --- | --- |
| Debug | `app/build/outputs/apk/debug/app-debug.apk` |
| Release | `app/build/outputs/apk/release/app-release.apk` |

Di Windows, ganti `./gradlew` dengan `.\gradlew.bat`. Build release saat ini memakai signing debug dari konfigurasi proyek; siapkan signing release sendiri untuk distribusi produksi.

## Pengujian

Untuk menjalankan unit test dan pemeriksaan Android Lint:

```bash
./gradlew :app:testDebugUnitTest :app:lintDebug
```

Untuk menjalankan tes antarmuka, hubungkan perangkat atau emulator, lalu jalankan:

```bash
./gradlew :app:connectedDebugAndroidTest
```

Cakupan pengujian meliputi pembacaan hasil scan dan respons AI, edit transaksi, filter gabungan, jadwal berulang, salin anggaran, misi latihan, serta sinkronisasi navigasi dan animasi fokus. Tes lokal tidak menggantikan uji koneksi Gemini dan aturan akses Firebase pada proyek Anda.

## Data dan privasi

| Data | Penggunaan |
| --- | --- |
| Profil dan data keuangan | Disimpan di Firebase; foto profil menggunakan Cloud Storage. |
| Foto struk/bukti pembayaran | Dikirim ke Gemini saat **Baca bukti** ditekan. Foto tidak disimpan ke database atau Storage aplikasi; foto kamera memakai cache privat aplikasi. |
| Hasil scan yang dikonfirmasi | Disimpan sebagai satu transaksi di `transaction`, dengan catatan di `description` dan penanda `source: "scan"` serta `document_type`. |
| Ringkasan untuk analisis AI | Dikirim ke Gemini untuk menghasilkan penjelasan keuangan. |
| Progres panduan dan preferensi tampilan | Disimpan lokal di perangkat. |

## Teknologi dan struktur proyek

AturDana dibangun dengan **Kotlin**, layout **XML**, dan **Material Components**. Aplikasi memakai Android Navigation untuk perpindahan halaman, WorkManager untuk pekerjaan latar belakang, Firebase untuk akun dan penyimpanan data, Gemini API untuk fitur AI, serta MPAndroidChart untuk grafik.

```text
app/src/main/
├── java/com/yuch/aturdana/
│   ├── data/           Model, adapter, filter, dan logika data
│   ├── guide/          Simulasi panduan interaktif
│   ├── scan/           Pembacaan bukti transaksi dan draf hasil scan
│   ├── ui/             Tema, animasi, dan komponen UI bersama
│   ├── view/           Activity dan Fragment aplikasi
│   ├── GeminiHelper.kt Pemanggilan Gemini untuk analisis AI
│   └── AiWorker.kt     Analisis keuangan di latar belakang
└── res/                Layout, ikon, warna, teks, dan tema
```

## Lisensi

Proyek ini menggunakan [Lisensi MIT](LICENSE).
