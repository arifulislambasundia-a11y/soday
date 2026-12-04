package com.example.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.SodoyDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.utils.FormatUtils
import com.example.utils.NotificationHelper
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class SodoyReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = UserPreferencesRepository(applicationContext)
        if (!prefs.notificationsEnabled.first()) return Result.success()

        val db = SodoyDatabase.getInstance(applicationContext)
        val products = db.productDao().getAllProductsSync()
        val orders = db.orderDao().getAllOrdersSync()
        val shops = db.shopDao().getAllShopsSync()

        if (prefs.lowStockAlertEnabled.first()) {
            val lowStockCount = products.count { it.isActive && it.stock <= it.minStock }
            if (lowStockCount > 0) {
                NotificationHelper.showLocalNotification(
                    applicationContext,
                    1001,
                    NotificationHelper.CHANNEL_ALERTS,
                    "স্টক সতর্কতা — সদয়",
                    "$lowStockCount টি পণ্যের স্টক কম রয়েছে। অনুগ্রহ করে স্টক আপডেট করুন।"
                )
            }
        }

        if (prefs.dueReminderEnabled.first()) {
            val totalDue = shops.sumOf { it.openingDue } + orders.sumOf { it.dueAmount }
            if (totalDue > 0) {
                NotificationHelper.showLocalNotification(
                    applicationContext,
                    1002,
                    NotificationHelper.CHANNEL_ALERTS,
                    "বাকি আদায় রিমাইন্ডার",
                    "বর্তমানে দোকানগুলোতে মোট ${FormatUtils.formatMoney(totalDue)} বাকি রয়েছে।"
                )
            }
        }

        val today = FormatUtils.todayEpochDay()
        val todayOrders = orders.filter { it.orderDateEpochDay == today }
        if (todayOrders.isNotEmpty()) {
            val todayTotal = todayOrders.sumOf { it.netTotal }
            NotificationHelper.showLocalNotification(
                applicationContext,
                1003,
                NotificationHelper.CHANNEL_SUMMARY,
                "আজকের বিক্রয় সারসংক্ষেপ",
                "আজ ${todayOrders.size} টি অর্ডারে মোট বিক্রি ${FormatUtils.formatMoney(todayTotal)}।"
            )
        }

        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "sodoy_offline_daily_reminder"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<SodoyReminderWorker>(12, TimeUnit.HOURS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
