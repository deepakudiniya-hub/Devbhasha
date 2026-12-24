package com.example.utils

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import io.agora.rtc2.ChannelMediaOptions
import io.agora.rtc2.Constants
import io.agora.rtc2.IRtcEngineEventHandler
import io.agora.rtc2.RtcEngine
import io.agora.rtc2.RtcEngineConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicLong

object AgoraVoiceManager {
    private const val TAG = "AgoraVoiceManager"

    @OptIn(ExperimentalCoroutinesApi::class)
    private val agoraDispatcher = Dispatchers.IO.limitedParallelism(1)
    private val agoraScope = CoroutineScope(SupervisorJob() + agoraDispatcher)
    private val sessionGeneration = AtomicLong(0L)

    @Volatile
    var rtcEngine: RtcEngine? = null
        private set

    @Volatile
    private var activeAppId: String? = null

    @Volatile
    private var activeSessionId: String? = null

    @Volatile
    var isSimulationMode = true
        private set

    fun isJoinedForSession(sessionId: String): Boolean =
        sessionId.isNotBlank() && activeSessionId == sessionId && rtcEngine != null

    fun markActiveSession(sessionId: String?) {
        activeSessionId = sessionId?.takeIf { it.isNotBlank() }
    }

    fun clearCallbacks() {
        synchronized(this) { clearCallbacksLocked() }
    }

    @Volatile
    var onRemoteJoined: (() -> Unit)? = null

    @Volatile
    var onRemoteLeft: (() -> Unit)? = null

    @Volatile
    var onJoined: (() -> Unit)? = null

    @Volatile
    var onTokenPrivilegeWillExpire: ((String?) -> Unit)? = null

    @Volatile
    var onConnectionLost: (() -> Unit)? = null

    @Volatile
    var onError: ((Int) -> Unit)? = null

    /**
     * Reserve a generation token for a new call setup so any overlapping or
     * cancelled initialization/join can never create a ghost audio call.
     */
    fun prepareNewCall(): Long = sessionGeneration.incrementAndGet()

    private fun clearCallbacksLocked() {
        onRemoteJoined = null
        onRemoteLeft = null
        onJoined = null
        onTokenPrivilegeWillExpire = null
        onConnectionLost = null
        onError = null
    }

    /**
     * Initialize Agora engine off the main thread with cooperative cancellation.
     * Never holds the object lock across [RtcEngine.create] so [leave] / [destroy]
     * on the UI thread never blocks.
     */
    suspend fun initEngineAsync(
        context: Context,
        serverAppId: String? = null,
        expectedGeneration: Long = sessionGeneration.get()
    ): Boolean = withContext(agoraDispatcher) {
        if (!isActive || expectedGeneration != sessionGeneration.get()) {
            return@withContext false
        }
        val appContext = context.applicationContext
        val appId = (serverAppId?.takeIf { it.isNotBlank() } ?: BuildConfig.AGORA_APP_ID).trim()
        if (!appId.matches(Regex("^[0-9a-fA-F]{32}$"))) {
            Log.w(TAG, "Invalid Agora App ID — simulation mode")
            synchronized(this@AgoraVoiceManager) {
                if (expectedGeneration == sessionGeneration.get()) {
                    isSimulationMode = true
                }
            }
            return@withContext false
        }

        val engineToReplace: RtcEngine? = synchronized(this@AgoraVoiceManager) {
            if (expectedGeneration != sessionGeneration.get()) return@withContext false
            if (rtcEngine != null && activeAppId == appId) return@withContext true
            val old = rtcEngine
            rtcEngine = null
            activeAppId = null
            old
        }
        if (engineToReplace != null) {
            destroyInstanceSafely(engineToReplace)
        }
        if (!isActive || expectedGeneration != sessionGeneration.get()) {
            return@withContext false
        }

        var created: RtcEngine? = null
        try {
            val config = RtcEngineConfig().apply {
                mContext = appContext
                mAppId = appId
                mChannelProfile = Constants.CHANNEL_PROFILE_COMMUNICATION
                mEventHandler = object : IRtcEngineEventHandler() {
                    override fun onJoinChannelSuccess(channel: String?, uid: Int, elapsed: Int) {
                        onJoined?.invoke()
                    }
                    override fun onUserJoined(uid: Int, elapsed: Int) {
                        onRemoteJoined?.invoke()
                    }
                    override fun onUserOffline(uid: Int, reason: Int) {
                        onRemoteLeft?.invoke()
                    }
                    override fun onTokenPrivilegeWillExpire(token: String?) {
                        Log.w(TAG, "Agora token privilege will expire; requesting renewal")
                        onTokenPrivilegeWillExpire?.invoke(token)
                    }
                    override fun onConnectionLost() {
                        Log.w(TAG, "Agora RTC connection lost")
                        onConnectionLost?.invoke()
                    }
                    override fun onError(err: Int) {
                        Log.e(TAG, "Agora RTC error: $err")
                        onError?.invoke(err)
                    }
                }
            }
            created = RtcEngine.create(config)
            if (!isActive || expectedGeneration != sessionGeneration.get()) {
                destroyInstanceSafely(created)
                created = null
                return@withContext false
            }
            created.apply {
                setChannelProfile(Constants.CHANNEL_PROFILE_COMMUNICATION)
                enableAudio()
                enableLocalAudio(true)
                setAudioProfile(Constants.AUDIO_PROFILE_DEFAULT, Constants.AUDIO_SCENARIO_DEFAULT)
                setDefaultAudioRoutetoSpeakerphone(true)
            }
            val committed = synchronized(this@AgoraVoiceManager) {
                if (expectedGeneration != sessionGeneration.get()) {
                    false
                } else {
                    rtcEngine = created
                    activeAppId = appId
                    isSimulationMode = false
                    true
                }
            }
            if (!committed) {
                destroyInstanceSafely(created)
                return@withContext false
            }
            true
        } catch (ce: CancellationException) {
            created?.let { destroyInstanceSafely(it) }
            throw ce
        } catch (e: Exception) {
            created?.let { destroyInstanceSafely(it) }
            Log.e(TAG, "Agora init failed", e)
            false
        }
    }

