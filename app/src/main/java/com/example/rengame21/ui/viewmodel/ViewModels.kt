package com.example.rengame21.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.rengame21.data.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    object Idle : UiState<Nothing>
    object Loading : UiState<Nothing>
    data class Success<out T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

// 1. Auth ViewModel
class AuthViewModel(
    private val userRepository: UserRepository
) : ViewModel() {
    private val _loginState = MutableStateFlow<UiState<User>>(UiState.Idle)
    val loginState: StateFlow<UiState<User>> = _loginState.asStateFlow()

    private val _registerState = MutableStateFlow<UiState<Long>>(UiState.Idle)
    val registerState: StateFlow<UiState<Long>> = _registerState.asStateFlow()

    private val _currentUser = MutableStateFlow<SessionUser?>(userRepository.getSessionUser())
    val currentUser: StateFlow<SessionUser?> = _currentUser.asStateFlow()

    fun login(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _loginState.value = UiState.Error("Email dan password tidak boleh kosong")
            return
        }
        viewModelScope.launch {
            _loginState.value = UiState.Loading
            userRepository.login(email, password)
                .onSuccess { user ->
                    _currentUser.value = userRepository.getSessionUser()
                    _loginState.value = UiState.Success(user)
                }
                .onFailure { exception ->
                    _loginState.value = UiState.Error(exception.message ?: "Login gagal")
                }
        }
    }

    fun register(name: String, email: String, password: String) {
        if (name.isBlank() || email.isBlank() || password.isBlank()) {
            _registerState.value = UiState.Error("Semua form wajib diisi")
            return
        }
        viewModelScope.launch {
            _registerState.value = UiState.Loading
            val newUser = User(name = name, email = email, password = password, role = "pembeli")
            userRepository.register(newUser)
                .onSuccess { id ->
                    _registerState.value = UiState.Success(id)
                }
                .onFailure { exception ->
                    _registerState.value = UiState.Error(exception.message ?: "Registrasi gagal")
                }
        }
    }

    fun logout() {
        userRepository.logout()
        _currentUser.value = null
        _loginState.value = UiState.Idle
        _registerState.value = UiState.Idle
    }

    fun resetStates() {
        _loginState.value = UiState.Idle
        _registerState.value = UiState.Idle
    }
}

