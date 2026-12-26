package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.SystemUtils
import com.example.core.VoiceController
import com.example.data.LiveMessage
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VoicePreset
import com.example.ui.WorkspaceViewModel
import com.example.ui.components.LedStatusDot
import com.example.ui.components.SectionHeader
import java.util.Locale

@Composable
fun LiveStudioScreen(
    viewModel: WorkspaceViewModel,
    voiceController: VoiceController,
    profile: UserProfile?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val messages by viewModel.liveMessages.collectAsState()
    val liveAiState by viewModel.liveAiState.collectAsState()
    val isSpeaking by voiceController.isSpeaking.collectAsState()

    var inputText by remember { mutableStateOf("") }
    var attachedImage by remember { mutableStateOf<Bitmap?>(null) }

    val currentPitch = (profile?.voicePitch ?: 1.0).toFloat().coerceIn(0.5f, 2.0f)
    val currentRate = (profile?.voiceRate ?: 1.0).toFloat().coerceIn(0.5f, 2.0f)
    val currentPreset = VoicePreset.fromRaw(profile?.voicePreset)
    val autoSpeak = profile?.autoSpeak ?: true

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            attachedImage = bitmap
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            cameraLauncher.launch(null)
        } else {
            viewModel.notify("Kamera izni verilmedi. Galeri seçiciyi kullanabilirsiniz.")
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val bmp = SystemUtils.decodeScaledBitmap(context, uri, 1024)
            if (bmp != null) {
                attachedImage = bmp
            } else {
                viewModel.notify("Görsel okunamadı.")
            }
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val spoken = result.data
            ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull()
        if (!spoken.isNullOrBlank()) {
            inputText = spoken
            viewModel.sendLiveTurn(spoken, attachedImage) { reply ->
                if (autoSpeak) voiceController.speak(reply, currentPitch, currentRate)
            }
            attachedImage = null
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            try {
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.forLanguageTag("tr-TR").toLanguageTag())
                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Lumo ile Türkçe konuşun...")
                }
                speechLauncher.launch(intent)
            } catch (_: Exception) {
                viewModel.notify("Bu cihazda ses tanıma servisi bulunamadı.")
            }
        } else {
            viewModel.notify("Mikrofon izni reddedildi.")
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            LedStatusDot(
                                color = if (isSpeaking) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                                pulsing = true,
                            )
                            Text(
                                text = if (isSpeaking) "Lumo konuşuyor..." else "Lumo Canlı Ses & Görü",
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                        if (isSpeaking) {
                            IconButton(
                                onClick = { voiceController.stop() },
                                modifier = Modifier.testTag("stop_tts_button"),
                            ) {
                                Icon(
                                    Icons.Filled.Stop,
                                    contentDescription = "Sesi durdur",
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = {
                                val hasMic = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasMic) {
                                    try {
                                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
                                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Lumo ile konuşun...")
                                        }
                                        speechLauncher.launch(intent)
                                    } catch (_: Exception) {
                                        viewModel.notify("Ses tanıma servisi kullanılamıyor.")
                                    }
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("live_mic_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                        ) {
                            Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Konuş")
                        }
                        OutlinedButton(
                            onClick = {
                                val hasCam = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasCam) {
                                    cameraLauncher.launch(null)
                                } else {
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("live_camera_button"),
                        ) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Kamera")
                        }
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("live_screen_photo_button"),
                        ) {
                            Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Ekran")
                        }
                    }

                    if (attachedImage != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(12.dp))
                        ) {
                            Image(
                                bitmap = attachedImage!!.asImageBitmap(),
                                contentDescription = "Analiz için seçilen görüntü",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.background.copy(alpha = 0.72f),
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp),
                            ) {
                                IconButton(
                                    onClick = { attachedImage = null },
                                    modifier = Modifier.testTag("remove_attached_image"),
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = "Görseli kaldır")
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            placeholder = { Text("Mesaj veya görüntü sorusu yazın...") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("live_prompt_input"),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            ),
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            IconButton(
                                onClick = {
                                    val bmp = attachedImage
                                    val text = inputText
                                    inputText = ""
                                    attachedImage = null
                                    viewModel.sendLiveTurn(text, bmp) { reply ->
                                        if (autoSpeak) voiceController.speak(reply, currentPitch, currentRate)
                                    }
                                },
                                enabled = liveAiState !is UiState.Loading && liveAiState !is UiState.Streaming,
                                modifier = Modifier.testTag("live_send_button"),
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Gönder",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Voice Modulator Card
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SectionHeader(
                        title = "Lumo Ses Değiştirici",
                        tag = currentPreset.labelTr,
                        accent = MaterialTheme.colorScheme.secondary,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        VoicePreset.entries.forEach { preset ->
                            FilterChip(
                                selected = currentPreset == preset,
                                onClick = {
                                    viewModel.updateProfile(
                                        voicePreset = preset,
                                        voicePitch = preset.pitch.toDouble(),
                                        voiceRate = preset.rate.toDouble(),
                                    )
                                    voiceController.speak(
                                        "Merhaba, ben ${preset.labelTr} ses profili ile Lumo.",
                                        preset.pitch,
                                        preset.rate,
                                    )
                                },
                                label = { Text(preset.labelTr) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.secondary,
                                ),
                                modifier = Modifier.testTag("voice_preset_${preset.name.lowercase()}"),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Ses Tonu (Pitch): ${String.format(Locale.US, "%.2f", currentPitch)}", style = MaterialTheme.typography.labelSmall)
                        Text("Hız: ${String.format(Locale.US, "%.2f", currentRate)}x", style = MaterialTheme.typography.labelSmall)
                    }
                    Slider(
                        value = currentPitch,
                        onValueChange = { viewModel.updateProfile(voicePitch = it.toDouble()) },
                        valueRange = 0.5f..2.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.secondary,
                            activeTrackColor = MaterialTheme.colorScheme.secondary,
                        ),
                    )
                    Slider(
                        value = currentRate,
                        onValueChange = { viewModel.updateProfile(voiceRate = it.toDouble()) },
                        valueRange = 0.5f..2.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                        ),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text("Otomatik Sesli Yanıt", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = autoSpeak,
                                onCheckedChange = { viewModel.updateProfile(autoSpeak = it) },
                                modifier = Modifier.testTag("auto_speak_switch"),
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                voiceController.speak(
                                    "Proton antigravity canlı ses modülü aktif. Nasıl yardımcı olabilirim?",
                                    currentPitch,
                                    currentRate,
                                )
                            },
                            modifier = Modifier.testTag("test_voice_button"),
                        ) {
                            Icon(Icons.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sesi Dene")
                        }
                    }
                }
            }
        }

        if (liveAiState is UiState.Streaming) {
            item {
                LiveBubble(
                    message = LiveMessage("streaming", false, (liveAiState as UiState.Streaming).text),
                    onSpeak = {},
                )
            }
        } else if (liveAiState is UiState.Error) {
            item {
                Text(
                    text = (liveAiState as UiState.Error).message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }

        items(messages.reversed(), key = { it.id }) { msg ->
            LiveBubble(
                message = msg,
                onSpeak = { voiceController.speak(msg.text, currentPitch, currentRate) },
            )
        }
    }
}

@Composable
private fun LiveBubble(
    message: LiveMessage,
    onSpeak: () -> Unit,
) {
    val containerColor = if (message.fromUser) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val borderColor = if (message.fromUser) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
    } else {
        MaterialTheme.colorScheme.outline
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.fromUser) Arrangement.End else Arrangement.Start,
    ) {
        Surface(
            color = containerColor,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.fillMaxWidth(0.92f),
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (message.fromUser) {
                            if (message.hasImage) "Sen • Görsel eklendi" else "Sen"
                        } else {
                            "Lumo Canlı"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (message.fromUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                    )
                    if (!message.fromUser) {
                        IconButton(
                            onClick = onSpeak,
                            modifier = Modifier.testTag("speak_bubble_button"),
                        ) {
                            Icon(
                                Icons.Filled.VolumeUp,
                                contentDescription = "Yanıtı sesli oku",
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}
