package com.lizongying.mytv

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class UpdateCheckWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        SourceCatalog.refresh(applicationContext)
        val manifest = UpdateManager.fetchManifest(applicationContext) ?: return Result.retry()
        UpdateManager.notifyAvailable(applicationContext, manifest)
        return Result.success()
    }
}
