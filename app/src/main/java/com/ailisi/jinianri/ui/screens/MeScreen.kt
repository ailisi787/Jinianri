package com.ailisi.jinianri.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.ailisi.jinianri.BuildConfig
import com.ailisi.jinianri.domain.AppUpdate
import com.ailisi.jinianri.domain.UpdateChecker
import com.ailisi.jinianri.domain.festivalCount
import com.ailisi.jinianri.ui.MainViewModel
import com.ailisi.jinianri.ui.components.CardSurface
import com.ailisi.jinianri.ui.components.ClayMark
import com.ailisi.jinianri.ui.components.GlassBackdrop
import com.ailisi.jinianri.ui.components.Kicker
import com.ailisi.jinianri.ui.components.Rule
import com.ailisi.jinianri.ui.components.ScreenMasthead
import com.ailisi.jinianri.ui.components.StatDivider
import com.ailisi.jinianri.ui.liquid.GlassAlertDialog
import com.ailisi.jinianri.ui.liquid.GlassButtonMaterial
import com.ailisi.jinianri.ui.liquid.GlassDialogSurface
import com.ailisi.jinianri.ui.liquid.GlassPillButton
import com.ailisi.jinianri.ui.theme.AppNumberStyle
import com.ailisi.jinianri.ui.theme.AppSerif
import com.ailisi.jinianri.ui.theme.ThemePalettes
import com.ailisi.jinianri.ui.theme.paletteOf
import kotlinx.coroutines.launch

