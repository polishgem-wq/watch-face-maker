package com.tjsmoapp.watchfacemaker.ui

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.tjsmoapp.watchfacemaker.model.ClockFont
import com.tjsmoapp.watchfacemaker.model.ClockType
import com.tjsmoapp.watchfacemaker.model.ComplicationSource
import com.tjsmoapp.watchfacemaker.model.FaceDesign
import java.io.File
import com.tjsmoapp.watchfacemaker.face.FaceApkBuilder
import com.tjsmoapp.watchfacemaker.face.FaceValidationException
import com.tjsmoapp.watchfacemaker.transfer.WatchSender
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/** Palette offered for clock and complication colors. */
private val palette = listOf(
    0xFFFFFFFF, 0xFFFFD54F, 0xFFFF8A65, 0xFFE57373, 0xFFF06292, 0xFFBA68C8,
    0xFF7986CB, 0xFF4FC3F7, 0xFF80CBC4, 0xFFAED581, 0xFFBDBDBD, 0xFF000000,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var designJson by rememberSaveable { mutableStateOf(Json.encodeToString(FaceDesign.serializer(), FaceDesign())) }
    val design = Json.decodeFromString(FaceDesign.serializer(), designJson)
    fun update(change: (FaceDesign) -> FaceDesign) {
        designJson = Json.encodeToString(FaceDesign.serializer(), change(design))
    }

    var installStatus by remember { mutableStateOf<String?>(null) }
    var background by remember { mutableStateOf<ImageBitmap?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val file = importImage(context, uri)
            background = BitmapFactory.decodeFile(file.path)?.asImageBitmap()
            update { it.copy(backgroundImage = file.name) }
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Watch Face Maker") }) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            FacePreview(design, background, Modifier.fillMaxWidth().padding(horizontal = 32.dp))

            Section("Clock type") {
                ChipRow(ClockType.entries, design.clockType, { it.name.lowercase().replaceFirstChar(Char::uppercase) }) { t ->
                    update { it.copy(clockType = t) }
                }
            }
            Section("Clock font") {
                ChipRow(ClockFont.entries, design.clockFont, { it.label }) { f -> update { it.copy(clockFont = f) } }
            }
            Section("Clock color") {
                ColorRow(design.clockColor) { c -> update { it.copy(clockColor = c) } }
            }
            Section("Background") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) { Text("Import image") }
                    if (design.backgroundImage != null) {
                        OutlinedButton(onClick = {
                            background = null
                            update { it.copy(backgroundImage = null) }
                        }) { Text("Remove image") }
                    }
                }
                ColorRow(design.backgroundColor) { c -> update { it.copy(backgroundColor = c) } }
            }
            Section("Complications color") {
                ColorRow(design.complicationColor) { c -> update { it.copy(complicationColor = c) } }
            }
            design.complications.forEach { slot ->
                Section("Complication ${slot.index}") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(if (slot.enabled) "On" else "Off", Modifier.weight(1f))
                        Switch(checked = slot.enabled, onCheckedChange = { on ->
                            update { d -> d.copy(complications = d.complications.map { if (it.index == slot.index) it.copy(enabled = on) else it }) }
                        })
                    }
                    if (slot.enabled) {
                        ChipRow(ComplicationSource.entries, slot.source, { it.label }) { src ->
                            update { d -> d.copy(complications = d.complications.map { if (it.index == slot.index) it.copy(source = src) else it }) }
                        }
                    }
                }
            }

            Button(
                enabled = installStatus == null,
                onClick = {
                    scope.launch {
                        val message = installOnWatch(context, design) { installStatus = it }
                        installStatus = null
                        snackbar.showSnackbar(message)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(installStatus ?: "Install on watch") }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        content()
    }
}

@Composable
private fun <T> ChipRow(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    // Simple wrapping: two rows at most for the option counts used here.
    options.chunked(3).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { option ->
                FilterChip(selected = option == selected, onClick = { onSelect(option) }, label = { Text(label(option)) })
            }
        }
    }
}

@Composable
private fun ColorRow(selected: Long, onSelect: (Long) -> Unit) {
    palette.chunked(6).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            row.forEach { c ->
                val outline = if (c == selected) MaterialTheme.colorScheme.primary else Color.Gray
                Row(
                    Modifier
                        .size(36.dp)
                        .border(if (c == selected) 3.dp else 1.dp, outline, CircleShape)
                        .padding(3.dp)
                        .background(Color(c), CircleShape)
                        .clickable { onSelect(c) },
                ) {}
            }
        }
    }
}

/** Builds the face on the phone, sends it to the watch, and returns a message for the user. */
private suspend fun installOnWatch(context: Context, design: FaceDesign, status: (String) -> Unit): String =
    try {
        status("Building face...")
        val face = withContext(Dispatchers.Default) { FaceApkBuilder(context).build(design) }
        status("Sending to watch...")
        WatchSender(context).send(face) ?: "Installed on your watch."
    } catch (e: FaceValidationException) {
        e.message ?: "The face didn't pass Google's checks."
    } catch (e: TimeoutCancellationException) {
        "The watch didn't answer in time. Open Watch Face Maker on the watch and try again."
    } catch (e: Exception) {
        "Couldn't install: ${e.message ?: e.javaClass.simpleName}"
    }

/** Copies a picked image into the app's own image library and returns the saved file. */
private fun importImage(context: Context, uri: Uri): File {
    val dir = File(context.filesDir, "images").apply { mkdirs() }
    val file = File(dir, "img_${System.currentTimeMillis()}.jpg")
    context.contentResolver.openInputStream(uri)?.use { input -> file.outputStream().use { input.copyTo(it) } }
    return file
}
