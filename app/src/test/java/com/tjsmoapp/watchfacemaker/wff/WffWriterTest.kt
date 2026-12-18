package com.tjsmoapp.watchfacemaker.wff

import com.tjsmoapp.watchfacemaker.model.ClockType
import com.tjsmoapp.watchfacemaker.model.FaceDesign
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Test
import org.w3c.dom.Document

class WffWriterTest {

    private fun parse(xml: String): Document =
        DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(xml.byteInputStream())

    @Test
    fun defaultDesignIsWellFormedXml() {
        val doc = parse(WffWriter.write(FaceDesign()))
        assertEquals("WatchFace", doc.documentElement.tagName)
        assertEquals("450", doc.documentElement.getAttribute("width"))
    }

    @Test
    fun onlyEnabledComplicationsAreWritten() {
        val design = FaceDesign(
            complications = FaceDesign.defaultSlots().map { it.copy(enabled = it.index <= 2) },
        )
        val doc = parse(WffWriter.write(design))
        assertEquals(2, doc.getElementsByTagName("ComplicationSlot").length)
    }

    @Test
    fun allFiveComplicationsCanBeEnabled() {
        val design = FaceDesign(complications = FaceDesign.defaultSlots().map { it.copy(enabled = true) })
        val doc = parse(WffWriter.write(design))
        assertEquals(5, doc.getElementsByTagName("ComplicationSlot").length)
    }

    @Test
    fun clockTypeControlsWhichClocksAreWritten() {
        val digital = parse(WffWriter.write(FaceDesign(clockType = ClockType.DIGITAL)))
        assertEquals(1, digital.getElementsByTagName("DigitalClock").length)
        assertEquals(0, digital.getElementsByTagName("PartDraw").length)

        val analog = parse(WffWriter.write(FaceDesign(clockType = ClockType.ANALOG)))
        assertEquals(0, analog.getElementsByTagName("DigitalClock").length)
        assertEquals(3, analog.getElementsByTagName("PartDraw").length)
    }

    @Test
    fun colorsAreWrittenAsArgbHex() {
        assertEquals("#FF80CBC4", WffWriter.color(0xFF80CBC4))
    }

    @Test
    fun clockColorIsApplied() {
        val xml = WffWriter.write(FaceDesign(clockType = ClockType.DIGITAL, clockColor = 0xFFFF5722))
        assert(xml.contains("color=\"#FFFF5722\""))
    }
}
