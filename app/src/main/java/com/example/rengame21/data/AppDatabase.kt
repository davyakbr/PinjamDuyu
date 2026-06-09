package com.example.rengame21.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        User::class,
        Produk::class,
        Cart::class,
        CartItem::class,
        Peminjaman::class,
        DetailPeminjaman::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun produkDao(): ProdukDao
    abstract fun cartDao(): CartDao
    abstract fun peminjamanDao(): PeminjamanDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "rengame21_database"
                )
                .addCallback(AppDatabaseCallback(scope))
                .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class AppDatabaseCallback(
        private val scope: CoroutineScope
    ) : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                scope.launch(Dispatchers.IO) {
                    populateDatabase(database.userDao(), database.produkDao())
                }
            }
        }

        suspend fun populateDatabase(userDao: UserDao, produkDao: ProdukDao) {
            // Seed Admin Account
            userDao.insertUser(
                User(
                    name = "Admin QA",
                    email = "admin@rentgame.com",
                    password = "admin123",
                    role = "admin"
                )
            )

            // Seed Pembeli Account
            userDao.insertUser(
                User(
                    name = "Pembeli QA",
                    email = "pembeli@rentgame.com",
                    password = "pembeli123",
                    role = "pembeli"
                )
            )

            // Seed Initial Products
            produkDao.insertProduk(
                Produk(
                    namaProduk = "Elden Ring Online",
                    deskripsi = "Nikmati petualangan fantasi RPG aksi berlatar dunia megah The Lands Between dengan sewa mingguan hemat.",
                    kategori = "game",
                    hargaSewa = 45000,
                    stok = 5,
                    gambarUri = "",
                    linkAkses = "https://github.com/davy/elden-ring-keys"
                )
            )

            produkDao.insertProduk(
                Produk(
                    namaProduk = "Android Custom Launcher Pro",
                    deskripsi = "Ubah total tampilan smartphone Android Anda dengan launcher responsif, bergaya glassmorphism, dan hemat baterai.",
                    kategori = "android",
                    hargaSewa = 15000,
                    stok = 12,
                    gambarUri = "",
                    linkAkses = "https://github.com/davy/custom-launcher-apk"
                )
            )

            produkDao.insertProduk(
                Produk(
                    namaProduk = "Minecraft Bedrock Edition",
                    deskripsi = "Jelajahi dunia tanpa batas dan bangun apa saja mulai dari rumah sederhana hingga kastil termegah secara bersama-sama.",
                    kategori = "game",
                    hargaSewa = 20000,
                    stok = 8,
                    gambarUri = "",
                    linkAkses = "https://github.com/davy/minecraft-bedrock"
                )
            )
        }
    }
}
