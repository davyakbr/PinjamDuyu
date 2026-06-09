package com.example.rengame21.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.util.concurrent.TimeUnit

// 1. User Repository
class UserRepository(
    private val userDao: UserDao,
    private val sessionManager: SessionManager
) {
    suspend fun register(user: User): Result<Long> {
        val existing = userDao.getUserByEmail(user.email)
        if (existing != null) {
            return Result.failure(Exception("Email sudah terdaftar"))
        }
        val id = userDao.insertUser(user)
        return Result.success(id)
    }

    suspend fun login(email: String, password: String): Result<User> {
        val user = userDao.getUserByEmail(email)
            ?: return Result.failure(Exception("Email tidak ditemukan"))
        if (user.password != password) {
            return Result.failure(Exception("Password salah"))
        }
        // Save session
        sessionManager.saveSession(user.id, user.name, user.email, user.role)
        return Result.success(user)
    }

    fun logout() {
        sessionManager.clearSession()
    }

    fun getSessionUser(): SessionUser? {
        if (!sessionManager.isLoggedIn()) return null
        return SessionUser(
            id = sessionManager.getUserId(),
            name = sessionManager.getUserName(),
            email = sessionManager.getUserEmail(),
            role = sessionManager.getUserRole()
        )
    }
}

data class SessionUser(
    val id: Int,
    val name: String,
    val email: String,
    val role: String
)

// 2. Produk Repository
class ProdukRepository(
    private val db: AppDatabase,
    private val produkDao: ProdukDao
) {
    fun getAllProduksFlow(): Flow<List<Produk>> = produkDao.getAllProduksFlow()

    fun searchProduksFlow(query: String): Flow<List<Produk>> {
        return produkDao.searchProduksFlow("%$query%")
    }

    suspend fun insertProduk(produk: Produk): Long = produkDao.insertProduk(produk)

    suspend fun updateProduk(produk: Produk) = produkDao.updateProduk(produk)

    suspend fun deleteProduk(produk: Produk): Result<Unit> {
        // Deletion Protection: Check if product is in an active loan status ('Disetujui')
        val activeLoans = produkDao.getActiveLoansCountForProduct(produk.id)
        if (activeLoans > 0) {
            return Result.failure(Exception("Gagal menghapus! Produk sedang disewa aktif oleh pelanggan."))
        }
        produkDao.deleteProduk(produk)
        return Result.success(Unit)
    }

    suspend fun getProdukById(id: Int): Produk? = produkDao.getProdukById(id)
}

// 3. Cart Repository
class CartRepository(
    private val db: AppDatabase,
    private val cartDao: CartDao,
    private val produkDao: ProdukDao
) {
    suspend fun getCartItemsWithProductFlow(userId: Int): Flow<List<CartItemWithProduct>> {
        val cart = cartDao.getCartForUser(userId) ?: return flow { emit(emptyList()) }
        return cartDao.getCartItemsWithProductFlow(cart.id)
    }

    suspend fun getCartItemsWithProduct(userId: Int): List<CartItemWithProduct> {
        val cart = cartDao.getCartForUser(userId) ?: return emptyList()
        return cartDao.getCartItemsWithProduct(cart.id)
    }

    suspend fun addToCart(userId: Int, productId: Int, qtyToAdd: Int): Result<Unit> {
        return db.withTransaction {
            // Find or create cart
            var cart = cartDao.getCartForUser(userId)
            if (cart == null) {
                val cartId = cartDao.insertCart(Cart(userId = userId))
                cart = Cart(id = cartId.toInt(), userId = userId)
            }

            // Get product to check stock
            val product = produkDao.getProdukById(productId)
                ?: return@withTransaction Result.failure(Exception("Produk tidak ditemukan"))

            val existingItem = cartDao.getCartItem(cart.id, productId)
            val currentQty = existingItem?.qty ?: 0
            val targetQty = currentQty + qtyToAdd

            if (targetQty > product.stok) {
                return@withTransaction Result.failure(Exception("Stok tidak mencukupi"))
            }

            if (existingItem != null) {
                cartDao.updateCartItem(existingItem.copy(qty = targetQty))
            } else {
                cartDao.insertCartItem(CartItem(cartId = cart.id, productId = productId, qty = qtyToAdd))
            }

            Result.success(Unit)
        }
    }

    suspend fun updateCartItemQty(userId: Int, productId: Int, isIncrement: Boolean): Result<Unit> {
        return db.withTransaction {
            val cart = cartDao.getCartForUser(userId)
                ?: return@withTransaction Result.failure(Exception("Keranjang tidak ditemukan"))

            val product = produkDao.getProdukById(productId)
                ?: return@withTransaction Result.failure(Exception("Produk tidak ditemukan"))

            val item = cartDao.getCartItem(cart.id, productId)
                ?: return@withTransaction Result.failure(Exception("Item tidak ditemukan di keranjang"))

            val newQty = if (isIncrement) item.qty + 1 else item.qty - 1

            if (newQty <= 0) {
                cartDao.deleteCartItem(item)
                return@withTransaction Result.success(Unit)
            }

            if (newQty > product.stok) {
                return@withTransaction Result.failure(Exception("Stok tidak mencukupi"))
            }

            cartDao.updateCartItem(item.copy(qty = newQty))
            Result.success(Unit)
        }
    }

    suspend fun deleteCartItem(userId: Int, productId: Int): Result<Unit> {
        val cart = cartDao.getCartForUser(userId)
            ?: return Result.failure(Exception("Keranjang tidak ditemukan"))
        val item = cartDao.getCartItem(cart.id, productId)
            ?: return Result.failure(Exception("Item tidak ditemukan di keranjang"))
        cartDao.deleteCartItem(item)
        return Result.success(Unit)
    }
}

