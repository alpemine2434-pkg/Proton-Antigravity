package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.SystemUtils
import com.example.data.CodeSnippet
import com.example.data.SnippetKind
import com.example.data.UiState
import com.example.ui.WorkspaceViewModel
import com.example.ui.components.FullscreenPreviewDialog
import com.example.ui.components.SectionHeader
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun ArchiveScreen(
    viewModel: WorkspaceViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val snippetsState by viewModel.snippetsState.collectAsState()

    var selectedKind by remember { mutableStateOf<SnippetKind?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var previewSnippet by remember { mutableStateOf<CodeSnippet?>(null) }

    // Zero-permission Storage Access Framework file import
    val importFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!text.isNullOrBlank()) {
                    val lastSegment = uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':') ?: "İçe Aktarılan Dosya"
                    val ext = lastSegment.substringAfterLast('.', "txt").uppercase()
                    viewModel.saveSnippet(
                        title = lastSegment.take(100),
                        language = ext.take(20),
                        kind = SnippetKind.CODE,
                        prompt = "Dosyadan içe aktarıldı",
                        code = text.take(29000),
                    )
                } else {
                    viewModel.notify("Seçilen dosya boş.")
                }
            } catch (e: Exception) {
                viewModel.notify("Dosya okunamadı: ${e.localizedMessage}")
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SectionHeader(
                    title = "Bulut Kod & Config Arşivi",
                    tag = "FIRESTORE",
                    accent = MaterialTheme.colorScheme.primary,
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Başlık veya dil ara...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("archive_search_input"),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    ),
                )
                OutlinedButton(
                    onClick = { importFileLauncher.launch(arrayOf("text/*", "application/json", "*/*")) },
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("import_file_button"),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Filled.UploadFile, contentDescription = "Dosya İçe Aktar", modifier = Modifier.size(18.dp))
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = selectedKind == null,
                    onClick = { selectedKind = null },
                    label = { Text("Tümü") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier.testTag("archive_filter_all"),
                )
                SnippetKind.entries.forEach { kind ->
                    FilterChip(
                        selected = selectedKind == kind,
                        onClick = { selectedKind = kind },
                        label = { Text(kind.labelTr) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary,
                        ),
                        modifier = Modifier.testTag("archive_filter_${kind.name.lowercase()}"),
                    )
                }
            }
        }

        when (val st = snippetsState) {
            is UiState.Loading -> {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(8.dp))
                        Text("Arşiv yükleniyor...", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(
                            text = st.message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }
            }
            is UiState.Success -> {
                val filtered = st.data.filter { item ->
                    val kindOk = selectedKind == null || item.kind == selectedKind?.name
                    val q = searchQuery.trim().lowercase()
                    val qOk = q.isEmpty() ||
                        item.title.lowercase().contains(q) ||
                        item.language.lowercase().contains(q) ||
                        item.code.lowercase().contains(q)
                    kindOk && qOk
                }

                if (filtered.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        ) {
                            Column(
                                modifier = Modifier.padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    Icons.Filled.FolderOpen,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp),
                                )
                                Text(
                                    text = "Henüz kayıtlı içerik yok",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = "Ajan sekmesinde kod üretip kaydedebilir veya sağ üstteki düğmeyle cihazdan güvenli dosya içe aktarabilirsiniz.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { snippet ->
                        ArchiveSnippetCard(
                            snippet = snippet,
                            onPreview = { previewSnippet = snippet },
                            onCopy = { SystemUtils.copyToClipboard(context, snippet.title, snippet.code) },
                            onDelete = { viewModel.deleteSnippet(snippet.id) },
                        )
                    }
                }
            }
            else -> Unit
        }
    }

    if (previewSnippet != null) {
        val snip = previewSnippet!!
        FullscreenPreviewDialog(
            title = snip.title,
            language = snip.language,
            code = snip.code,
            onDismiss = { previewSnippet = null },
        )
    }
}

@Composable
private fun ArchiveSnippetCard(
    snippet: CodeSnippet,
    onPreview: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = snippet.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = snippet.language,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "• ${SnippetKind.fromRaw(snippet.kind).labelTr}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
                Row {
                    IconButton(
                        onClick = onPreview,
                        modifier = Modifier.testTag("archive_preview_${snippet.id}"),
                    ) {
                        Icon(Icons.Filled.OpenInFull, contentDescription = "Önizle", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(
                        onClick = onCopy,
                        modifier = Modifier.testTag("archive_copy_${snippet.id}"),
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Kopyala")
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("archive_delete_${snippet.id}"),
                    ) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Sil", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(8.dp),
            ) {
                Text(
                    text = snippet.code.take(220),
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                )
            }
        }
    }
}
