package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import com.example.core.SystemUtils
import com.example.core.signOutFromGoogle
import com.example.data.CustomServiceSetting
import com.example.data.ServiceCategory
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.WorkspaceViewModel
import com.example.ui.components.LedStatusDot
import com.example.ui.components.SectionHeader
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@Composable
fun SettingsScreen(
    viewModel: WorkspaceViewModel,
    profile: UserProfile?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val user = Firebase.auth.currentUser
    val servicesState by viewModel.servicesState.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.updateProfile(lockScreenReady = true)
            SystemUtils.showLockScreenStatusNotification(
                context,
                "Proton antigravity • Lumo Hazır",
                "Kilit ekranı durum bildirimi aktif edildi."
            )
            viewModel.notify("Kilit ekranı bildirimi gönderildi.")
        } else {
            viewModel.notify("Bildirim izni verilmedi.")
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Connected Accounts & Services
        item {
            SectionHeader(
                title = "Bağlanacak Uygulamalar ve Hesaplar",
                tag = "HİZMETLER",
                accent = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(8.dp))
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                LedStatusDot(color = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = user?.displayName ?: "Google Hesabı",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                            }
                            Text(
                                text = user?.email ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        OutlinedButton(
                            onClick = { signOutFromGoogle(credentialManager, scope) },
                            modifier = Modifier.testTag("sign_out_button"),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Çıkış")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Google Colab Kurulumu Hazır", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Süper bilgisayar notebook bağlantısı",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = profile?.colabReady ?: false,
                            onCheckedChange = { viewModel.updateProfile(colabReady = it) },
                            modifier = Modifier.testTag("colab_ready_switch"),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Proton Hesabı Kontrol Listesi", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Resmi portal harici tarayıcıda açılır; uygulama şifre toplamaz.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = profile?.protonChecklistDone ?: false,
                            onCheckedChange = { viewModel.updateProfile(protonChecklistDone = it) },
                            modifier = Modifier.testTag("proton_checklist_switch"),
                        )
                    }

                    OutlinedButton(
                        onClick = { SystemUtils.openExternalUrl(context, SystemUtils.PROTON_ACCOUNT_URL) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Filled.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Proton Web Portalını Aç")
                    }
                }
            }
        }

        // Activities, Files & Lock-screen Voice Readiness
        item {
            SectionHeader(
                title = "Etkinlikler, Dosya & Kilit Ekranı",
                tag = "SES & İZİN",
                accent = MaterialTheme.colorScheme.secondary,
            )
            Spacer(Modifier.height(8.dp))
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
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    Icons.Filled.LockClock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text("Kilit Ekranı Durum Bildirimi", style = MaterialTheme.typography.bodyMedium)
                            }
                            Text(
                                "Lumo ses ve ajan hazır durumunu kilit ekranında göster.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = profile?.lockScreenReady ?: false,
                            onCheckedChange = { enabled ->
                                if (enabled) {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.POST_NOTIFICATIONS
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            viewModel.updateProfile(lockScreenReady = true)
                                            SystemUtils.showLockScreenStatusNotification(
                                                context,
                                                "Proton antigravity • Lumo Hazır",
                                                "Kilit ekranı durum bildirimi aktif."
                                            )
                                        } else {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    } else {
                                        viewModel.updateProfile(lockScreenReady = true)
                                        SystemUtils.showLockScreenStatusNotification(
                                            context,
                                            "Proton antigravity • Lumo Hazır",
                                            "Kilit ekranı durum bildirimi aktif."
                                        )
                                    }
                                } else {
                                    viewModel.updateProfile(lockScreenReady = false)
                                }
                            },
                            modifier = Modifier.testTag("lock_screen_switch"),
                        )
                    }

                    Text(
                        text = "Dosya erişimi: Geniş depolama izni yerine Android'in sıfır-izinli Dosya Seçicisi (SAF) ve Fotoğraf Seçicisi kullanılır.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Compliant Android System Settings Shortcuts
        item {
            SectionHeader(
                title = "Cihaz Ayarları Kısayolları",
                tag = "GÜVENLİ INTENT",
                accent = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(8.dp))
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    SettingsShortcutRow(Icons.Filled.BrightnessMedium, "Ekran Ayarları") {
                        SystemUtils.openSystemSettings(context, Settings.ACTION_DISPLAY_SETTINGS)
                    }
                    SettingsShortcutRow(Icons.Filled.VolumeUp, "Ses ve Medya Ayarları") {
                        SystemUtils.openSystemSettings(context, Settings.ACTION_SOUND_SETTINGS)
                    }
                    SettingsShortcutRow(Icons.Filled.Wifi, "Wi-Fi ve Ağ Ayarları") {
                        SystemUtils.openSystemSettings(context, Settings.ACTION_WIFI_SETTINGS)
                    }
                    SettingsShortcutRow(Icons.Filled.AccessibilityNew, "Erişilebilirlik Ayarları") {
                        SystemUtils.openSystemSettings(context, Settings.ACTION_ACCESSIBILITY_SETTINGS)
                    }
                    SettingsShortcutRow(Icons.Filled.Notifications, "Uygulama Bildirimleri") {
                        SystemUtils.openSystemSettings(context, Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    }
                    SettingsShortcutRow(Icons.Filled.Info, "Cihaz Hakkında") {
                        SystemUtils.openSystemSettings(context, Settings.ACTION_DEVICE_INFO_SETTINGS)
                    }
                    SettingsShortcutRow(Icons.Filled.Settings, "Tüm Android Ayarları") {
                        SystemUtils.openSystemSettings(context, Settings.ACTION_SETTINGS)
                    }
                }
            }
        }

        // Server, Router & Other Settings (User-managed Firestore Hub)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Server, Router ve Diğer Ayarlar",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Button(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.testTag("add_custom_setting_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Ekle")
                }
            }
        }

        when (val st = servicesState) {
            is UiState.Success -> {
                if (st.data.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        ) {
                            Text(
                                text = "Buraya kendi sunucu, sanal router, etkinlik, hizmet ve sertifika ayarlarınızı ekleyip tek yerden yönetebilirsiniz.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    }
                } else {
                    items(st.data, key = { it.id }) { svc ->
                        CustomServiceCard(
                            service = svc,
                            onToggle = { viewModel.toggleService(svc.id, it) },
                            onDelete = { viewModel.deleteService(svc.id) },
                        )
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Text(
                        text = st.message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            else -> Unit
        }

        // License, Compliance & Independent Notice
        item {
            SectionHeader(
                title = "Lisans ve Uyumluluk",
                tag = "APACHE 2.0",
                accent = MaterialTheme.colorScheme.tertiary,
            )
            Spacer(Modifier.height(8.dp))
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            Icons.Filled.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Google Açık Kaynak Lisansı (Apache 2.0)",
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }
                    Text(
                        text = "Bu uygulama Google Jetpack, Material 3 ve Firebase altyapısı üzerine Apache 2.0 lisansı ile geliştirilmiştir. Google Play Creator Program kuralları gereği Erişilebilirlik Servisi, Cihaz Yöneticisi, Sistem Ayarı Yazma ve Sistem Üst Katmanı izinleri eklenmemiş; yerlerine güvenli uygulama içi önizleme ekranı ve Android Ayarlar kısayolları kullanılmıştır.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Bağımsız istemci uygulamasıdır; Proton AG veya Google tarafından resmi olarak onaylanmamış veya sertifikalandırılmamıştır.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AddCustomSettingDialog(
            onDismiss = { showAddDialog = false },
            onSave = { name, cat, endpoint, notes ->
                viewModel.saveService(name, cat, endpoint, notes)
                showAddDialog = false
            },
        )
    }
}

@Composable
private fun SettingsShortcutRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = "Aç",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.secondary,
        )
    }
}

