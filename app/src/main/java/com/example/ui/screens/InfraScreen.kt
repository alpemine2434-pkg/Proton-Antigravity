package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Security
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.SystemUtils
import com.example.data.SUPPORTED_INFRA_TARGETS
import com.example.data.SnippetKind
import com.example.data.UiState
import com.example.ui.WorkspaceViewModel
import com.example.ui.components.CodeOutputBlock
import com.example.ui.components.LedStatusDot
import com.example.ui.components.SectionHeader
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun InfraScreen(
    viewModel: WorkspaceViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val infraState by viewModel.infraState.collectAsState()
    val lastTarget by viewModel.lastInfraTarget.collectAsState()
    val lastPrompt by viewModel.lastInfraPrompt.collectAsState()

    var selectedTarget by remember { mutableStateOf(lastTarget) }
    var reqInput by remember { mutableStateOf(lastPrompt) }
    var certDomain by remember { mutableStateOf("localhost") }

    val activeOutput = when (val st = infraState) {
        is UiState.Streaming -> st.text
        is UiState.Success -> st.data
        else -> ""
    }

    val openSslCommand = remember(certDomain) {
        val safeDomain = certDomain.trim().replace(Regex("[^a-zA-Z0-9.\\-]"), "").ifEmpty { "localhost" }
        """
        # Yerel geliştirme için self-signed TLS sertifikası (OpenSSL)
        openssl req -x509 -newkey rsa:4096 -sha256 -days 365 -nodes \
          -keyout server.key -out server.crt \
          -subj "/CN=$safeDomain" \
          -addext "subjectAltName=DNS:$safeDomain,IP:127.0.0.1"

        # Alternatif: yerel güvenilir kök sertifika için mkcert
        mkcert -install && mkcert $safeDomain 127.0.0.1
        """.trimIndent()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Remote Compute & Account Bridges
        item {
            SectionHeader(
                title = "Uzak Süper Bilgisayar & Bağlantılar",
                tag = "NODE",
                accent = MaterialTheme.colorScheme.secondary,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                Icons.Filled.Cloud,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text("Google Colab", style = MaterialTheme.typography.titleSmall)
                        }
                        Text(
                            "Python, Rust, C++ ve GPU hücrelerini uzak ortamda çalıştır.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = { SystemUtils.openExternalUrl(context, SystemUtils.COLAB_URL) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("infra_open_colab_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary,
                            ),
                        ) {
                            Icon(Icons.Filled.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Colab Aç")
                        }
                    }
                }

                Surface(
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                Icons.Filled.Security,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text("Proton Portal", style = MaterialTheme.typography.titleSmall)
                        }
                        Text(
                            "Dış tarayıcıda resmi Proton hesabına güvenle eriş (şifre istenmez).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedButton(
                            onClick = { SystemUtils.openExternalUrl(context, SystemUtils.PROTON_ACCOUNT_URL) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("infra_open_proton_button"),
                        ) {
                            Icon(Icons.Filled.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Portal Aç")
                        }
                    }
                }
            }
        }

        // Server / Virtual Router Config Generator
        item {
            SectionHeader(
                title = "Sunucu & Sanal Router Oluşturucu",
                tag = "AI CONFIG",
                accent = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SUPPORTED_INFRA_TARGETS.forEach { target ->
                    FilterChip(
                        selected = selectedTarget == target,
                        onClick = { selectedTarget = target },
                        label = { Text(target, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary,
                        ),
                        modifier = Modifier.testTag("infra_chip_${target.lowercase().replace(" ", "_")}"),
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
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = reqInput,
                        onValueChange = { reqInput = it },
                        label = { Text("$selectedTarget yapılandırma detayı") },
                        placeholder = { Text("Örn: Port 8443 TLS reverse proxy, /api -> 8080, rate limiting...") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("infra_prompt_input"),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        ),
                    )
                    Button(
                        onClick = { viewModel.generateInfraConfig(selectedTarget, reqInput) },
                        enabled = infraState !is UiState.Loading && infraState !is UiState.Streaming,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("generate_infra_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        if (infraState is UiState.Loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Oluşturuluyor...")
                        } else {
                            Icon(Icons.Filled.Router, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Yapılandırma Üret")
                        }
                    }
                }
            }
        }

        if (infraState is UiState.Error) {
            item {
                Text(
                    text = (infraState as UiState.Error).message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        item {
            AnimatedVisibility(visible = activeOutput.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CodeOutputBlock(
                        title = selectedTarget,
                        language = if (selectedTarget.contains("YAML", true) || selectedTarget.contains("Docker", true)) "YAML" else "Config",
                        content = activeOutput,
                        isStreaming = infraState is UiState.Streaming,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                SystemUtils.copyToClipboard(context, selectedTarget, SystemUtils.extractCodeBlock(activeOutput))
                            },
                            modifier = Modifier.testTag("copy_infra_button"),
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Kopyala")
                        }
                        OutlinedButton(
                            onClick = {
                                val kind = if (selectedTarget.contains("Router", true) || selectedTarget.contains("WireGuard", true) || selectedTarget.contains("Nginx", true)) {
                                    SnippetKind.ROUTER
                                } else {
                                    SnippetKind.SERVER
                                }
                                viewModel.saveSnippet(
                                    title = "$selectedTarget Yapılandırma",
                                    language = selectedTarget,
                                    kind = kind,
                                    prompt = reqInput,
                                    code = activeOutput,
                                )
                            },
                            modifier = Modifier.testTag("save_infra_button"),
                        ) {
                            Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Arşive Kaydet")
                        }
                    }
                }
            }
        }

        // Certificate Protocol Section
        item {
            SectionHeader(
                title = "Protokol ve Sertifika Çözümü",
                tag = "TLS / AUTH",
                accent = MaterialTheme.colorScheme.tertiary,
            )
            Spacer(modifier = Modifier.height(8.dp))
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
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LedStatusDot(color = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Uygulama İçi Google Sertifikası Hazır",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Text(
                        text = "Bu uygulama için gerekli Google SHA-1 / SHA-256 imzalama ve Firebase App Check doğrulaması otomatik yapılandırıldı. Resmi Proton AG veya Google özel kök sertifikaları yalnızca ilgili kuruluşlardan alınabilir; sahte sertifika üretilmez. Kendi yerel sunucunuz veya sanal yönlendiriciniz için aşağıdaki meşru TLS komutlarını kullanabilirsiniz:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    OutlinedTextField(
                        value = certDomain,
                        onValueChange = { certDomain = it },
                        label = { Text("Yerel Alan Adı / Host") },
                        leadingIcon = { Icon(Icons.Filled.Dns, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cert_domain_input"),
                        shape = RoundedCornerShape(10.dp),
                    )

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    ) {
                        Text(
                            text = openSslCommand,
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(12.dp),
                        )
                    }

                    OutlinedButton(
                        onClick = { SystemUtils.copyToClipboard(context, "OpenSSL Komutu", openSslCommand) },
                        modifier = Modifier.testTag("copy_cert_cmd_button"),
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Sertifika Komutunu Kopyala")
                    }
                }
            }
        }
    }
}