@Composable
fun MeScreen(
    viewModel: MainViewModel,
    onOpenCategories: () -> Unit,
    onOpenHolidayImport: () -> Unit,
) {
    val context = LocalContext.current
    val themeKey by viewModel.themeKey.collectAsState()
    var showThemePicker by remember { mutableStateOf(false) }
    val cards by viewModel.cards.collectAsState()
    val categories by viewModel.categories.collectAsState()

    // 权限状态要在回到前台时重读：否则用户刚授权，「已开启/未开启」徽标还停在旧状态
    var hasNotificationPermission by remember { mutableStateOf(checkNotificationPermission(context)) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasNotificationPermission = granted }
    LifecycleResumeEffect(Unit) {
        hasNotificationPermission = checkNotificationPermission(context)
        onPauseOrDispose { }
    }

    val upcomingCount = remember(cards) {
        cards.count { it.daysUntil in 0..30 }
    }

    var checkingUpdate by remember { mutableStateOf(false) }
    var updateDialog by remember { mutableStateOf<UpdateDialogState?>(null) }
    val updateScope = rememberCoroutineScope()

    fun checkForUpdate() {
        if (checkingUpdate) return
        checkingUpdate = true
        updateScope.launch {
            val latest = UpdateChecker.latest()
            checkingUpdate = false
            updateDialog = when {
                latest == null -> UpdateDialogState.Failed
                UpdateChecker.isNewer(latest.versionName, BuildConfig.VERSION_NAME) ->
                    UpdateDialogState.Available(latest)
                else -> UpdateDialogState.Latest
            }
        }
    }

    GlassBackdrop { _ ->
        val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Spacer(Modifier.height(topInset + 10.dp))

                // 页面标题
                ScreenMasthead(
                    kicker = "JINIANRI · 我的",
                    title = "我的",
                    subtitle = "偏好设置与数据概览",
                )

                // 1. 数据统计卡片
                CardSurface(
                    shape = RoundedCornerShape(3.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            // 品牌记号：陶土色星芒
                            ClayMark(modifier = Modifier.size(26.dp))
                            Spacer(Modifier.width(13.dp))
                            Column {
                                Text(
                                    "时光纪念日",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    "温存流转岁月，记录闪光时刻",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Spacer(Modifier.height(18.dp))
                        Rule()
                        Spacer(Modifier.height(16.dp))

                        // 三列数据看板
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            StatItem(count = cards.size.toString(), label = "全部纪念日")
                            StatDivider()
                            StatItem(count = upcomingCount.toString(), label = "近期到来")
                            StatDivider()
                            StatItem(count = categories.size.toString(), label = "事件分类")
                        }
                    }
                }

                // 2. 个性化设置分组卡片
                Column {
                    Rule()
                    Spacer(Modifier.height(12.dp))
                    Kicker(
                        "功能与偏好",
                        modifier = Modifier.padding(start = 2.dp, bottom = 9.dp),
                    )
                    CardSurface(
                        shape = RoundedCornerShape(3.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column {
                            val curPalette = paletteOf(themeKey)
                            SettingsRow(
                                icon = Icons.Filled.Palette,
                                title = "主题配色",
                                subtitle = "${curPalette.name}，${curPalette.source}",
                                onClick = { showThemePicker = true },
                                trailing = {
                                    // 当前主题预览：两块并排的印刷色标
                                    Row {
                                        Box(
                                            Modifier
                                                .size(width = 13.dp, height = 22.dp)
                                                .background(curPalette.primary)
                                        )
                                        Box(
                                            Modifier
                                                .size(width = 13.dp, height = 22.dp)
                                                .background(curPalette.tertiary)
                                        )
                                    }
                                },
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 49.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            )
                            SettingsRow(
                                icon = Icons.Filled.Category,
                                title = "分类管理",
                                subtitle = "新建、重命名、排序、删除分类（${categories.size} 个）",
                                onClick = onOpenCategories,
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 49.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            )
                            SettingsRow(
                                icon = Icons.Filled.Celebration,
                                title = "节日导入",
                                subtitle = "内置 $festivalCount 个节日，勾选后一键导入为「节日」",
                                onClick = onOpenHolidayImport,
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 49.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            )
                            SettingsRow(
                                icon = Icons.Filled.Notifications,
                                title = "通知提醒",
                                subtitle = if (hasNotificationPermission) "已开启，纪念日当天会收到提醒" else "未授权通知，点击立即开启",
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= 33 && !hasNotificationPermission) {
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                trailing = {
                                    Text(
                                        if (hasNotificationPermission) "已开启" else "未开启",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (hasNotificationPermission) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.error
                                        },
                                    )
                                },
                            )
                        }
                    }
                }

                // 3. 关于与隐私分组卡片
                Column {
                    Rule()
                    Spacer(Modifier.height(12.dp))
                    Kicker(
                        "关于与安全",
                        modifier = Modifier.padding(start = 2.dp, bottom = 9.dp),
                    )
                    CardSurface(
                        shape = RoundedCornerShape(3.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column {
                            SettingsRow(
                                icon = Icons.Filled.Security,
                                title = "纯净本地储存",
                                subtitle = "数据保存在本机，不联网上传；仅检查更新时访问 GitHub 公开接口",
                                onClick = {},
                                clickable = false,
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 49.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            )
                            SettingsRow(
                                icon = Icons.Filled.Info,
                                title = "关于纪念日",
                                subtitle = if (checkingUpdate) {
                                    "正在检查更新…"
                                } else {
                                    "版本 v${BuildConfig.VERSION_NAME}"
                                },
                                onClick = { checkForUpdate() },
                                trailing = {
                                    Text(
                                        "检查更新",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                },
                            )
                        }
                    }
                }

                Spacer(Modifier.height(bottomInset + 116.dp))
            }
        }
    }

    // 主题配色选择（点选立即生效，实时预览）
    if (showThemePicker) {
        ThemePickerDialog(
            currentKey = themeKey,
            onSelect = viewModel::setTheme,
            onDismiss = { showThemePicker = false },
        )
    }

    // 手动检查更新的结果
    updateDialog?.let { state ->
        val available = state as? UpdateDialogState.Available
        GlassAlertDialog(
            onDismissRequest = { updateDialog = null },
            title = {
                Text(
                    when (state) {
                        is UpdateDialogState.Available -> "发现新版本 v${state.update.versionName}"
                        UpdateDialogState.Latest -> "已是最新版本"
                        UpdateDialogState.Failed -> "检查更新失败"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
            text = {
                Text(
                    when (state) {
                        is UpdateDialogState.Available ->
                            "当前版本 v${BuildConfig.VERSION_NAME}。点击下方按钮直接下载新版本 APK。"
                        UpdateDialogState.Latest ->
                            "当前版本 v${BuildConfig.VERSION_NAME}，暂时没有更新的版本。"
                        UpdateDialogState.Failed ->
                            "网络不可用，或 GitHub 暂时无法访问，请稍后再试。"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                GlassPillButton(
                    onClick = {
                        if (available != null) {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(available.update.downloadUrl))
                                )
                            }
                        }
                        updateDialog = null
                    },
                    material = GlassButtonMaterial.Tinted,
                ) {
                    Text(
                        if (available != null) "直接下载" else "知道了",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            },
            dismissButton = if (available != null) {
                {
                    TextButton(onClick = { updateDialog = null }) { Text("以后再说") }
                }
            } else null,
        )
    }
}

/** 手动检查更新的三种结果 */
private sealed interface UpdateDialogState {
    data class Available(val update: AppUpdate) : UpdateDialogState
    object Latest : UpdateDialogState
    object Failed : UpdateDialogState
}

/** 通知权限是否已授予（API 33 以下默认已授予） */
private fun checkNotificationPermission(context: Context): Boolean =
    Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(
            context, Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED

@Composable
private fun StatItem(count: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            count,
            style = AppNumberStyle.copy(fontSize = 30.sp, lineHeight = 34.sp),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(3.dp))
        Kicker(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** 主题配色选择对话框：点一下立即换色，整个应用实时预览 */
@Composable
private fun ThemePickerDialog(
    currentKey: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        GlassDialogSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(22.dp)) {
                Text(
                    "主题配色",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    "点击即刻换色，整个应用实时预览",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(14.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ThemePalettes.forEach { palette ->
                        val selected = palette.key == currentKey
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                            else Color.Transparent,
                            border = androidx.compose.foundation.BorderStroke(
                                if (selected) 1.dp else 0.8.dp,
                                if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant,
                            ),
                            onClick = { onSelect(palette.key) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                // 双色方块：像印刷色标
                                Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                                    Box(
                                        Modifier
                                            .size(width = 18.dp, height = 30.dp)
                                            .background(palette.primary)
                                    )
                                    Box(
                                        Modifier
                                            .size(width = 18.dp, height = 30.dp)
                                            .background(palette.tertiary)
                                    )
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        palette.name,
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = AppSerif),
                                    )
                                    Text(
                                        palette.source,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (selected) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            Icons.Filled.Check,
                                            contentDescription = "当前配色",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    GlassPillButton(
                        onClick = onDismiss,
                        material = GlassButtonMaterial.Tinted,
                    ) {
                        Text("完成", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    clickable: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (clickable) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 所有设置项统一中性图标：一行一个彩色图标只会让页面像积木
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
            modifier = Modifier.size(19.dp),
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = AppSerif),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (trailing != null) {
            Spacer(Modifier.width(10.dp))
            trailing()
        }
        if (clickable) {
            Spacer(Modifier.width(6.dp))
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
