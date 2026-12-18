package com.tjsmoapp.watchfacemaker.face

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import com.android.developers.androidify.watchface.creator.PackPackage
import com.google.android.wearable.watchface.validator.client.DwfValidatorFactory
import com.tjsmoapp.watchfacemaker.model.ClockType
import com.tjsmoapp.watchfacemaker.model.FaceDesign
import com.tjsmoapp.watchfacemaker.ui.loadTypeface
import com.tjsmoapp.watchfacemaker.wff.WffWriter
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID

/** A validated face APK, ready to send to the watch. */
class FacePackage(val file: File, val validationToken: String)

/**
 * Builds a Watch Face Push APK from a [FaceDesign], entirely on the phone:
 * WFF XML + resources -> Pack (native) -> signed with [FaceSigner] -> checked by Google's validator.
 */
class FaceApkBuilder(private val context: Context) {

    fun build(design: FaceDesign): FacePackage {
        // Watch Face Push only accepts faces named <our package>.watchfacepush.<name>.
        val facePackageName = context.packageName + ".watchfacepush.face" +
            UUID.randomUUID().toString().replace("-", "").take(12)

        val pkg = PackPackage(androidManifest = manifest(facePackageName, design.name))
        pkg.resources += PackPackage.Resource.fromStringContents("raw", "watchface.xml", WffWriter.write(design))
        pkg.resources += PackPackage.Resource.fromStringContents("xml", "watch_face_info.xml", WATCH_FACE_INFO)
        pkg.resources += PackPackage.Resource.fromStringContents("values", "strings.xml", "<resources></resources>")
        pkg.resources += PackPackage.Resource.fromByteArrayContents("drawable", "preview.png", renderPreview(design).png())

        loadBackground(design)?.let {
            pkg.resources += PackPackage.Resource.fromByteArrayContents(
                "drawable", "${WffWriter.BACKGROUND_RESOURCE}.webp", it.webp(),
            )
        }
        design.clockFont.let { font ->
            if (font.assetFile != null && font.resourceName != null && design.clockType != ClockType.ANALOG) {
                val bytes = context.assets.open("fonts/${font.assetFile}").use { it.readBytes() }
                pkg.resources += PackPackage.Resource.fromByteArrayContents("font", "${font.resourceName}.ttf", bytes)
            }
        }

        val signed = FaceSigner.sign(pkg.compileApk())
        val file = File(context.cacheDir, "face.apk").apply { writeBytes(signed) }

        val result = DwfValidatorFactory.create().validate(file, context.packageName)
        if (result.failures().isNotEmpty()) {
            throw FaceValidationException(result.failures().joinToString("\n") { it.toString() })
        }
        return FacePackage(file, result.validationToken())
    }

    /** Background picture center-cropped to the 450 x 450 face, or null if none is set. */
    fun loadBackground(design: FaceDesign): Bitmap? {
        val name = design.backgroundImage ?: return null
        val src = BitmapFactory.decodeFile(File(File(context.filesDir, "images"), name).path) ?: return null
        val side = minOf(src.width, src.height)
        val crop = Rect((src.width - side) / 2, (src.height - side) / 2, (src.width + side) / 2, (src.height + side) / 2)
        val out = Bitmap.createBitmap(FaceDesign.SIZE, FaceDesign.SIZE, Bitmap.Config.ARGB_8888)
        Canvas(out).drawBitmap(src, crop, Rect(0, 0, FaceDesign.SIZE, FaceDesign.SIZE), Paint(Paint.FILTER_BITMAP_FLAG))
        return out
    }

    /** A still image shown in the watch's face picker. */
    private fun renderPreview(design: FaceDesign): Bitmap {
        val size = FaceDesign.SIZE
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(design.backgroundColor.toInt())
        loadBackground(design)?.let { canvas.drawBitmap(it, 0f, 0f, null) }
        val c = size / 2f
        if (design.clockType != ClockType.DIGITAL) {
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = design.clockColor.toInt(); strokeCap = Paint.Cap.ROUND
            }
            p.strokeWidth = 12f; canvas.save(); canvas.rotate(10.1f * 30, c, c); canvas.drawLine(c, c, c, c - 100, p); canvas.restore()
            p.strokeWidth = 8f; canvas.save(); canvas.rotate(8.5f * 6, c, c); canvas.drawLine(c, c, c, c - 160, p); canvas.restore()
        }
        if (design.clockType != ClockType.ANALOG) {
            val both = design.clockType == ClockType.BOTH
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = design.clockColor.toInt()
                textSize = if (both) 44f else 96f
                textAlign = Paint.Align.CENTER
                typeface = loadTypeface(context, design.clockFont)
            }
            val y = (if (both) 313f else 225f) - (p.descent() + p.ascent()) / 2
            canvas.drawText("10:08", c, y, p)
        }
        return bmp
    }

    private fun manifest(packageName: String, label: String) = """
        <?xml version="1.0" encoding="utf-8"?>
        <manifest xmlns:android="http://schemas.android.com/apk/res/android"
            package="$packageName"
            android:versionCode="1"
            android:versionName="1.0">
            <uses-feature android:name="android.hardware.type.watch" />
            <uses-sdk android:minSdkVersion="33" android:targetSdkVersion="36" />
            <application android:label="${label.escapeXml()}" android:hasCode="false">
                <property android:name="com.google.wear.watchface.format.version" android:value="2" />
            </application>
        </manifest>
    """.trimIndent()

    private fun String.escapeXml() = replace("&", "&amp;").replace("\"", "&quot;").replace("<", "&lt;")

    private fun Bitmap.png(): ByteArray = ByteArrayOutputStream().also { compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()

    @Suppress("DEPRECATION")
    private fun Bitmap.webp(): ByteArray = ByteArrayOutputStream().also { compress(Bitmap.CompressFormat.WEBP, 85, it) }.toByteArray()

    companion object {
        private val WATCH_FACE_INFO = """
            <?xml version="1.0" encoding="utf-8"?>
            <WatchFaceInfo>
              <Preview value="@drawable/preview" />
              <Editable value="true" />
              <MultipleInstancesAllowed value="true" />
            </WatchFaceInfo>
        """.trimIndent()
    }
}

class FaceValidationException(details: String) : Exception("The watch face didn't pass Google's checks:\n$details")
