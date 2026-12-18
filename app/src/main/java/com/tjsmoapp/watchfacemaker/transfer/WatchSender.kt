package com.tjsmoapp.watchfacemaker.transfer

import android.content.Context
import android.net.Uri
import com.google.android.gms.wearable.CapabilityClient
import com.google.android.gms.wearable.MessageClient
import com.google.android.gms.wearable.Wearable
import com.tjsmoapp.watchfacemaker.face.FacePackage
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

/** Sends a validated face APK straight to the paired watch over the Wear Data Layer (Bluetooth). */
class WatchSender(context: Context) {
    private val capabilityClient = Wearable.getCapabilityClient(context)
    private val messageClient = Wearable.getMessageClient(context)
    private val channelClient = Wearable.getChannelClient(context)

    /** Returns null on success, or a message explaining what went wrong. */
    suspend fun send(face: FacePackage): String? {
        val node = capabilityClient
            .getCapability(Protocol.WATCH_CAPABILITY, CapabilityClient.FILTER_REACHABLE)
            .await()
            .nodes
            .firstOrNull()
            ?: return "Couldn't find your watch. Check it's connected to this phone and the Watch Face Maker watch app is installed."

        val result = CompletableDeferred<String>()
        val listener = MessageClient.OnMessageReceivedListener { event ->
            if (event.path == Protocol.RESULT_PATH && event.sourceNodeId == node.id) {
                result.complete(String(event.data))
            }
        }
        messageClient.addListener(listener).await()
        try {
            val reply = withTimeout(Protocol.SETUP_TIMEOUT_MS) {
                messageClient.sendRequest(node.id, Protocol.START_PATH, face.validationToken.toByteArray()).await()
            }
            if (String(reply) != "ok") return "The watch isn't ready: ${String(reply)}"

            val channel = channelClient.openChannel(node.id, Protocol.APK_PATH).await()
            channelClient.sendFile(channel, Uri.fromFile(face.file)).await()

            val outcome = withTimeout(Protocol.INSTALL_TIMEOUT_MS) { result.await() }
            return if (outcome == "ok") null else outcome.removePrefix("error:")
        } finally {
            messageClient.removeListener(listener)
        }
    }
}
