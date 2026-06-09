package com.example.rengame21

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.work.*
import com.example.rengame21.data.*
import com.example.rengame21.ui.screen.AdminDashboardScreen
import com.example.rengame21.ui.screen.LoginScreen
import com.example.rengame21.ui.screen.RegisterScreen
import com.example.rengame21.ui.screen.PembeliDashboardScreen
import com.example.rengame21.ui.theme.RenGame21Theme
import com.example.rengame21.ui.viewmodel.AdminViewModel
import com.example.rengame21.ui.viewmodel.AuthViewModel
import com.example.rengame21.ui.viewmodel.PembeliViewModel
import com.example.rengame21.ui.viewmodel.ViewModelFactory
import com.example.rengame21.worker.AutoExpiredWorker
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // 1. Initialize DB and Repositories
        val db = AppDatabase.getDatabase(applicationContext, lifecycleScope)
        val sessionManager = SessionManager(applicationContext)
        val userRepository = UserRepository(db.userDao(), sessionManager)
        val produkRepository = ProdukRepository(db, db.produkDao())
        val cartRepository = CartRepository(db, db.cartDao(), db.produkDao())
        val peminjamanRepository = PeminjamanRepository(
            db,
            db.peminjamanDao(),
            db.cartDao(),
            db.produkDao(),
            db.userDao()
        )
        val factory = ViewModelFactory(userRepository, produkRepository, cartRepository, peminjamanRepository)

        // 2. Schedule WorkManager (Auto-Expired Handler)
        val workManager = WorkManager.getInstance(applicationContext)
        
        // Periodic check (runs every 15 minutes in the background)
        val periodicWorkRequest = PeriodicWorkRequestBuilder<AutoExpiredWorker>(15, TimeUnit.MINUTES).build()
        workManager.enqueueUniquePeriodicWork(
            "AutoExpiredWork",
            ExistingPeriodicWorkPolicy.KEEP,
            periodicWorkRequest
        )
        
        // Immediate check (runs once when the app is opened)
        val oneTimeWorkRequest = OneTimeWorkRequestBuilder<AutoExpiredWorker>().build()
        workManager.enqueue(oneTimeWorkRequest)

        setContent {
            RenGame21Theme {
                val navController = rememberNavController()
                val authViewModel: AuthViewModel = viewModel(factory = factory)
                val currentUser by authViewModel.currentUser.collectAsState()

                // Middleware Router: automatically react when user logs in or out
                LaunchedEffect(currentUser) {
                    val user = currentUser
                    if (user == null) {
                        navController.navigate("login") {
                            popUpTo(0)
                        }
                    } else {
                        if (user.role == "admin") {
                            navController.navigate("admin_dashboard") {
                                popUpTo(0)
                            }
                        } else {
                            navController.navigate("pembeli_dashboard") {
                                popUpTo(0)
                            }
                        }
                    }
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize()
                ) { innerPadding ->
                    val startDest = if (sessionManager.isLoggedIn()) {
                        if (sessionManager.getUserRole() == "admin") "admin_dashboard" else "pembeli_dashboard"
                    } else {
                        "login"
                    }

                    NavHost(
                        navController = navController,
                        startDestination = startDest,
                        modifier = Modifier.padding(innerPadding)
                    ) {
                        composable("login") {
                            LoginScreen(
                                viewModel = authViewModel,
                                onLoginSuccess = {
                                    // Handled by LaunchedEffect(currentUser)
                                },
                                onNavigateToRegister = {
                                    navController.navigate("register")
                                }
                            )
                        }

                        composable("register") {
                            RegisterScreen(
                                viewModel = authViewModel,
                                onRegisterSuccess = {
                                    Toast.makeText(
                                        applicationContext,
                                        "Registrasi sukses! Silakan login.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    navController.navigate("login") {
                                        popUpTo("login") { inclusive = true }
                                    }
                                },
                                onNavigateToLogin = {
                                    navController.navigate("login") {
                                        popUpTo("login") { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable("admin_dashboard") {
                            // Privilege Protection Router Middleware
                            if (!sessionManager.isLoggedIn() || sessionManager.getUserRole() != "admin") {
                                LaunchedEffect(Unit) {
                                    Toast.makeText(
                                        applicationContext,
                                        "Akses ditolak! Halaman khusus Admin.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    navController.navigate("login") {
                                        popUpTo(0)
                                    }
                                }
                            } else {
                                val adminViewModel: AdminViewModel = viewModel(factory = factory)
                                AdminDashboardScreen(
                                    viewModel = adminViewModel,
                                    onLogout = {
                                        authViewModel.logout()
                                    }
                                )
                            }
                        }

                        composable("pembeli_dashboard") {
                            // Privilege Protection Router Middleware
                            if (!sessionManager.isLoggedIn() || sessionManager.getUserRole() != "pembeli") {
                                LaunchedEffect(Unit) {
                                    Toast.makeText(
                                        applicationContext,
                                        "Akses ditolak!",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    navController.navigate("login") {
                                        popUpTo(0)
                                    }
                                }
                            } else {
                                val pembeliViewModel: PembeliViewModel = viewModel(factory = factory)
                                PembeliDashboardScreen(
                                    viewModel = pembeliViewModel,
                                    userName = sessionManager.getUserName(),
                                    userId = sessionManager.getUserId(),
                                    onLogout = {
                                        authViewModel.logout()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}