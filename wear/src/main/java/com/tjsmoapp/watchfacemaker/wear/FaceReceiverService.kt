package com.tjsmoapp.watchfacemaker.wear

import android.content.Context
import android.os.PowerManager
import androidx.core.net.toUri
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.ChannelClient
import com.google.android.gms.wearable.Wearable
import com.google.android.gms.wearable.WearableListenerService
import java.io.File
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Receives faces from the phone: first a request with the validation token, then a channel
 * that streams the face APK. Installs it and reports the result back to the phone.
 */
class FaceReceiverService : WearableListenerService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onRequest(nodeId: String, path: String, data: ByteArray): Task<ByteArray?>? {
        if (path != Protocol.START_PATH) return Tasks.forResult(null)
        prefs().edit().putString(KEY_TOKEN, String(data)).apply()
        LastStatus.set(this, "Receiving a face...")
        return Tasks.forResult("ok".toByteArray())
    }

    override fun onChannelOpened(channel: ChannelClient.Channel) {
        if (channel.path != Protocol.APK_PATH) return
        val token = prefs().getString(KEY_TOKEN, null) ?: return
        val wakeLock = (getSystemService(Context.POWER_SERVICE) as PowerManager)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "watchfacemaker:install")
            .apply { acquire(3 * 60 * 1000L) }

        scope.launch {
            val channelClient = Wearable.getChannelClient(this@FaceReceiverService)
            val file = File(cacheDir, "incoming.apk")
            val received = CompletableDeferred<Boolean>()
            val callback = object : ChannelClient.ChannelCallback() {
                override fun onInputClosed(c: ChannelClient.Channel, closeReason: Int, appErrorCode: Int) {
                    received.complete(closeReason == CLOSE_REASON_NORMAL)
                }
            }
            val result = try {
                channelClient.registerChannelCallback(channel, callback).await()
                channelClient.receiveFile(channel, file.toUri(), false).await()
                val ok = withTimeoutOrNull(120_000L) { received.await() } ?: false
                if (!ok) "The face didn't arrive completely" else FaceInstaller(this@FaceReceiverService).install(file, token)
            } catch (e: Exception) {
                "Install failed: ${e.message ?: e.javaClass.simpleName}"
            } finally {
                channelClient.unregisterChannelCallback(channel, callback)
            }

            LastStatus.set(this@FaceReceiverService, result?.let { "Last install failed: $it" } ?: "New face installed.")
            val reply = if (result == null) "ok" else "error:$result"
            runCatching {
                Wearable.getMessageClient(this@FaceReceiverService)
                    .sendMessage(channel.nodeId, Protocol.RESULT_PATH, reply.toByteArray()).await()
            }
            if (wakeLock.isHeld) wakeLock.release()
        }
    }

    private fun prefs() = getSharedPreferences("transfer", MODE_PRIVATE)

    companion object {
        private const val KEY_TOKEN = "token"
    }
}

/** Last install result, shown on the watch app's screen. */
object LastStatus {
    fun get(context: Context): String? =
        context.getSharedPreferences("transfer", Context.MODE_PRIVATE).getString("status", null)

    fun set(context: Context, value: String) {
        context.getSharedPreferences("transfer", Context.MODE_PRIVATE).edit().putString("status", value).apply()
    }
}
