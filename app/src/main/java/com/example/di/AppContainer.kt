package com.example.di

import android.content.Context
import com.example.data.local.SodoyDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.data.repository.SodoyRepository
import com.example.utils.AdminSecurityManager
import com.example.utils.BackupManager
import com.example.utils.ImageStorageManager
import com.example.utils.PdfGenerator

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: SodoyDatabase by lazy { SodoyDatabase.getInstance(appContext) }
    val imageStorageManager: ImageStorageManager by lazy { ImageStorageManager(appContext) }
    val userPreferences: UserPreferencesRepository by lazy { UserPreferencesRepository(appContext) }
    val repository: SodoyRepository by lazy { SodoyRepository(database, imageStorageManager) }
    val pdfGenerator: PdfGenerator by lazy { PdfGenerator(appContext) }
    val backupManager: BackupManager by lazy { BackupManager(appContext, database, imageStorageManager) }
    val adminSecurityManager: AdminSecurityManager by lazy {
        AdminSecurityManager(
            sessionPrefs = appContext.getSharedPreferences("sodoy_admin_session", Context.MODE_PRIVATE)
        )
    }
}