// 2. Admin ViewModel
class AdminViewModel(
    private val produkRepository: ProdukRepository,
    private val peminjamanRepository: PeminjamanRepository
) : ViewModel() {
    
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val products: StateFlow<List<Produk>> = _searchQuery
        .flatMapLatest { query ->
            if (query.isBlank()) {
                produkRepository.getAllProduksFlow()
            } else {
                produkRepository.searchProduksFlow(query)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingLoans: StateFlow<List<PeminjamanWithDetails>> = peminjamanRepository.getPeminjamansWithDetailsAdminFlow()
        .map { list -> list.filter { it.peminjaman.status == "Menunggu" } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allLoans: StateFlow<List<PeminjamanWithDetails>> = peminjamanRepository.getPeminjamansWithDetailsAdminFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _actionState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val actionState: StateFlow<UiState<String>> = _actionState.asStateFlow()

    fun searchProducts(query: String) {
        _searchQuery.value = query
    }

    fun saveProduct(
        id: Int,
        nama: String,
        deskripsi: String,
        kategori: String,
        harga: Int,
        stok: Int,
        gambarUri: String,
        linkAkses: String
    ) {
        if (nama.isBlank()) {
            _actionState.value = UiState.Error("Nama produk wajib diisi")
            return
        }
        if (harga <= 0) {
            _actionState.value = UiState.Error("Harga sewa harus angka positif")
            return
        }
        if (stok < 0) {
            _actionState.value = UiState.Error("Stok tidak boleh negatif")
            return
        }
        if (linkAkses.isBlank() || (!linkAkses.startsWith("http://") && !linkAkses.startsWith("https://"))) {
            _actionState.value = UiState.Error("Link akses wajib diisi dengan format URL valid")
            return
        }

        viewModelScope.launch {
            _actionState.value = UiState.Loading
            try {
                val produk = Produk(
                    id = id,
                    namaProduk = nama,
                    deskripsi = deskripsi,
                    kategori = kategori,
                    hargaSewa = harga,
                    stok = stok,
                    gambarUri = gambarUri,
                    linkAkses = linkAkses
                )
                if (id == 0) {
                    produkRepository.insertProduk(produk)
                    _actionState.value = UiState.Success("Produk berhasil ditambahkan")
                } else {
                    produkRepository.updateProduk(produk)
                    _actionState.value = UiState.Success("Produk berhasil diperbarui")
                }
            } catch (e: Exception) {
                _actionState.value = UiState.Error(e.message ?: "Gagal menyimpan produk")
            }
        }
    }

    fun deleteProduct(produk: Produk) {
        viewModelScope.launch {
            _actionState.value = UiState.Loading
            produkRepository.deleteProduk(produk)
                .onSuccess {
                    _actionState.value = UiState.Success("Produk berhasil dihapus")
                }
                .onFailure { exception ->
                    _actionState.value = UiState.Error(exception.message ?: "Gagal menghapus produk")
                }
        }
    }

    fun approveLoan(loanId: Int) {
        viewModelScope.launch {
            _actionState.value = UiState.Loading
            peminjamanRepository.approvePeminjaman(loanId)
                .onSuccess {
                    _actionState.value = UiState.Success("Peminjaman disetujui")
                }
                .onFailure { exception ->
                    _actionState.value = UiState.Error(exception.message ?: "Gagal menyetujui peminjaman")
                }
        }
    }

    fun rejectLoan(loanId: Int) {
        viewModelScope.launch {
            _actionState.value = UiState.Loading
            peminjamanRepository.rejectPeminjaman(loanId)
                .onSuccess {
                    _actionState.value = UiState.Success("Peminjaman ditolak")
                }
                .onFailure { exception ->
                    _actionState.value = UiState.Error(exception.message ?: "Gagal menolak peminjaman")
                }
        }
    }

    fun resetActionState() {
        _actionState.value = UiState.Idle
    }
}

// 3. Pembeli ViewModel
class PembeliViewModel(
    private val produkRepository: ProdukRepository,
    private val cartRepository: CartRepository,
    private val peminjamanRepository: PeminjamanRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<String?>(null) // null means all
    val selectedCategory: StateFlow<String?> = _selectedCategory.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val catalogProducts: StateFlow<List<Produk>> = combine(_searchQuery, _selectedCategory) { query, cat ->
        Pair(query, cat)
    }.flatMapLatest { (query, cat) ->
        val baseFlow = if (query.isBlank()) {
            produkRepository.getAllProduksFlow()
        } else {
            produkRepository.searchProduksFlow(query)
        }
        if (cat == null) {
            baseFlow
        } else {
            baseFlow.map { list -> list.filter { it.kategori.equals(cat, ignoreCase = true) } }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _userId = MutableStateFlow(-1)

    @OptIn(ExperimentalCoroutinesApi::class)
    val cartItems: StateFlow<List<CartItemWithProduct>> = _userId
        .flatMapLatest { uid ->
            if (uid == -1) flowOf(emptyList()) else cartRepository.getCartItemsWithProductFlow(uid)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val myLoans: StateFlow<List<PeminjamanWithDetails>> = _userId
        .flatMapLatest { uid ->
            if (uid == -1) flowOf(emptyList()) else peminjamanRepository.getPeminjamansWithDetailsForUserFlow(uid)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _cartState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val cartState: StateFlow<UiState<String>> = _cartState.asStateFlow()

    fun setUserId(id: Int) {
        _userId.value = id
    }

    fun searchCatalog(query: String) {
        _searchQuery.value = query
    }

    fun setCategory(category: String?) {
        _selectedCategory.value = category
    }

    fun addToCart(productId: Int, qty: Int) {
        val uid = _userId.value
        if (uid == -1) return
        viewModelScope.launch {
            _cartState.value = UiState.Loading
            cartRepository.addToCart(uid, productId, qty)
                .onSuccess {
                    _cartState.value = UiState.Success("Produk ditambahkan ke keranjang")
                }
                .onFailure { exception ->
                    _cartState.value = UiState.Error(exception.message ?: "Gagal menambah ke keranjang")
                }
        }
    }

    fun updateCartQty(productId: Int, isIncrement: Boolean) {
        val uid = _userId.value
        if (uid == -1) return
        viewModelScope.launch {
            cartRepository.updateCartItemQty(uid, productId, isIncrement)
                .onFailure { exception ->
                    _cartState.value = UiState.Error(exception.message ?: "Gagal memperbarui jumlah")
                }
        }
    }

    fun deleteCartItem(productId: Int) {
        val uid = _userId.value
        if (uid == -1) return
        viewModelScope.launch {
            cartRepository.deleteCartItem(uid, productId)
                .onSuccess {
                    _cartState.value = UiState.Success("Item dihapus dari keranjang")
                }
                .onFailure { exception ->
                    _cartState.value = UiState.Error(exception.message ?: "Gagal menghapus item")
                }
        }
    }

    fun checkout() {
        val uid = _userId.value
        if (uid == -1) return
        viewModelScope.launch {
            _cartState.value = UiState.Loading
            peminjamanRepository.checkout(uid)
                .onSuccess {
                    _cartState.value = UiState.Success("Pengajuan peminjaman berhasil dibuat!")
                }
                .onFailure { exception ->
                    _cartState.value = UiState.Error(exception.message ?: "Gagal melakukan checkout")
                }
        }
    }

    fun resetCartState() {
        _cartState.value = UiState.Idle
    }
}

// 4. Unified Factory
class ViewModelFactory(
    private val userRepository: UserRepository,
    private val produkRepository: ProdukRepository,
    private val cartRepository: CartRepository,
    private val peminjamanRepository: PeminjamanRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(AuthViewModel::class.java) -> {
                AuthViewModel(userRepository) as T
            }
            modelClass.isAssignableFrom(AdminViewModel::class.java) -> {
                AdminViewModel(produkRepository, peminjamanRepository) as T
            }
            modelClass.isAssignableFrom(PembeliViewModel::class.java) -> {
                PembeliViewModel(produkRepository, cartRepository, peminjamanRepository) as T
            }
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
