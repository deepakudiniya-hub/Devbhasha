package com.example.utils

import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.Choreographer
import android.view.FrameMetrics
import android.view.Window
import androidx.annotation.Keep
import com.google.firebase.perf.FirebasePerformance
import com.google.firebase.perf.metrics.HttpMetric
import com.google.firebase.perf.metrics.Trace
import java.util.concurrent.ConcurrentHashMap

/**
 * Centralized Firebase Performance Monitoring helper for Devbhasha.
 *
 * Tracks:
 * 1. App Startup Time (`app_startup_trace`: cold start -> Activity first frame -> interactive ready)
 * 2. Screen Rendering & Frame Jitter Metrics (`screen_render_<name>`: first-frame latency, total frames, slow frames >16ms, frozen frames >700ms)
 * 3. Network Request & Backend Callable Latencies (`HttpMetric` for OkHttp/Retrofit + custom traces for Cloud Functions & Firestore)
 */
@Keep
object PerformanceMonitor {
    private const val TAG = "PerformanceMonitor"
    private const val TRACE_APP_STARTUP = "app_startup_trace"

    @Volatile
    private var appStartElapsedRealtimeMs: Long = 0L

    @Volatile
    private var appStartupTrace: Trace? = null

    private val activeTraces = ConcurrentHashMap<String, Trace>()
    private val frameMetricsListeners = ConcurrentHashMap<String, Window.OnFrameMetricsAvailableListener>()
    private val frameHandler by lazy { Handler(Looper.getMainLooper()) }

    fun setPerformanceCollectionEnabled(enabled: Boolean) {
        try {
            FirebasePerformance.getInstance().isPerformanceCollectionEnabled = enabled
        } catch (e: Exception) {
            Log.w(TAG, "Unable to update performance collection state: ${e.message}")
        }
    }

    /**
     * Initializes Firebase Performance Monitoring and starts the cold-start trace in Application.onCreate().
     * Collection stays off until explicitly enabled after user consent.
     */
    fun initAndStartAppStartupTrace() {
        try {
            appStartElapsedRealtimeMs = SystemClock.elapsedRealtime()
            val perf = FirebasePerformance.getInstance()
            if (!perf.isPerformanceCollectionEnabled) return

            val trace = perf.newTrace(TRACE_APP_STARTUP)
            trace.putAttribute("startup_type", "cold_start")
            trace.start()
            appStartupTrace = trace
        } catch (e: Exception) {
            Log.w(TAG, "Unable to start app_startup_trace: ${e.message}")
        }
    }

