package com.example.rengame21.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

// 1. User Entity
@Entity(
    tableName = "users",
    indices = [Index(value = ["email"], unique = true)]
)
data class User(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val email: String,
    val password: String,
    val role: String // 'admin' atau 'pembeli'
)

// 2. Produk Entity
@Entity(tableName = "produks")
data class Produk(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "nama_produk") val namaProduk: String,
    val deskripsi: String,
    val kategori: String, // 'game' atau 'android'
    @ColumnInfo(name = "harga_sewa") val hargaSewa: Int,
    val stok: Int,
    @ColumnInfo(name = "gambar_uri") val gambarUri: String,
    @ColumnInfo(name = "link_akses") val linkAkses: String
)

// 3. Cart Entity
@Entity(
    tableName = "carts",
    foreignKeys = [
        ForeignKey(
            entity = User::class,
            parentColumns = ["id"],
            childColumns = ["user_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["user_id"])]
)
data class Cart(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "user_id") val userId: Int
)

// 4. CartItem Entity
@Entity(
    tableName = "cart_items",
    foreignKeys = [
        ForeignKey(
            entity = Cart::class,
            parentColumns = ["id"],
            childColumns = ["cart_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Produk::class,
            parentColumns = ["id"],
            childColumns = ["product_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["cart_id"]), Index(value = ["product_id"])]
)
data class CartItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "cart_id") val cartId: Int,
    @ColumnInfo(name = "product_id") val productId: Int,
    val qty: Int
)

// 5. Peminjaman Entity
@Entity(
    tableName = "peminjamans",
    foreignKeys = [
        ForeignKey(
            entity = User::class,
            parentColumns = ["id"],
            childColumns = ["user_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["user_id"])]
)
data class Peminjaman(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "user_id") val userId: Int,
    @ColumnInfo(name = "tanggal_pinjam") val tanggalPinjam: Long,
    @ColumnInfo(name = "tanggal_kembali") val tanggalKembali: Long,
    val status: String // 'Menunggu', 'Disetujui', 'Ditolak', 'Selesai'
)

// 6. DetailPeminjaman Entity
@Entity(
    tableName = "detail_peminjamans",
    foreignKeys = [
        ForeignKey(
            entity = Peminjaman::class,
            parentColumns = ["id"],
            childColumns = ["peminjaman_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Produk::class,
            parentColumns = ["id"],
            childColumns = ["product_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["peminjaman_id"]), Index(value = ["product_id"])]
)
data class DetailPeminjaman(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "peminjaman_id") val peminjamanId: Int,
    @ColumnInfo(name = "product_id") val productId: Int,
    @ColumnInfo(name = "harga_sewa") val hargaSewa: Long,
    val qty: Int
)

// Relational structures for mapping queries
data class CartItemWithProduct(
    val id: Int,
    val cartId: Int,
    val productId: Int,
    val qty: Int,
    val namaProduk: String,
    val kategori: String,
    val hargaSewa: Int,
    val stok: Int,
    val gambarUri: String,
    val linkAkses: String
)

data class DetailWithProduct(
    val id: Int,
    val peminjamanId: Int,
    val productId: Int,
    val hargaSewa: Long,
    val qty: Int,
    val namaProduk: String,
    val kategori: String,
    val gambarUri: String,
    val linkAkses: String
)

data class PeminjamanWithDetails(
    val peminjaman: Peminjaman,
    val userName: String,
    val userEmail: String,
    val details: List<DetailWithProduct>
)
