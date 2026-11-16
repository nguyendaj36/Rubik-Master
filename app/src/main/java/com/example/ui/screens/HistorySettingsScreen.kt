package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.data.auth.AuthManager
import com.example.data.local.LocalPrefsState
import com.example.data.model.SavedCube
import com.example.domain.model.CubeColorPalette
import com.example.domain.model.PuzzleCatalog
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AccentThemePreset
import com.google.firebase.auth.FirebaseUser
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    savedCubes: List<SavedCube>,
    onOpenCube: (SavedCube) -> Unit,
    onToggleFavorite: (SavedCube) -> Unit,
    onRenameCube: (SavedCube, String) -> Unit,
    onDeleteCube: (String) -> Unit,
    onBack: () -> Unit
) {
    val s = LocalAppStrings.current
    var search by remember { mutableStateOf("") }
    var favoritesOnly by remember { mutableStateOf(false) }
    var renamingCube by remember { mutableStateOf<SavedCube?>(null) }

    val filtered = remember(savedCubes, search, favoritesOnly) {
        savedCubes.filter { c ->
            val okFav = !favoritesOnly || c.isFavorite
            val okQ = search.isBlank() ||
                c.name.contains(search, ignoreCase = true) ||
                c.puzzleId.contains(search, ignoreCase = true)
            okFav && okQ
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(s.t("Lịch sử Rubik đã lưu", "Saved Cubes History"), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("history_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = s.back)
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text(s.t("Tìm cấu hình đã lưu...", "Search saved cubes...")) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = favoritesOnly,
                    onClick = { favoritesOnly = !favoritesOnly },
                    label = { Text(s.t("Yêu thích", "Favorites")) },
                    leadingIcon = { Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
            }

            Spacer(Modifier.height(10.dp))

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            Icons.Default.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(s.t("Chưa có cấu hình Rubik nào được lưu.", "No saved cube states yet."), style = MaterialTheme.typography.titleMedium)
                        Text(
                            s.t(
                                "Sau khi giải xong một khối Rubik, nhấn biểu tượng Lưu trên thanh tiêu đề để lưu lại.",
                                "After solving a cube, tap the Save icon in the top bar to keep it here."
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { cube ->
                        val pName = PuzzleCatalog.findById(cube.puzzleId).name
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(cube.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Row {
                                        IconButton(onClick = { onToggleFavorite(cube) }) {
                                            Icon(
                                                imageVector = if (cube.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                                                contentDescription = s.t("Yêu thích", "Favorite"),
                                                tint = if (cube.isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { renamingCube = cube }) {
                                            Icon(Icons.Default.Edit, contentDescription = s.rename)
                                        }
                                        IconButton(onClick = { onDeleteCube(cube.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = s.delete, tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                                Text(
                                    text = s.t(
                                        "$pName · ${cube.moveCount} bước (${cube.metric}) · Nguồn: ${cube.source}",
                                        "$pName · ${cube.moveCount} moves (${cube.metric}) · Source: ${cube.source}"
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = { onOpenCube(cube) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(s.t("Mở lại mô hình 3D & Lời giải", "Reopen 3D Model & Solution"))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (renamingCube != null) {
        val target = renamingCube!!
        var newName by remember { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renamingCube = null },
            title = { Text(s.t("Đổi tên Rubik", "Rename Saved Cube")) },
            text = {
                OutlinedTextField(value = newName, onValueChange = { newName = it }, singleLine = true)
            },
            confirmButton = {
                Button(onClick = {
                    onRenameCube(target, newName)
                    renamingCube = null
                }) { Text(s.save) }
            },
            dismissButton = {
                TextButton(onClick = { renamingCube = null }) { Text(s.cancel) }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    user: FirebaseUser?,
    prefs: LocalPrefsState,
    savedCubesCount: Int = 0,
    solveRecordsCount: Int = 0,
    onUpdateLanguage: (String) -> Unit,
    onUpdateTheme: (String) -> Unit,
    onUpdateAccentTheme: (String) -> Unit,
    onUpdatePalette: (CubeColorPalette) -> Unit,
    onSavePreferences: (inspectionSec: Int, metric: String, syncEnabled: Boolean, targetMs: Long) -> Unit,
    onBuildBackupJson: () -> String,
    onImportBackupJson: (String) -> Unit,
    onSignedIn: () -> Unit,
    onSignedOut: () -> Unit,
    onExitGuestMode: () -> Unit,
    onNotify: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val s = LocalAppStrings.current

    var inspectionSec by remember(prefs.inspectionSeconds) { mutableIntStateOf(prefs.inspectionSeconds) }
    var metric by remember(prefs.preferredMetric) { mutableStateOf(prefs.preferredMetric) }
    var syncEnabled by remember(prefs.syncEnabled) { mutableStateOf(prefs.syncEnabled) }
    var targetTimeMs by remember(prefs.targetTimeMs) { mutableLongStateOf(prefs.targetTimeMs) }
    var showImportDialog by remember { mutableStateOf(false) }

    val activeAccent = AccentThemePreset.fromCode(prefs.accentTheme)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(s.t("Cài đặt", "Settings"), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = s.back)
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Account Information Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.testTag("settings_account_card")
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = if (user != null) Icons.Default.AccountCircle else Icons.Default.CloudOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = s.t("Thông tin tài khoản", "Account Information"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (user != null) {
                        val displayName = user.displayName?.takeIf { it.isNotBlank() } ?: s.t("Người chơi Rubik", "Rubik Player")
                        val initial = displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "R"

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = CircleShape,
                                modifier = Modifier.size(50.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = initial,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                if (!user.email.isNullOrBlank()) {
                                    Text(
                                        text = user.email ?: "",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Default.CloudDone, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = s.t("Tài khoản Google · Đồng bộ đám mây", "Google Account · Cloud Synced"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                            }
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = s.t("Mã người dùng: ${user.uid.take(10)}…", "User ID: ${user.uid.take(10)}…"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = s.t("$savedCubesCount khối · $solveRecordsCount lượt", "$savedCubesCount cubes · $solveRecordsCount solves"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                AuthManager.signOut(credentialManager, scope) {
                                    onSignedOut()
                                }
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.fillMaxWidth().testTag("sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(s.t("Đăng xuất", "Sign Out"))
                        }
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = s.t("Chế độ Khách (Dùng ngoại tuyến)", "Guest Mode (Offline)"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = s.t(
                                        "Đang lưu cục bộ trên thiết bị: $savedCubesCount khối Rubik đã lưu, $solveRecordsCount lượt bấm giờ.",
                                        "Saved locally on this device: $savedCubesCount saved cubes, $solveRecordsCount timed solves."
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Button(
                            onClick = {
                                AuthManager.onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onAuthSuccess = {
                                        onSignedIn()
                                        onNotify(
                                            s.t(
                                                "Đã đăng nhập Google và chuyển sang đồng bộ đám mây.",
                                                "Signed in with Google and switched to cloud sync."
                                            )
                                        )
                                    },
                                    onAuthError = { msg -> onNotify(msg) },
                                    onAuthCancelled = { }
                                )
                            },
                            modifier = Modifier.fillMaxWidth().testTag("guest_sign_in_button")
                        ) {
                            Icon(Icons.Default.VerifiedUser, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(s.t("Đăng nhập Google để đồng bộ đám mây", "Sign in with Google for Cloud Sync"))
                        }

                        TextButton(
                            onClick = onExitGuestMode,
                            modifier = Modifier.fillMaxWidth().testTag("exit_guest_mode_button")
                        ) {
                            Text(s.t("Quay lại màn hình chào", "Back to Welcome Screen"))
                        }
                    }
                }
            }

            // 2. Language Card (Vietnamese / English)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.testTag("settings_language_card")
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = s.t("Ngôn ngữ (Anh / Việt)", "Language (English / Vietnamese)"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = s.t(
                            "Chọn ngôn ngữ hiển thị cho toàn bộ giao diện ứng dụng.",
                            "Choose the display language for the entire application."
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        AppLanguage.entries.forEach { lang ->
                            val selected = prefs.language == lang.code
                            Surface(
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onUpdateLanguage(lang.code) }
                                    .testTag("language_${lang.code}_chip")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                ) {
                                    Column {
                                        Text(
                                            text = lang.nativeLabel,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = lang.shortBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Appearance & Theme Customization Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.testTag("settings_appearance_card")
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = s.t("Tùy chỉnh giao diện", "Appearance & Theme"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(s.t("Chế độ sáng / tối", "Theme Mode"), style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "dark" to s.t("Tối", "Dark"),
                            "light" to s.t("Sáng", "Light"),
                            "system" to s.t("Theo hệ thống", "System")
                        ).forEach { (mode, label) ->
                            FilterChip(
                                selected = prefs.themeMode == mode,
                                onClick = { onUpdateTheme(mode) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("theme_${mode}_chip")
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(s.t("Tông màu chủ đạo", "Accent Color"), style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = if (s.isEn) activeAccent.labelEn else activeAccent.labelVi,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AccentThemePreset.entries.forEach { preset ->
                            val selected = prefs.accentTheme == preset.code
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(preset.swatchColor)
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .clickable { onUpdateAccentTheme(preset.code) }
                                    .testTag("accent_${preset.code}_swatch")
                            ) {
                                if (selected) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = if (s.isEn) preset.labelEn else preset.labelVi,
                                        tint = Color.Black,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

                    Text(s.t("Bảng màu khối Rubik 3D", "3D Cube Sticker Palette"), style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            prefs.colorPalette.whiteHex,
                            prefs.colorPalette.yellowHex,
                            prefs.colorPalette.redHex,
                            prefs.colorPalette.orangeHex,
                            prefs.colorPalette.greenHex,
                            prefs.colorPalette.blueHex
                        ).forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(1.dp, Color.Black, CircleShape)
                            )
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilterChip(
                            selected = prefs.colorPalette == CubeColorPalette(),
                            onClick = { onUpdatePalette(CubeColorPalette()) },
                            label = { Text(s.t("Chuẩn WCA", "WCA Standard")) }
                        )
                        FilterChip(
                            selected = prefs.colorPalette.greenHex == 0xFF76FF03,
                            onClick = {
                                onUpdatePalette(
                                    CubeColorPalette(
                                        whiteHex = 0xFFFFFFFF,
                                        yellowHex = 0xFFFFEA00,
                                        redHex = 0xFFFF1744,
                                        orangeHex = 0xFFFF9100,
                                        greenHex = 0xFF76FF03,
                                        blueHex = 0xFF00B0FF
                                    )
                                )
                            },
                            label = { Text("Stickerless Neon") }
                        )
                        FilterChip(
                            selected = prefs.colorPalette.redHex == 0xFFB71C1C,
                            onClick = {
                                onUpdatePalette(
                                    CubeColorPalette(
                                        whiteHex = 0xFFF1F5F9,
                                        yellowHex = 0xFFFBC02D,
                                        redHex = 0xFFB71C1C,
                                        orangeHex = 0xFFE65100,
                                        greenHex = 0xFF1B5E20,
                                        blueHex = 0xFF0D47A1
                                    )
                                )
                            },
                            label = { Text(s.t("Độ tương phản cao", "High Contrast")) }
                        )
                    }
                }
            }

            // 4. Timer & Solver Preferences
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(s.t("Đồng hồ & Bộ giải", "Timer & Solver"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    Text(s.t("Thời gian quan sát WCA (Inspection):", "WCA Inspection Time:"), style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0, 8, 15).forEach { sec ->
                            FilterChip(
                                selected = inspectionSec == sec,
                                onClick = {
                                    inspectionSec = sec
                                    onSavePreferences(sec, metric, syncEnabled, targetTimeMs)
                                },
                                label = { Text(if (sec == 0) s.t("Tắt", "Off") else "${sec}s") }
                            )
                        }
                    }

                    Text(s.t("Hệ đếm bước ưu tiên:", "Preferred Turn Metric:"), style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("HTM", "QTM").forEach { m ->
                            FilterChip(
                                selected = metric == m,
                                onClick = {
                                    metric = m
                                    onSavePreferences(inspectionSec, m, syncEnabled, targetTimeMs)
                                },
                                label = { Text(m) }
                            )
                        }
                    }

                    Text(
                        s.t("Mục tiêu thời gian giải 3×3: ${targetTimeMs / 1000}s", "3×3 Solve Target Time: ${targetTimeMs / 1000}s"),
                        style = MaterialTheme.typography.labelLarge
                    )
                    Slider(
                        value = (targetTimeMs / 1000f),
                        onValueChange = { targetTimeMs = (it.roundToInt() * 1000L) },
                        onValueChangeFinished = {
                            onSavePreferences(inspectionSec, metric, syncEnabled, targetTimeMs)
                        },
                        valueRange = 8f..90f
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.t("Tự động đồng bộ Firestore", "Auto-sync with Firestore"), style = MaterialTheme.typography.bodyLarge)
                            if (user == null) {
                                Text(
                                    s.t(
                                        "Đăng nhập Google ở trên nếu muốn đồng bộ lên đám mây",
                                        "Sign in with Google above to enable cloud synchronization"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = syncEnabled && user != null,
                            enabled = user != null,
                            onCheckedChange = {
                                syncEnabled = it
                                onSavePreferences(inspectionSec, metric, it, targetTimeMs)
                            }
                        )
                    }
                }
            }

            // 5. JSON Export / Import Backup
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(s.t("Sao lưu & Khôi phục dữ liệu (JSON)", "Backup & Restore (JSON)"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                val json = onBuildBackupJson()
                                clipboard.setText(AnnotatedString(json))
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/json"
                                    putExtra(Intent.EXTRA_TEXT, json)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, s.t("Xuất bản sao lưu Rubik Master", "Export Rubik Master Backup")))
                                onNotify(s.t("Đã sao chép JSON vào khay nhớ tạm và mở chia sẻ.", "JSON copied to clipboard and share sheet opened."))
                            },
                            modifier = Modifier.weight(1f).testTag("export_backup_button")
                        ) {
                            Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.t("Xuất JSON", "Export JSON"))
                        }
                        OutlinedButton(
                            onClick = { showImportDialog = true },
                            modifier = Modifier.weight(1f).testTag("import_backup_button")
                        ) {
                            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.t("Nhập JSON", "Import JSON"))
                        }
                    }
                }
            }
        }
    }

    if (showImportDialog) {
        var jsonInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text(s.t("Khôi phục từ bản sao lưu JSON", "Restore from JSON Backup")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        s.t("Dán nội dung JSON đã xuất trước đó vào bên dưới:", "Paste previously exported JSON content below:"),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = jsonInput,
                        onValueChange = { jsonInput = it },
                        minLines = 4,
                        maxLines = 8,
                        placeholder = { Text("{\"version\": 1, ...}") }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onImportBackupJson(jsonInput)
                        showImportDialog = false
                    },
                    enabled = jsonInput.isNotBlank()
                ) { Text(s.t("Khôi phục", "Restore")) }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text(s.cancel) }
            }
        )
    }
}
