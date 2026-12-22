# UmbraHeroes (plugin Paper 1.21.x)

Pilih karakter orisinal (hero, villain, anti-hero), dapat zirah berwarna, senjata, dan 3 skill.
Versi awal ini berisi 4 karakter: Umbra (anti-hero), Pyra, Volt, dan Bastion (hero).

## Build lokal (opsional)
Butuh Java 21 dan Maven.

    mvn package

Hasilnya `target/UmbraHeroes.jar`. Taruh di folder `plugins/` server Paper 1.21.x lalu restart.
Untuk main sendiri, jalankan server Paper lokal dan masuk lewat `localhost`.

## Cara main
- `/hero` membuka menu pilihan karakter
- `/hero list` daftar karakter, `/hero <id>` pilih, `/hero off` lepas
- Admin: `/hero <id> <pemain>` dan `/hero off <pemain>`
- Slot 1 senjata. Slot 2-4 skill: klik kanan item untuk memakai.
- Bar di bawah layar menunjukkan jeda tiap skill.

## Keamanan inventaris
Saat memilih karakter, isi inventarismu disimpan ke `plugins/UmbraHeroes/snapshots/`
dan dikembalikan saat `/hero off`, keluar server, atau server dimatikan.
Kalau server mati mendadak, inventaris dikembalikan saat kamu masuk lagi.
Item kit tidak bisa dibuang atau dipindah.

## Config
`config.yml`: `damage-players`, `damage-multiplier`, `cooldown-multiplier`.

## Skin
Plugin server tidak bisa mengganti skin pemain. Pemain memakai skin masing-masing.
Zirah berwarna dan partikel yang membedakan karakter. Untuk skin khusus tiap karakter,
pasang plugin SkinsRestorer atau pakai resource pack.

## Menambah karakter
Di `Heroes.java`, salin satu blok `add(new Hero(...))`, ganti id, nama, warna, dan skill.
Skill baru ditulis sebagai `public static void namaSkill(Player p)` di `Abilities.java`.
Menu mendukung sampai 14 karakter; untuk lebih banyak, tambahkan halaman di `HeroMenu.java`.

## Status
Kode ini belum dikompilasi dan belum diuji di dalam game. Kalau ada error build
atau skill yang terasa kurang pas, kirim pesan errornya dan akan diperbaiki.
