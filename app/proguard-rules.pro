# Aturan R8 untuk build rilis Nada Flash.id.
#
# Room, Hilt, Compose, Navigation, coroutines, dan SQLite bundel membawa aturan sendiri di
# dalam pustakanya, jadi di sini hanya yang khusus untuk aplikasi ini.

# Nomor baris tetap terbaca di laporan kerusakan. File mapping.txt dari CI dipakai untuk
# mengembalikan nama aslinya.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Nama konstanta enum disimpan di database sebagai teks (mis. IN_PROGRESS) dan dibaca kembali
# lewat valueOf, jadi nama dan anggota enumnya tidak boleh diubah.
-keepclassmembers enum id.nadaflash.app.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
    <fields>;
}
