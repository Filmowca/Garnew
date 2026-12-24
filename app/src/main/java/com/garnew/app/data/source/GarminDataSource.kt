package com.garnew.app.data.source

import com.garnew.app.domain.model.ConnectionTestResult
import com.garnew.app.domain.model.SyncResult

interface GarminDataSource {
    suspend fun syncDays(days: Int = 45): SyncResult
    suspend fun testConnection(): ConnectionTestResult
}
