# Mango di atas Mihon

Branch `mihon-base` = Mihon asli + perubahan Mango. Branch `main` (berbasis Komikku) tidak disentuh.

Commit dasar Mihon: 465689475788040c22005ea8711081c732849526 (v0.21.3)

## Aturan

- Kode Mango ditaruh di folder `mango/` (`app/src/main/java/mango/`). File Mihon hanya diberi kait pendek.
- File Mihon tidak dihapus. Cukup berhenti dipanggil.
- Setiap perubahan pada file Mihon diberi komentar `// Mango:` dan dicatat di bawah.

## Update Mihon

    git fetch https://github.com/mihonapp/mihon main
    git merge FETCH_HEAD

## File Mihon yang diubah

- `app/build.gradle.kts` : applicationId `app.mango.test`, nama aplikasi `MangoTest`

## File milik Mango

- `.github/workflows/build-apk.yml`
- `app/src/release/res/` : nama dan ikon aplikasi

## Belum dipindah

- [ ] Tampilan: title bar gradient, floating nav, tombol morph, ikon
- [ ] Reader: dock, filter blue light
- [ ] Detail: tombol scroll up dan filter, cari chapter
- [ ] Recents gabungan (newly added, updates, history)
- [ ] Fitur Komikku (feed, suggestion, merge): kapan-kapan kalau perlu
