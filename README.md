# androidIDE

IDE Android yang berjalan di perangkat Android — semua build dilakukan di **GitHub Actions** (tanpa tool lokal seperti Android Studio / SDK di PC).

## Fitur utama

1. **Editor kode** — [sora-editor](https://github.com/Rosemoe/sora-editor): editor native Android, multi-tab, simpan, push per file ke GitHub.
2. **Riwayat proyek** — daftar semua proyek tersimpan; editor memuat **seluruh isi repo langsung dari GitHub** (Git Trees API), termasuk file lama.
3. **Integrasi GitHub penuh** — buat repo, push, baca isi repo, **hapus repo**, picu build, ambil **log build nyata dari GitHub Actions**.
4. **Notifikasi build** — push notifikasi saat build berjalan / error / berhasil.
5. **Token aman** — GitHub PAT Classic disimpan terenkripsi (EncryptedSharedPreferences), diverifikasi + scope ditampilkan saat disimpan.
6. **5 mode build** — Debug / Release / Release + Debug (2 APK) / AAB / Run Console (Web).

## Alur aplikasi (4 langkah)

1. **Privasi & keamanan** — penjelasan pemakaian data/token; wajib disetujui.
2. **Izin akses**
   - **Notifikasi** (wajib): push notifikasi status build.
   - **Penyimpanan** (disarankan): import file, pilih folder sebagai repo.
   - **Latar belakang** (disarankan): pengecualian optimasi baterai agar progres tidak dimatikan sistem.
3. **Token GitHub Classic** — layar berisi:
   - Cara mengambil token: `github.com → Settings → Developer settings → Personal access tokens → Tokens (classic) → Generate new token (classic)`
   - Scope yang dicentang:
     - ✅ **repo** (WAJIB) — buat repo, push kode, baca isi repo, build & log Actions
     - ✅ **workflow** (WAJIB) — membuat/mengubah `.github/workflows/*`
     - ✅ **delete_repo** (WAJIB) — hapus repo dari aplikasi
     - ⬜ **read:org** (opsional, untuk repo organisasi)
   - Tombol langsung membuka halaman pembuatan token dengan scope terisi:
     `https://github.com/settings/tokens/new?scopes=repo,workflow,delete_repo&description=androidIDE`
   - Token diverifikasi ke API (login + daftar scope aktual dari header `X-OAuth-Scopes`) sebelum disimpan.
4. **HOME** — "Riwayat Proyek" (kartu per proyek: nama, template, package, minSdk, status repo + tombol hapus repo) dan tombol **+** untuk proyek baru.

## Alur proyek baru

1. Tekan tombol **+**
2. Pilih template: **Empty Activity**, **Compose**, **Library**, **Web**
3. Isi: nama APK, package, dropdown **SDK minimum 28–35**, dropdown **Kotlin/Java**
   - Template **Compose wajib Kotlin** (tanpa XML sebagai layout)
   - Template **Web** memakai HTML + CSS + JS
4. Masuk ke editor → struktur hello world **otomatis dibuat dan dipush** ke repo GitHub (sesuai nama + package).

## Alur editor

- Tab file = gabungan file lokal + **seluruh isi repo dari GitHub** (riwayat proyek utuh).
- File yang belum ada lokal diunduh dari GitHub saat dibuka.
- [Simpan] = lokal; [Push] = unggah file ke GitHub; [Muat ulang] = segarkan daftar file repo.
- Ikon palu → layar Build.

## Dua workflow yang dibedakan

| Workflow | Lokasi | Fungsi |
|----------|--------|--------|
| `build.yml` | repo `androidIDE` (main) | **Build APK androidIDE itu sendiri** — dipicu manual (mis. lewat PhoneIDE), input `debug`/`release`/`both`/`aab` |
| `androidide.yml` | di-generate ke setiap proyek pengguna | **Build APK proyek dari dalam aplikasi androidIDE** — input `debug`/`release`/`both`/`aab`/`console` |

## Hasil build: unduh dari artifact (bukan install)

Saat build proyek pengguna **berhasil**:
1. Layar Build menampilkan daftar **artifact GitHub Actions** (APK/AAB/zip web) beserta ukurannya.
2. Tombol **Unduh** menyimpan artifact (zip berisi APK/AAB) ke folder **Download** perangkat (MediaStore di Android 10+, folder internal aplikasi di versi lama).
3. Aplikasi **tidak melakukan install otomatis** — pengguna mengunduh dari artifact lalu memasang sendiri.
4. Notifikasi muncul saat unduhan selesai.

## Alur build

| Mode | Aksi di workflow |
|------|------------------|
| Build Debug | `assembleDebug` → 1 APK debug |
| Build Release | `assembleRelease` → 1 APK release |
| Build Release + Debug | kedua APK (2 APK) |
| Build AAB | `bundleDebug` + `bundleRelease` |
| Run Console | template Web → dipaketkan artifact `web-console` |

Log diambil NYATA dari API GitHub Actions (`runs → jobs → logs`), polling 5 detik, plus notifikasi berjalan/error/berhasil.

## Desain UI

**Warna utama** (tema gelap kebiruan, aksen terbatas — pola Material Dark):

| Peran | Warna | Hex |
|-------|-------|-----|
| Latar utama (screen) | Biru-hitam pekat | `#0B0E14` |
| Surface (kartu, bar) | Biru keabu-abuan | `#141922` |
| Surface variant (status, chip area) | Abu kebiruan | `#1C2330` |
| Primary (tombol utama, aksen) | Biru elektrik | `#4F8CFF` |
| Sukses / repo tersambung | Hijau mint | `#35D0A0` |
| Build berjalan | Amber | `#FFB454` |
| Error / hapus | Merah koral | `#FF5C5C` |
| Teks utama | Putih keabu | `#E8ECF1` |

**Tata letak:**
- Layar onboarding (privasi → izin → token): konten scroll tengah, tombol utama **full-width di bawah**.
- HOME: TopAppBar (judul + ikon token), judul seksi "Riwayat Proyek", daftar kartu proyek (rounded 12dp) dengan tombol hapus di kanan, **FAB + di kanan bawah**.
- Editor: TopAppBar aksi (Simpan, Push, Muat ulang, Build), chip file horizontal di bawahnya, status repo, editor memenuhi sisa layar.
- Build: daftar 5 tombol build full-width, kartu status, baris aksi log, panel log monospace.

## Build androidIDE sendiri

Workflow `.github/workflows/build.yml` (pemicu `workflow_dispatch` manual) menerima input `build_type`: `debug` / `release` / `both` / `aab`.

> ⚠️ Aturan: build Actions **tidak dijalankan** sampai dipicu secara eksplisit (perintah `/run`).

## Struktur

```
app/src/main/java/com/androidide/
├── MainActivity.kt        # navigasi layar: Privacy → Permissions → TokenSetup → Home
├── data/
│   ├── Models.kt          # Template, Language, BuildType, ProjectMeta, TokenCheck
│   ├── Storage.kt         # TokenStore (enkripsi), Prefs, ProjectsStore
│   ├── GitHubApi.kt       # Retrofit: repos, contents, trees, actions, delete repo
│   ├── TemplateGenerator.kt  # generator struktur hello world per template
│   └── ProjectRepository.kt  # push, isi repo, hapus repo, dispatch build, polling log
├── ui/                    # Privacy, Permissions, TokenSetup, Home, NewProject, Editor, Build
└── util/NotificationUtil.kt
```