    /**
     * Synchronous wrapper for legacy callers.
     *
     * @param serverAppId App ID returned by the `getAgoraToken` callable. Falls back to
     * BuildConfig only if the server didn't send one.
     */
    @Deprecated(
        message = "Use initEngineAsync to serialize RtcEngine creation and teardown off the caller thread.",
        replaceWith = ReplaceWith("initEngineAsync(context, serverAppId)")
    )
    @Synchronized
    fun initEngine(context: Context, serverAppId: String? = null): Boolean {
        val expectedGeneration = sessionGeneration.get()
        val appId = serverAppId?.takeIf { it.isNotBlank() } ?: BuildConfig.AGORA_APP_ID

        val normalizedAppId = appId.trim()
        if (!normalizedAppId.matches(Regex("^[0-9a-fA-F]{32}$"))) {
            Log.w(TAG, "Invalid Agora App ID — simulation mode")
            isSimulationMode = true
            return false
        }
        if (rtcEngine != null && activeAppId == normalizedAppId) return true
        val oldEngine = rtcEngine
        if (oldEngine != null) {
            rtcEngine = null
            activeAppId = null
            agoraScope.launch {
                destroyInstanceSafely(oldEngine)
            }
        }
        var created: RtcEngine? = null
        return try {
            val config = RtcEngineConfig().apply {
                mContext = context.applicationContext
                mAppId = normalizedAppId
                mChannelProfile = Constants.CHANNEL_PROFILE_COMMUNICATION
                mEventHandler = object : IRtcEngineEventHandler() {
                    override fun onJoinChannelSuccess(channel: String?, uid: Int, elapsed: Int) {
                        onJoined?.invoke()
                    }
                    override fun onUserJoined(uid: Int, elapsed: Int) {
                        onRemoteJoined?.invoke()
                    }
                    override fun onUserOffline(uid: Int, reason: Int) {
                        onRemoteLeft?.invoke()
                    }
                    override fun onTokenPrivilegeWillExpire(token: String?) {
                        Log.w(TAG, "Agora token privilege will expire; requesting renewal")
                        onTokenPrivilegeWillExpire?.invoke(token)
                    }
                    override fun onConnectionLost() {
                        Log.w(TAG, "Agora RTC connection lost")
                        onConnectionLost?.invoke()
                    }
                    override fun onError(err: Int) {
                        Log.e(TAG, "Agora RTC error: $err")
                        onError?.invoke(err)
                    }
                }
            }
            created = RtcEngine.create(config)
            if (expectedGeneration != sessionGeneration.get()) {
                destroyInstanceSafely(created)
                return false
            }
            created.apply {
                setChannelProfile(Constants.CHANNEL_PROFILE_COMMUNICATION)
                enableAudio()
                enableLocalAudio(true)
                setAudioProfile(Constants.AUDIO_PROFILE_DEFAULT, Constants.AUDIO_SCENARIO_DEFAULT)
                setDefaultAudioRoutetoSpeakerphone(true)
            }
            if (expectedGeneration != sessionGeneration.get()) {
                agoraScope.launch { destroyInstanceSafely(created) }
                return false
            }
            rtcEngine = created
            activeAppId = normalizedAppId
            isSimulationMode = false
            true
        } catch (e: Exception) {
            created?.let { engine -> agoraScope.launch { destroyInstanceSafely(engine) } }
            Log.e(TAG, "Agora init failed", e)
            false
        }
    }

