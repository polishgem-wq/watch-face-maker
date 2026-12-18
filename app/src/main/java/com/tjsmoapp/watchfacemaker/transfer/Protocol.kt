package com.tjsmoapp.watchfacemaker.transfer

/** Paths and names shared with the watch app (keep in sync with wear/.../Protocol.kt). */
object Protocol {
    /** Capability the watch app advertises, so the phone can find it. */
    const val WATCH_CAPABILITY = "watchfacemaker_watch"

    /** Phone -> watch request carrying the validation token. Watch answers "ok" when ready. */
    const val START_PATH = "/wfm/start"

    /** Phone -> watch channel that streams the face APK. */
    const val APK_PATH = "/wfm/apk"

    /** Watch -> phone message with the install result: "ok" or "error:<reason>". */
    const val RESULT_PATH = "/wfm/result"

    const val SETUP_TIMEOUT_MS = 30_000L
    const val INSTALL_TIMEOUT_MS = 120_000L
}