@Composable
private fun CustomServiceCard(
    service: CustomServiceSetting,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LedStatusDot(
                color = if (service.enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                pulsing = service.enabled,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(service.name, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = ServiceCategory.fromRaw(service.category).labelTr +
                        if (service.endpointOrValue.isNotBlank()) " • ${service.endpointOrValue}" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
                if (service.notes.isNotBlank()) {
                    Text(
                        text = service.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Switch(
                checked = service.enabled,
                onCheckedChange = onToggle,
                modifier = Modifier.testTag("service_toggle_${service.id}"),
            )
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("service_delete_${service.id}"),
            ) {
                Icon(
                    Icons.Filled.DeleteOutline,
                    contentDescription = "Ayarı sil",
                    tint = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun AddCustomSettingDialog(
    onDismiss: () -> Unit,
    onSave: (String, ServiceCategory, String, String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var endpoint by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(ServiceCategory.SERVER) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Yeni Ayar / Hizmet Ekle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ServiceCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.labelTr) },
                        )
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Ad") },
                    singleLine = true,
                    modifier = Modifier.testTag("new_service_name_input"),
                )
                OutlinedTextField(
                    value = endpoint,
                    onValueChange = { endpoint = it },
                    label = { Text("Adres / Port / Değer") },
                    singleLine = true,
                    modifier = Modifier.testTag("new_service_endpoint_input"),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Not") },
                    maxLines = 3,
                    modifier = Modifier.testTag("new_service_notes_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onSave(name, selectedCategory, endpoint, notes) },
                modifier = Modifier.testTag("confirm_add_service_button"),
            ) {
                Text("Kaydet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal")
            }
        },
    )
}
