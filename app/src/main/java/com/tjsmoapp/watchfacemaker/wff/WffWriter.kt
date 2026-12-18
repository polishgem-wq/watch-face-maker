package com.tjsmoapp.watchfacemaker.wff

import com.tjsmoapp.watchfacemaker.model.ClockFont
import com.tjsmoapp.watchfacemaker.model.ClockType
import com.tjsmoapp.watchfacemaker.model.ComplicationSlot
import com.tjsmoapp.watchfacemaker.model.FaceDesign

/**
 * Turns a [FaceDesign] into Watch Face Format (WFF) XML, the file that goes in
 * `res/raw/watchface.xml` of the pushed watch face APK.
 *
 * Reference: https://developer.android.com/training/wearables/wff
 */
object WffWriter {

    const val BACKGROUND_RESOURCE = "background"
    private const val SLOT_SIZE = 96

    fun write(design: FaceDesign): String = buildString {
        val size = FaceDesign.SIZE
        appendLine("""<?xml version="1.0" encoding="utf-8"?>""")
        appendLine("""<WatchFace width="$size" height="$size">""")
        appendLine("""  <Metadata key="CLOCK_TYPE" value="${if (design.clockType == ClockType.DIGITAL) "DIGITAL" else "ANALOG"}"/>""")
        appendLine("""  <Metadata key="PREVIEW_TIME" value="10:08:32"/>""")
        appendLine("""  <Scene backgroundColor="${color(design.backgroundColor)}">""")

        if (design.backgroundImage != null) {
            appendLine("""    <PartImage x="0" y="0" width="$size" height="$size">""")
            appendLine("""      <Image resource="$BACKGROUND_RESOURCE"/>""")
            // Hide the picture in always-on mode to save battery.
            appendLine("""      <Variant mode="AMBIENT" target="alpha" value="0"/>""")
            appendLine("""    </PartImage>""")
        }

        design.complications.filter { it.enabled }.forEach { appendComplication(it, design) }

        if (design.clockType != ClockType.ANALOG) appendDigital(design)
        if (design.clockType != ClockType.DIGITAL) appendAnalog(design)

        appendLine("""  </Scene>""")
        appendLine("""</WatchFace>""")
    }

    private fun StringBuilder.appendDigital(design: FaceDesign) {
        val both = design.clockType == ClockType.BOTH
        val w = if (both) 200 else 320
        val h = if (both) 56 else 110
        val x = (FaceDesign.SIZE - w) / 2
        val y = if (both) 285 else (FaceDesign.SIZE - h) / 2
        val fontSize = if (both) 44 else 96
        appendLine("""    <DigitalClock x="$x" y="$y" width="$w" height="$h">""")
        appendLine("""      <TimeText format="hh:mm" align="CENTER" x="0" y="0" width="$w" height="$h">""")
        appendLine("""        <Font family="${fontFamily(design.clockFont)}" size="$fontSize" color="${color(design.clockColor)}"/>""")
        appendLine("""      </TimeText>""")
        appendLine("""    </DigitalClock>""")
    }

    private fun StringBuilder.appendAnalog(design: FaceDesign) {
        val c = FaceDesign.SIZE / 2
        val col = color(design.clockColor)
        // Hour, minute and second hands drawn as lines that rotate around the center.
        hand(c, length = 100, thickness = 12, col, angle = "([HOUR_0_11] + [MINUTE] / 60) * 30")
        hand(c, length = 160, thickness = 8, col, angle = "([MINUTE] + [SECOND] / 60) * 6")
        hand(c, length = 180, thickness = 3, col, angle = "[SECOND] * 6", hideInAmbient = true)
    }

    private fun StringBuilder.hand(
        c: Int,
        length: Int,
        thickness: Int,
        col: String,
        angle: String,
        hideInAmbient: Boolean = false,
    ) {
        val size = FaceDesign.SIZE
        appendLine("""    <PartDraw x="0" y="0" width="$size" height="$size" pivotX="0.5" pivotY="0.5">""")
        appendLine("""      <Line startX="$c" startY="$c" endX="$c" endY="${c - length}">""")
        appendLine("""        <Stroke color="$col" thickness="$thickness" cap="ROUND"/>""")
        appendLine("""      </Line>""")
        appendLine("""      <Transform target="angle" value="$angle"/>""")
        if (hideInAmbient) appendLine("""      <Variant mode="AMBIENT" target="alpha" value="0"/>""")
        appendLine("""    </PartDraw>""")
    }

    private fun StringBuilder.appendComplication(slot: ComplicationSlot, design: FaceDesign) {
        val s = SLOT_SIZE
        val col = color(slot.color ?: design.complicationColor)
        appendLine("""    <ComplicationSlot slotId="${slot.index}" x="${slot.centerX - s / 2}" y="${slot.centerY - s / 2}" width="$s" height="$s" supportedTypes="SHORT_TEXT RANGED_VALUE" isCustomizable="TRUE">""")
        appendLine("""      <DefaultProviderPolicy defaultSystemProvider="${slot.source.wffProvider}" defaultSystemProviderType="SHORT_TEXT"/>""")
        appendLine("""      <BoundingOval x="0" y="0" width="$s" height="$s"/>""")
        for (type in listOf("SHORT_TEXT", "RANGED_VALUE")) {
            appendLine("""      <Complication type="$type">""")
            appendLine("""        <PartText x="0" y="0" width="$s" height="$s">""")
            appendLine("""          <Text align="CENTER">""")
            appendLine("""            <Font family="SYNC_TO_DEVICE" size="24" color="$col">""")
            appendLine("""              <Template>%s<Parameter expression="[COMPLICATION.TEXT]"/></Template>""")
            appendLine("""            </Font>""")
            appendLine("""          </Text>""")
            appendLine("""        </PartText>""")
            appendLine("""      </Complication>""")
        }
        appendLine("""    </ComplicationSlot>""")
    }

    // TODO(milestone 2): bundle real font files in the face APK for the non-default fonts.
    private fun fontFamily(font: ClockFont): String = when (font) {
        ClockFont.DEVICE -> "SYNC_TO_DEVICE"
        ClockFont.CONDENSED -> "font_condensed"
        ClockFont.ROUNDED -> "font_rounded"
        ClockFont.MONO -> "font_mono"
    }

    /** WFF colors are #AARRGGBB. */
    fun color(argb: Long): String = "#%08X".format(argb and 0xFFFFFFFFL)
}
