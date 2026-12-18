package com.tjsmoapp.watchfacemaker.model

import kotlinx.serialization.Serializable

/** How the time is shown on the face. */
@Serializable
enum class ClockType { ANALOG, DIGITAL, BOTH }

/**
 * Fonts offered for the clock. Non-default fonts ship in `assets/fonts` and are copied into
 * each face APK as `res/font/<resourceName>.ttf`.
 */
@Serializable
enum class ClockFont(val label: String, val assetFile: String?, val resourceName: String?) {
    DEVICE("Watch default", null, null),
    CONDENSED("Condensed", "BebasNeue-Regular.ttf", "font_condensed"),
    ROUNDED("Rounded", "VarelaRound-Regular.ttf", "font_rounded"),
    MONO("Monospace", "SpaceMono-Regular.ttf", "font_mono"),
}

/** Data a complication slot can show, mapped to Wear OS system providers. */
@Serializable
enum class ComplicationSource(val label: String, val wffProvider: String) {
    STEPS("Steps", "STEP_COUNT"),
    BATTERY("Battery", "WATCH_BATTERY"),
    HEART_RATE("Heart rate", "HEART_RATE"),
    DATE("Date", "DAY_AND_DATE"),
    NEXT_EVENT("Next event", "NEXT_EVENT"),
    SUNRISE_SUNSET("Sunrise/sunset", "SUNRISE_SUNSET"),
}

/** One of the five complication slots. Position is the slot's center on the 450 x 450 face. */
@Serializable
data class ComplicationSlot(
    val index: Int,
    val enabled: Boolean,
    val source: ComplicationSource,
    val centerX: Int,
    val centerY: Int,
    /** Overrides [FaceDesign.complicationColor] for this slot when set. ARGB. */
    val color: Long? = null,
)

/**
 * A watch face design. This is the single source of truth: the phone preview draws it,
 * and [com.tjsmoapp.watchfacemaker.wff.WffWriter] turns it into Watch Face Format XML.
 */
@Serializable
data class FaceDesign(
    val name: String = "My face",
    val clockType: ClockType = ClockType.BOTH,
    val clockFont: ClockFont = ClockFont.DEVICE,
    /** ARGB colors stored as Long so they serialize cleanly. */
    val clockColor: Long = 0xFFFFFFFF,
    val backgroundColor: Long = 0xFF000000,
    /** File name of an imported or built-in picture used as the background, if any. */
    val backgroundImage: String? = null,
    val complicationColor: Long = 0xFF80CBC4,
    val complications: List<ComplicationSlot> = defaultSlots(),
) {
    companion object {
        const val SIZE = 450
        const val MAX_COMPLICATIONS = 5

        /** Five slots laid out around the face: top, left, right, bottom-left, bottom-right. */
        fun defaultSlots(): List<ComplicationSlot> = listOf(
            ComplicationSlot(1, true, ComplicationSource.DATE, 225, 95),
            ComplicationSlot(2, true, ComplicationSource.STEPS, 100, 225),
            ComplicationSlot(3, true, ComplicationSource.BATTERY, 350, 225),
            ComplicationSlot(4, false, ComplicationSource.HEART_RATE, 150, 345),
            ComplicationSlot(5, false, ComplicationSource.NEXT_EVENT, 300, 345),
        )
    }
}
