package com.example.utils

import android.content.Context
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.google.firebase.functions.FirebaseFunctionsException
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

/**
 * Reliable one-off WorkManager task that settles an active voice consultation
 * and marks `active_calls/{sessionId}` as ENDED if the app process or task is removed.
 */
class SessionEndWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val sessionId = inputData.getString(KEY_SESSION_ID)?.trim().orEmpty()
        if (sessionId.isBlank()) {
            return Result.failure()
        }

        val endResult = SessionBilling.endSession(sessionId)
        try {
            FirestoreProvider.get(applicationContext)
                .collection("active_calls")
                .document(sessionId)
                .update("status", "ENDED")
                .await()
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (err: Exception) {
            Log.w(TAG, "Best-effort active_calls ENDED update failed for $sessionId: ${err.message}")
        }

        if (endResult.isSuccess) {
            return Result.success()
        }

        val err = endResult.exceptionOrNull()
        val code = (err as? SessionBillingException)?.code
            ?: (err as? FirebaseFunctionsException)?.code
        return when (code) {
            FirebaseFunctionsException.Code.NOT_FOUND,
            FirebaseFunctionsException.Code.FAILED_PRECONDITION -> {
                // Already settled or no longer active on the server.
                Result.success()
            }
            FirebaseFunctionsException.Code.PERMISSION_DENIED,
            FirebaseFunctionsException.Code.UNAUTHENTICATED -> {
                if (err != null) CrashlyticsUtils.logNonFatal(err)
                Result.failure()
            }
            else -> {
                if (runAttemptCount < MAX_RETRIES) {
                    Result.retry()
                } else {
                    if (err != null) CrashlyticsUtils.logNonFatal(err)
                    Result.failure()
                }
            }
        }
    }

    companion object {
        private const val TAG = "SessionEndWorker"
        private const val KEY_SESSION_ID = "session_id"
        private const val MAX_RETRIES = 3

        fun enqueue(context: Context, sessionId: String) {
            val cleanId = sessionId.trim()
            if (cleanId.isBlank()) return
            try {
                val request = OneTimeWorkRequestBuilder<SessionEndWorker>()
                    .setInputData(workDataOf(KEY_SESSION_ID to cleanId))
                    .setConstraints(
                        Constraints.Builder()
                            .setRequiredNetworkType(NetworkType.CONNECTED)
                            .build()
                    )
                    .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
                    .build()

                WorkManager.getInstance(context.applicationContext)
                    .enqueueUniqueWork(
                        "end_session_$cleanId",
                        ExistingWorkPolicy.REPLACE,
                        request
                    )
            } catch (e: Exception) {
                Log.e(TAG, "Failed to enqueue SessionEndWorker for $cleanId: ${e.message}", e)
                CrashlyticsUtils.logNonFatal(e)
            }
        }
    }
}
