package com.example.rengame21.worker

import android.content.Context
import androidx.room.withTransaction
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.rengame21.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class AutoExpiredWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val database = AppDatabase.getDatabase(
            applicationContext,
            CoroutineScope(SupervisorJob() + Dispatchers.IO)
        )
        val peminjamanDao = database.peminjamanDao()
        val produkDao = database.produkDao()

        try {
            database.withTransaction {
                val activeLoans = peminjamanDao.getPeminjamansByStatus("Disetujui")
                val currentTime = System.currentTimeMillis()

                for (loan in activeLoans) {
                    if (currentTime > loan.tanggalKembali) {
                        // 1. Update status to Selesai
                        peminjamanDao.updatePeminjamanStatus(loan.id, "Selesai")

                        // 2. Restore stock of products in detail
                        val details = peminjamanDao.getDetailsForPeminjaman(loan.id)
                        for (detail in details) {
                            val product = produkDao.getProdukById(detail.productId)
                            if (product != null) {
                                produkDao.updateProduk(
                                    product.copy(stok = product.stok + detail.qty)
                                )
                            }
                        }
                    }
                }
            }
            return Result.success()
        } catch (e: Exception) {
            e.printStackTrace()
            return Result.retry()
        }
    }
}
