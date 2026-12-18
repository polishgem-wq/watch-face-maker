package com.tjsmoapp.watchfacemaker.wear

import android.content.Context
import android.content.pm.PackageManager
import android.os.ParcelFileDescriptor
import androidx.core.content.ContextCompat
import androidx.wear.watchfacepush.WatchFacePushManager
import androidx.wear.watchfacepush.WatchFacePushManagerFactory
import java.io.File

/** Installs a received face APK with the Watch Face Push API and makes it the active face. */
class FaceInstaller(private val context: Context) {

    /** Returns null on success, or a short reason on failure. */
    suspend fun install(apk: File, token: String): String? {
        val manager = WatchFacePushManagerFactory.createWatchFacePushManager(context)
        val slots = manager.listWatchFaces()
        try {
            ParcelFileDescriptor.open(apk, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
                if (slots.remainingSlotCount > 0) {
                    manager.addWatchFace(fd, token)
                } else {
                    // Wear OS 6 gives each app one slot, so a new face replaces the previous one.
                    manager.updateWatchFace(slots.installedWatchFaceDetails.first().slotId, fd, token)
                }
            }
        } catch (e: WatchFacePushManager.AddWatchFaceException) {
            return "The watch refused the face (${e.message})"
        } catch (e: WatchFacePushManager.UpdateWatchFaceException) {
            return "The watch refused the face (${e.message})"
        } finally {
            apk.delete()
        }

        trySetActive(manager)
        return null
    }

    /**
     * The set-active call works once per install of this app. After that, the user picks the
     * face on the watch (long-press the watch face), which keeps showing our latest face.
     */
    private suspend fun trySetActive(manager: WatchFacePushManager) {
        val granted = ContextCompat.checkSelfPermission(context, Protocol.SET_ACTIVE_PERMISSION) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) return
        val installed = manager.listWatchFaces().installedWatchFaceDetails.firstOrNull() ?: return
        if (manager.isWatchFaceActive(installed.packageName)) return
        runCatching { manager.setWatchFaceAsActive(installed.slotId) }
    }
}