    /**
     * Join Agora channel off the main thread, aborting cleanly if the call session
     * was cancelled or disposed while initializing.
     */
    suspend fun joinAsync(
        channelName: String,
        token: String,
        uid: Int = 0,
        expectedGeneration: Long = sessionGeneration.get()
    ): Boolean = withContext(agoraDispatcher) {
        if (!isActive || expectedGeneration != sessionGeneration.get()) {
            return@withContext false
        }
        join(channelName, token, uid, expectedGeneration)
    }

    /**
     * Join with a server-issued RTC token. Token, channel and uid must all come
     * from the `getAgoraToken` callable; joining without a token is not allowed.
     */
    @Synchronized
    fun join(
        channelName: String,
        token: String,
        uid: Int = 0,
        expectedGeneration: Long = sessionGeneration.get()
    ): Boolean {
        if (expectedGeneration != sessionGeneration.get()) return false
        val engine = rtcEngine ?: return false
        if (token.isBlank() || channelName.isBlank()) {
            Log.w(TAG, "Refusing to join Agora channel without a server-issued token")
            return false
        }
        val options = ChannelMediaOptions().apply {
            channelProfile = Constants.CHANNEL_PROFILE_COMMUNICATION
            clientRoleType = Constants.CLIENT_ROLE_BROADCASTER
            publishMicrophoneTrack = true
            autoSubscribeAudio = true
        }
        engine.enableAudio()
        engine.enableLocalAudio(true)
        engine.muteLocalAudioStream(false)
        engine.muteAllRemoteAudioStreams(false)
        if (expectedGeneration != sessionGeneration.get()) {
            try { engine.leaveChannel() } catch (_: Exception) {}
            return false
        }
        val res = engine.joinChannel(token, channelName.trim(), uid, options)
        if (res == 0) {
            engine.setEnableSpeakerphone(true)
        } else {
            Log.w(TAG, "Agora joinChannel failed with code: $res")
        }
        return res == 0
    }

    @Synchronized
    fun renewToken(token: String) {
        if (token.isNotBlank()) rtcEngine?.renewToken(token)
    }

    fun leave() {
        val engineToLeave: RtcEngine?
        synchronized(this) {
            sessionGeneration.incrementAndGet()
            engineToLeave = rtcEngine
            rtcEngine = null
            activeAppId = null
            activeSessionId = null
            isSimulationMode = true
            clearCallbacksLocked()
        }
        if (engineToLeave != null) {
            agoraScope.launch {
                destroyInstanceSafely(engineToLeave)
            }
        }
    }

    fun destroy() {
        val engineToDestroy: RtcEngine?
        synchronized(this) {
            sessionGeneration.incrementAndGet()
            engineToDestroy = rtcEngine
            rtcEngine = null
            activeAppId = null
            activeSessionId = null
            isSimulationMode = true
            clearCallbacksLocked()
        }
        if (engineToDestroy != null) {
            agoraScope.launch {
                destroyInstanceSafely(engineToDestroy)
            }
        }
    }

    private fun destroyInstanceSafely(engine: RtcEngine) {
        try {
            engine.leaveChannel()
        } catch (e: Exception) {
            Log.w(TAG, "Agora leaveChannel error: ${e.message}")
        } finally {
            destroyRtcEngineSafely()
        }
    }

    private fun destroyRtcEngineSafely() {
        val shouldDestroy = synchronized(this) { rtcEngine == null }
        if (shouldDestroy) {
            try {
                RtcEngine.destroy()
            } catch (e: Exception) {
                Log.w(TAG, "Agora destroy error: ${e.message}")
            }
        }
    }

    @Synchronized
    fun setMuted(muted: Boolean) {
        try {
            rtcEngine?.muteLocalAudioStream(muted)
        } catch (e: Exception) {
            Log.w(TAG, "Agora muteLocalAudioStream error: ${e.message}")
            CrashlyticsUtils.logNonFatal(e)
        }
    }

    @Synchronized
    fun setSpeaker(on: Boolean) {
        try {
            rtcEngine?.setEnableSpeakerphone(on)
        } catch (e: Exception) {
            Log.w(TAG, "Agora setEnableSpeakerphone error: ${e.message}")
            CrashlyticsUtils.logNonFatal(e)
        }
    }
}