// 4. Peminjaman Repository
class PeminjamanRepository(
    private val db: AppDatabase,
    private val peminjamanDao: PeminjamanDao,
    private val cartDao: CartDao,
    private val produkDao: ProdukDao,
    private val userDao: UserDao
) {
    suspend fun checkout(userId: Int): Result<Unit> {
        return db.withTransaction {
            val cart = cartDao.getCartForUser(userId)
                ?: return@withTransaction Result.failure(Exception("Keranjang belanja kosong"))

            val items = cartDao.getCartItemsWithProduct(cart.id)
            if (items.isEmpty()) {
                return@withTransaction Result.failure(Exception("Keranjang belanja kosong"))
            }

            // Check if any product has insufficient stock before checking out
            for (item in items) {
                val product = produkDao.getProdukById(item.productId)
                    ?: return@withTransaction Result.failure(Exception("Produk ${item.namaProduk} tidak ditemukan"))
                if (item.qty > product.stok) {
                    return@withTransaction Result.failure(Exception("Stok produk ${item.namaProduk} tidak mencukupi untuk checkout"))
                }
            }

            // Create Peminjaman
            val peminjaman = Peminjaman(
                userId = userId,
                tanggalPinjam = 0L,  // 0 until approved
                tanggalKembali = 0L, // 0 until approved
                status = "Menunggu"
            )
            val peminjamanId = peminjamanDao.insertPeminjaman(peminjaman).toInt()

            // Create details
            for (item in items) {
                val detail = DetailPeminjaman(
                    peminjamanId = peminjamanId,
                    productId = item.productId,
                    hargaSewa = item.hargaSewa.toLong(),
                    qty = item.qty
                )
                peminjamanDao.insertDetailPeminjaman(detail)
            }

            // Clear Cart items
            cartDao.deleteCartItemsForCart(cart.id)

            Result.success(Unit)
        }
    }

    suspend fun getPeminjamansWithDetailsForUser(userId: Int): List<PeminjamanWithDetails> {
        val peminjamans = peminjamanDao.getPeminjamansForUser(userId)
        return fetchDetailsForPeminjamans(peminjamans)
    }

    fun getPeminjamansWithDetailsForUserFlow(userId: Int): Flow<List<PeminjamanWithDetails>> {
        return flow {
            peminjamanDao.getPeminjamansForUserFlow(userId).collect { list ->
                emit(fetchDetailsForPeminjamans(list))
            }
        }
    }

    suspend fun getPeminjamansWithDetailsAdmin(): List<PeminjamanWithDetails> {
        val peminjamans = peminjamanDao.getAllPeminjamans()
        return fetchDetailsForPeminjamans(peminjamans)
    }

    fun getPeminjamansWithDetailsAdminFlow(): Flow<List<PeminjamanWithDetails>> {
        return flow {
            peminjamanDao.getAllPeminjamansFlow().collect { list ->
                emit(fetchDetailsForPeminjamans(list))
            }
        }
    }

    private suspend fun fetchDetailsForPeminjamans(list: List<Peminjaman>): List<PeminjamanWithDetails> {
        return list.map { peminjaman ->
            val user = userDao.getUserById(peminjaman.userId)
            val name = user?.name ?: "Unknown"
            val email = user?.email ?: "Unknown"
            val details = peminjamanDao.getDetailsWithProductForPeminjaman(peminjaman.id)
            PeminjamanWithDetails(peminjaman, name, email, details)
        }
    }

    suspend fun approvePeminjaman(peminjamanId: Int): Result<Unit> {
        return db.withTransaction {
            val loan = peminjamanDao.getPeminjamanById(peminjamanId)
                ?: return@withTransaction Result.failure(Exception("Transaksi tidak ditemukan"))

            if (loan.status != "Menunggu") {
                return@withTransaction Result.failure(Exception("Transaksi sudah diproses"))
            }

            val details = peminjamanDao.getDetailsForPeminjaman(peminjamanId)
            
            // Check stock of all products first
            for (detail in details) {
                val product = produkDao.getProdukById(detail.productId)
                    ?: return@withTransaction Result.failure(Exception("Produk ID ${detail.productId} tidak ditemukan"))
                if (product.stok < detail.qty) {
                    return@withTransaction Result.failure(Exception("Stok produk ${product.namaProduk} tidak mencukupi untuk peminjaman ini."))
                }
            }

            // Deduct stocks and update status
            for (detail in details) {
                val product = produkDao.getProdukById(detail.productId)!!
                produkDao.updateProduk(product.copy(stok = product.stok - detail.qty))
            }

            val curTime = System.currentTimeMillis()
            val returnTime = curTime + TimeUnit.DAYS.toMillis(7) // 7 days in milliseconds
            peminjamanDao.approvePeminjaman(peminjamanId, "Disetujui", curTime, returnTime)

            Result.success(Unit)
        }
    }

    suspend fun rejectPeminjaman(peminjamanId: Int): Result<Unit> {
        val loan = peminjamanDao.getPeminjamanById(peminjamanId)
            ?: return Result.failure(Exception("Transaksi tidak ditemukan"))
        if (loan.status != "Menunggu") {
            return Result.failure(Exception("Transaksi sudah diproses"))
        }
        peminjamanDao.updatePeminjamanStatus(peminjamanId, "Ditolak")
        return Result.success(Unit)
    }
}
