package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.SystemUtils
import com.example.core.VoiceController
import com.example.data.SUPPORTED_CODE_LANGUAGES
import com.example.data.SnippetKind
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.WorkspaceViewModel
import com.example.ui.components.CodeOutputBlock
import com.example.ui.components.FullscreenPreviewDialog
import com.example.ui.components.HardwareTileCard
import com.example.ui.components.LedStatusDot
import com.example.ui.components.SectionHeader

@Composable
fun LumoAgentScreen(
    viewModel: WorkspaceViewModel,
    voiceController: VoiceController,
    profile: UserProfile?,
    onNavigateTab: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val agentState by viewModel.agentState.collectAsState()
    val lastLanguage by viewModel.lastAgentLanguage.collectAsState()
    val lastPrompt by viewModel.lastAgentPrompt.collectAsState()

    var selectedLanguage by remember { mutableStateOf(lastLanguage) }
    var promptInput by remember { mutableStateOf(lastPrompt) }
    var previewCode by remember { mutableStateOf<String?>(null) }

    val activeOutput = when (val st = agentState) {
        is UiState.Streaming -> st.text
        is UiState.Success -> st.data
        else -> ""
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null && activeOutput.isNotBlank()) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(SystemUtils.extractCodeBlock(activeOutput).toByteArray(Charsets.UTF_8))
                }
                viewModel.notify("Dosya başarıyla dışa aktarıldı.")
            } catch (e: Exception) {
                viewModel.notify("Dosya yazılamadı: ${e.localizedMessage}")
            }
        }
    }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_node_router_hero)
    } else {
        null
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 7.5f)
                    .clip(RoundedCornerShape(18.dp))
            ) {
                AsyncImage(
                    model = R.drawable.img_node_router_hero,
                    contentDescription = "Proton antigravity ajan düğümü",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.background.copy(alpha = 0.92f),
                                    MaterialTheme.colorScheme.background.copy(alpha = 0.45f),
                                    Color.Transparent,
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        LedStatusDot(color = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "LUMO ANTIGRAVITY AJANI",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Text(
                        text = "Kod Üret, Önizle,\nUzak Düğüme Gönder",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "HTML • CSS • JS • C/C++/C# • Python • Java • Node • Rust",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
        }

        // 2x2 Switch Module Grid echoing the attached matte-black router
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HardwareTileCard(
                        title = "Canlı Stüdyo",
                        subtitle = "Kamera, mikrofon & ses değiştirici",
                        icon = Icons.Filled.VolumeUp,
                        accentColor = MaterialTheme.colorScheme.primary,
                        onClick = { onNavigateTab(1) },
                        modifier = Modifier.weight(1f),
                        testTag = "tile_open_live",
                    )
                    HardwareTileCard(
                        title = "Sunucu & Router",
                        subtitle = "Nginx, Docker, FastAPI, WireGuard",
                        icon = Icons.Filled.Router,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        onClick = { onNavigateTab(2) },
                        modifier = Modifier.weight(1f),
                        testTag = "tile_open_infra",
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HardwareTileCard(
                        title = "Google Colab",
                        subtitle = "Uzak GPU/CPU notebook başlat",
                        icon = Icons.Filled.CloudUpload,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        onClick = { SystemUtils.openExternalUrl(context, SystemUtils.COLAB_URL) },
                        modifier = Modifier.weight(1f),
                        testTag = "tile_open_colab",
                    )
                    HardwareTileCard(
                        title = "Kod Arşivi",
                        subtitle = "Buluta kayıtlı projeleri yönet",
                        icon = Icons.Filled.Code,
                        accentColor = MaterialTheme.colorScheme.tertiary,
                        onClick = { onNavigateTab(3) },
                        modifier = Modifier.weight(1f),
                        testTag = "tile_open_archive",
                    )
                }
            }
        }

        item {
            SectionHeader(
                title = "Hedef Dil Seçimi",
                tag = selectedLanguage.uppercase(),
                accent = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SUPPORTED_CODE_LANGUAGES.forEach { lang ->
                    FilterChip(
                        selected = selectedLanguage == lang,
                        onClick = { selectedLanguage = lang },
                        label = { Text(lang, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary,
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedLanguage == lang,
                            borderColor = MaterialTheme.colorScheme.outline,
                            selectedBorderColor = MaterialTheme.colorScheme.primary,
                        ),
                        modifier = Modifier.testTag("lang_chip_${lang.lowercase()}"),
                    )
                }
            }
        }

        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedTextField(
                        value = promptInput,
                        onValueChange = { promptInput = it },
                        label = { Text("Lumo'ya görev ver ($selectedLanguage)") },
                        placeholder = {
                            Text("Örn: Karanlık temalı canlı saat ve sistem paneli HTML/CSS/JS kodu yaz...")
                        },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("agent_prompt_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        ),
                        shape = RoundedCornerShape(12.dp),
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        QuickPromptPill("Dashboard HTML") {
                            selectedLanguage = "HTML"
                            promptInput = "Mat siyah, yeşil LED durum göstergeli modern bir sunucu izleme paneli (tek dosya HTML/CSS/JS) oluştur."
                        }
                        QuickPromptPill("FastAPI Server") {
                            selectedLanguage = "Python"
                            promptInput = "JWT doğrulamalı ve sağlık kontrol uç noktalı (/health) güvenli bir Python FastAPI mikro sunucu yaz."
                        }
                        QuickPromptPill("Rust HTTP API") {
                            selectedLanguage = "Rust"
                            promptInput = "Axum ile eşzamanlı, yüksek performanslı JSON REST API sunucusu oluştur."
                        }
                        QuickPromptPill("Node WebSocket") {
                            selectedLanguage = "Node.js"
                            promptInput = "Gerçek zamanlı terminal/durum yayını yapan Node.js WebSocket sunucusu oluştur."
                        }
                    }

                    Button(
                        onClick = { viewModel.generateCode(selectedLanguage, promptInput) },
                        enabled = agentState !is UiState.Loading && agentState !is UiState.Streaming,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("generate_code_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        if (agentState is UiState.Loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Lumo düşünüyor...")
                        } else {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Kodu Üret", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        if (agentState is UiState.Error) {
            item {
                val msg = (agentState as UiState.Error).message
                Surface(
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
        }

        item {
            AnimatedVisibility(visible = activeOutput.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CodeOutputBlock(
                        title = if (agentState is UiState.Streaming) "Üretiliyor..." else "Lumo Çıktısı",
                        language = selectedLanguage,
                        content = activeOutput,
                        isStreaming = agentState is UiState.Streaming,
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { previewCode = activeOutput },
                            modifier = Modifier.testTag("preview_code_button"),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                        ) {
                            Icon(Icons.Filled.OpenInFull, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Ekran Önizle")
                        }
                        OutlinedButton(
                            onClick = {
                                SystemUtils.copyToClipboard(context, "Lumo Kodu", SystemUtils.extractCodeBlock(activeOutput))
                            },
                            modifier = Modifier.testTag("copy_code_button"),
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Kopyala")
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.saveSnippet(
                                    title = promptInput.take(40).ifBlank { "$selectedLanguage Kodu" },
                                    language = selectedLanguage,
                                    kind = SnippetKind.CODE,
                                    prompt = promptInput,
                                    code = activeOutput,
                                )
                            },
                            modifier = Modifier.testTag("save_code_button"),
                        ) {
                            Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Kaydet")
                        }
                        OutlinedButton(
                            onClick = {
                                val ext = SystemUtils.fileExtensionFor(selectedLanguage)
                                exportLauncher.launch("lumo_code.$ext")
                            },
                            modifier = Modifier.testTag("export_code_button"),
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Dışa Aktar")
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.generateColabNotebookCell(selectedLanguage, activeOutput)
                                onNavigateTab(2)
                            },
                            modifier = Modifier.testTag("send_to_colab_button"),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary),
                        ) {
                            Icon(
                                Icons.Filled.CloudUpload,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Colab Hücresi")
                        }
                        OutlinedButton(
                            onClick = {
                                val pitch = (profile?.voicePitch ?: 1.0).toFloat()
                                val rate = (profile?.voiceRate ?: 1.0).toFloat()
                                voiceController.speak(activeOutput, pitch, rate)
                            },
                            modifier = Modifier.testTag("speak_code_button"),
                        ) {
                            Icon(Icons.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sesli Oku")
                        }
                    }
                }
            }
        }
    }

    if (previewCode != null) {
        FullscreenPreviewDialog(
            title = "$selectedLanguage Önizleme",
            language = selectedLanguage,
            code = previewCode.orEmpty(),
            onDismiss = { previewCode = null },
        )
    }
}

@Composable
private fun QuickPromptPill(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
        )
    }
}