    /**
     * Records the time-to-initial-display (TTID) when MainActivity renders its first Compose frame.
     */
    fun recordActivityFirstFrame(activityName: String) {
        try {
            Choreographer.getInstance().postFrameCallback {
                val elapsed = if (appStartElapsedRealtimeMs > 0L) {
                    SystemClock.elapsedRealtime() - appStartElapsedRealtimeMs
                } else 0L
                appStartupTrace?.apply {
                    putAttribute("entry_activity", activityName.take(40))
                    if (elapsed > 0L) {
                        putMetric("ttid_ms", elapsed)
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to record first frame metric: ${e.message}")
        }
    }

    /**
     * Completes the app startup trace once the user reaches the interactive destination screen (time-to-full-display / TTFD).
     */
    fun stopAppStartupTrace(destinationScreen: String) {
        val trace = appStartupTrace ?: return
        appStartupTrace = null
        try {
            val elapsed = if (appStartElapsedRealtimeMs > 0L) {
                SystemClock.elapsedRealtime() - appStartElapsedRealtimeMs
            } else 0L
            trace.putAttribute("destination_screen", destinationScreen.take(40))
            if (elapsed > 0L) {
                trace.putMetric("ttfd_ms", elapsed)
            }
            trace.stop()
        } catch (e: Exception) {
            Log.w(TAG, "Failed to stop app_startup_trace: ${e.message}")
        }
    }

    /**
     * Starts a screen rendering trace that measures first-frame render time as well as
     * hardware FrameMetrics (total frames, slow frames >16ms, frozen frames >700ms).
     */
    fun startScreenRenderTrace(screenName: String, activity: Activity? = null) {
        val sanitized = screenName.lowercase().replace(Regex("[^a-z0-9_]"), "_").take(24)
        val traceKey = "screen_render_$sanitized"
        stopScreenRenderTrace(screenName, activity)

        try {
            val startMs = SystemClock.elapsedRealtime()
            val trace = FirebasePerformance.getInstance().newTrace(traceKey)
            trace.putAttribute("screen_name", screenName.take(40))
            trace.start()
            activeTraces[traceKey] = trace

            // Measure first-frame render latency on the UI Choreographer
            Choreographer.getInstance().postFrameCallback {
                val firstFrameMs = (SystemClock.elapsedRealtime() - startMs).coerceAtLeast(0L)
                activeTraces[traceKey]?.putMetric("first_frame_ms", firstFrameMs)
            }

            // Attach Window.OnFrameMetricsAvailableListener (API 24+) to track jank/slow/frozen frames
            if (activity?.window != null) {
                val listener = Window.OnFrameMetricsAvailableListener { _, frameMetrics, _ ->
                    val active = activeTraces[traceKey] ?: return@OnFrameMetricsAvailableListener
                    val totalDurationNs = frameMetrics.getMetric(FrameMetrics.TOTAL_DURATION)
                    val totalDurationMs = totalDurationNs / 1_000_000L
                    active.incrementMetric("total_frames", 1L)
                    if (totalDurationMs > 16L) {
                        active.incrementMetric("slow_frames", 1L)
                    }
                    if (totalDurationMs > 700L) {
                        active.incrementMetric("frozen_frames", 1L)
                    }
                }
                frameMetricsListeners[traceKey] = listener
                runCatching {
                    activity.window.addOnFrameMetricsAvailableListener(listener, frameHandler)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to start screen render trace for $screenName: ${e.message}")
        }
    }

    /**
     * Stops an active screen rendering trace and detaches its Window FrameMetrics listener.
     */
    fun stopScreenRenderTrace(screenName: String, activity: Activity? = null) {
        val sanitized = screenName.lowercase().replace(Regex("[^a-z0-9_]"), "_").take(24)
        val traceKey = "screen_render_$sanitized"

        val listener = frameMetricsListeners.remove(traceKey)
        if (listener != null && activity?.window != null) {
            runCatching {
                activity.window.removeOnFrameMetricsAvailableListener(listener)
            }
        }

        val trace = activeTraces.remove(traceKey) ?: return
        runCatching { trace.stop() }
    }

    /**
     * Creates and starts an HttpMetric for tracking OkHttp / Retrofit network request latencies.
     */
    fun startHttpMetric(url: String, httpMethod: String, requestPayloadBytes: Long = -1L): HttpMetric? {
        return try {
            val method = when (httpMethod.uppercase()) {
                "GET" -> FirebasePerformance.HttpMethod.GET
                "POST" -> FirebasePerformance.HttpMethod.POST
                "PUT" -> FirebasePerformance.HttpMethod.PUT
                "DELETE" -> FirebasePerformance.HttpMethod.DELETE
                "HEAD" -> FirebasePerformance.HttpMethod.HEAD
                "PATCH" -> FirebasePerformance.HttpMethod.PATCH
                "OPTIONS" -> FirebasePerformance.HttpMethod.OPTIONS
                else -> FirebasePerformance.HttpMethod.GET
            }
            val metric = FirebasePerformance.getInstance().newHttpMetric(url, method)
            if (requestPayloadBytes >= 0L) {
                metric.setRequestPayloadSize(requestPayloadBytes)
            }
            metric.start()
            metric
        } catch (e: Exception) {
            Log.w(TAG, "Failed to start HttpMetric for $url: ${e.message}")
            null
        }
    }

    /**
     * Records response metadata and stops an active HttpMetric.
     */
    fun finishHttpMetric(
        metric: HttpMetric?,
        responseCode: Int,
        contentType: String? = null,
        responsePayloadBytes: Long = -1L,
        errorAttribute: String? = null
    ) {
        if (metric == null) return
        try {
            if (responseCode > 0) {
                metric.setHttpResponseCode(responseCode)
            }
            if (!contentType.isNullOrBlank()) {
                metric.setResponseContentType(contentType)
            }
            if (responsePayloadBytes >= 0L) {
                metric.setResponsePayloadSize(responsePayloadBytes)
            }
            if (!errorAttribute.isNullOrBlank()) {
                metric.putAttribute("error", errorAttribute.take(80))
            }
            metric.stop()
        } catch (e: Exception) {
            Log.w(TAG, "Failed to finish HttpMetric: ${e.message}")
        }
    }

    /**
     * Wraps a suspending network or backend operation (e.g. Cloud Functions callable or Firestore query)
     * in a custom Firebase Performance Trace with latency and status attributes.
     */
    suspend fun <T> traceSuspend(
        traceName: String,
        attributes: Map<String, String> = emptyMap(),
        block: suspend (Trace?) -> T
    ): T {
        val sanitized = traceName.lowercase().replace(Regex("[^a-z0-9_]"), "_").take(32)
        val startMs = SystemClock.elapsedRealtime()
        val trace = runCatching {
            FirebasePerformance.getInstance().newTrace(sanitized).apply {
                attributes.forEach { (k, v) ->
                    putAttribute(k.take(32), v.take(80))
                }
                start()
            }
        }.getOrNull()

        return try {
            val result = block(trace)
            val latencyMs = (SystemClock.elapsedRealtime() - startMs).coerceAtLeast(0L)
            runCatching {
                trace?.putAttribute("status", "success")
                trace?.putMetric("latency_ms", latencyMs)
            }
            result
        } catch (e: Throwable) {
            val latencyMs = (SystemClock.elapsedRealtime() - startMs).coerceAtLeast(0L)
            runCatching {
                trace?.putAttribute("status", "error")
                trace?.putAttribute("error_type", e.javaClass.simpleName.take(40))
                trace?.putMetric("latency_ms", latencyMs)
            }
            throw e
        } finally {
            runCatching { trace?.stop() }
        }
    }
}
