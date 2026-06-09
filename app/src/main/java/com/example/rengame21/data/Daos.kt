package com.example.rengame21.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: User): Long

    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun getUserByEmail(email: String): User?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: Int): User?
}

@Dao
interface ProdukDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduk(produk: Produk): Long

    @Update
    suspend fun updateProduk(produk: Produk)

    @Delete
    suspend fun deleteProduk(produk: Produk)

    @Query("SELECT * FROM produks WHERE id = :id LIMIT 1")
    suspend fun getProdukById(id: Int): Produk?

    @Query("SELECT * FROM produks ORDER BY id DESC")
    suspend fun getAllProduks(): List<Produk>

    @Query("SELECT * FROM produks ORDER BY id DESC")
    fun getAllProduksFlow(): Flow<List<Produk>>

    @Query("SELECT * FROM produks WHERE nama_produk LIKE :query OR kategori LIKE :query ORDER BY id DESC")
    suspend fun searchProduks(query: String): List<Produk>

    @Query("SELECT * FROM produks WHERE nama_produk LIKE :query OR kategori LIKE :query ORDER BY id DESC")
    fun searchProduksFlow(query: String): Flow<List<Produk>>

    @Query("""
        SELECT COUNT(*) FROM detail_peminjamans dp 
        JOIN peminjamans p ON dp.peminjaman_id = p.id 
        WHERE dp.product_id = :productId AND p.status = 'Disetujui'
    """)
    suspend fun getActiveLoansCountForProduct(productId: Int): Int
}

@Dao
interface CartDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCart(cart: Cart): Long

    @Query("SELECT * FROM carts WHERE user_id = :userId LIMIT 1")
    suspend fun getCartForUser(userId: Int): Cart?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCartItem(cartItem: CartItem): Long

    @Update
    suspend fun updateCartItem(cartItem: CartItem)

    @Delete
    suspend fun deleteCartItem(cartItem: CartItem)

    @Query("SELECT * FROM cart_items WHERE cart_id = :cartId AND product_id = :productId LIMIT 1")
    suspend fun getCartItem(cartId: Int, productId: Int): CartItem?

    @Query("""
        SELECT ci.id, ci.cart_id AS cartId, ci.product_id AS productId, ci.qty, 
               p.nama_produk AS namaProduk, p.kategori, p.harga_sewa AS hargaSewa, 
               p.stok, p.gambar_uri AS gambarUri, p.link_akses AS linkAkses 
        FROM cart_items ci 
        JOIN produks p ON ci.product_id = p.id 
        WHERE ci.cart_id = :cartId
    """)
    suspend fun getCartItemsWithProduct(cartId: Int): List<CartItemWithProduct>

    @Query("""
        SELECT ci.id, ci.cart_id AS cartId, ci.product_id AS productId, ci.qty, 
               p.nama_produk AS namaProduk, p.kategori, p.harga_sewa AS hargaSewa, 
               p.stok, p.gambar_uri AS gambarUri, p.link_akses AS linkAkses 
        FROM cart_items ci 
        JOIN produks p ON ci.product_id = p.id 
        WHERE ci.cart_id = :cartId
    """)
    fun getCartItemsWithProductFlow(cartId: Int): Flow<List<CartItemWithProduct>>

    @Query("DELETE FROM cart_items WHERE cart_id = :cartId")
    suspend fun deleteCartItemsForCart(cartId: Int)
}

@Dao
interface PeminjamanDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPeminjaman(peminjaman: Peminjaman): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDetailPeminjaman(detail: DetailPeminjaman): Long

    @Query("SELECT * FROM peminjamans ORDER BY id DESC")
    suspend fun getAllPeminjamans(): List<Peminjaman>

    @Query("SELECT * FROM peminjamans ORDER BY id DESC")
    fun getAllPeminjamansFlow(): Flow<List<Peminjaman>>

    @Query("SELECT * FROM peminjamans WHERE user_id = :userId ORDER BY id DESC")
    suspend fun getPeminjamansForUser(userId: Int): List<Peminjaman>

    @Query("SELECT * FROM peminjamans WHERE user_id = :userId ORDER BY id DESC")
    fun getPeminjamansForUserFlow(userId: Int): Flow<List<Peminjaman>>

    @Query("SELECT * FROM peminjamans WHERE status = :status ORDER BY id DESC")
    suspend fun getPeminjamansByStatus(status: String): List<Peminjaman>

    @Query("SELECT * FROM peminjamans WHERE status = :status ORDER BY id DESC")
    fun getPeminjamansByStatusFlow(status: String): Flow<List<Peminjaman>>

    @Query("SELECT * FROM peminjamans WHERE id = :id LIMIT 1")
    suspend fun getPeminjamanById(id: Int): Peminjaman?

    @Query("UPDATE peminjamans SET status = :status WHERE id = :id")
    suspend fun updatePeminjamanStatus(id: Int, status: String)

    @Query("UPDATE peminjamans SET status = :status, tanggal_pinjam = :pinjam, tanggal_kembali = :kembali WHERE id = :id")
    suspend fun approvePeminjaman(id: Int, status: String, pinjam: Long, kembali: Long)

    @Query("""
        SELECT dp.id, dp.peminjaman_id AS peminjamanId, dp.product_id AS productId, dp.harga_sewa AS hargaSewa, dp.qty, 
               p.nama_produk AS namaProduk, p.kategori, p.gambar_uri AS gambarUri, p.link_akses AS linkAkses 
        FROM detail_peminjamans dp 
        JOIN produks p ON dp.product_id = p.id 
        WHERE dp.peminjaman_id = :peminjamanId
    """)
    suspend fun getDetailsWithProductForPeminjaman(peminjamanId: Int): List<DetailWithProduct>

    @Query("SELECT * FROM detail_peminjamans WHERE peminjaman_id = :peminjamanId")
    suspend fun getDetailsForPeminjaman(peminjamanId: Int): List<DetailPeminjaman>
}
