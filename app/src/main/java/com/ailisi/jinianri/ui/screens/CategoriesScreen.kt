package com.ailisi.jinianri.ui.screens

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ailisi.jinianri.data.CategoryEntity
import com.ailisi.jinianri.ui.MainViewModel
import com.ailisi.jinianri.ui.components.CardSurface
import com.ailisi.jinianri.ui.components.GlassBackdrop
import com.ailisi.jinianri.ui.components.Kicker
import com.ailisi.jinianri.ui.components.ScreenMasthead
import com.ailisi.jinianri.ui.components.colorOf
import com.ailisi.jinianri.ui.components.iconOf
import com.ailisi.jinianri.ui.components.readableCategoryColor
import com.ailisi.jinianri.ui.theme.AppHairline
import com.ailisi.jinianri.ui.theme.AppSerif

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoriesScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
) {
    val categories by viewModel.categories.collectAsState()
    val counts by viewModel.categoryCounts.collectAsState()
    var editing by remember { mutableStateOf<CategoryEntity?>(null) }
    var creating by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<CategoryEntity?>(null) }
    val uncategorized by viewModel.uncategorizedCount.collectAsState()

    GlassBackdrop { _ ->
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    // 页名放进内容区的页眉里，顶栏只保留返回
                    title = {},
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "返回",
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                )
            },
            floatingActionButton = {
                // 紧凑的矩形「按钮式」FAB，而不是圆角胶囊
                ExtendedFloatingActionButton(
                    onClick = { creating = true },
                    shape = RoundedCornerShape(3.dp),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 2.dp),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("新建分类", style = MaterialTheme.typography.labelLarge)
                }
            },
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(
                    start = 22.dp, end = 22.dp, top = 4.dp, bottom = 120.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // 索引式页眉：字距拉开的小标签 + 衬线大标题 + 右侧计数
                item {
                    ScreenMasthead(
                        kicker = "记录 · 分类",
                        title = "分类管理",
                        trailing = { Kicker("${categories.size} 个分类") },
                    )
                }

                itemsIndexed(categories, key = { _, c -> c.id }) { index, category ->
                    val count = if (category.isSystem) uncategorized else counts[category.id] ?: 0
                    val catColor = colorOf(category.color)

                    // 扁平的发丝线索引卡：纸白底、3dp 收边、无阴影
                    CardSurface(
                        shape = RoundedCornerShape(3.dp),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        borderColor = AppHairline,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            // 分类图标：裸图标，直接用分类色，不加色块
                            Icon(
                                iconOf(category.icon),
                                contentDescription = null,
                                tint = readableCategoryColor(catColor),
                                modifier = Modifier.size(19.dp),
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        category.name,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = AppSerif,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    if (category.isSystem) {
                                        Spacer(Modifier.width(6.dp))
                                        Icon(
                                            Icons.Filled.Lock,
                                            contentDescription = "系统分类",
                                            modifier = Modifier.size(12.dp),
                                            tint = MaterialTheme.colorScheme.outline,
                                        )
                                    }
                                }
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    "$count 个纪念日",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (!category.isSystem) {
                                // 排序与编辑操作区：裸图标，安静地排在右侧
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { viewModel.moveCategory(index, index - 1) },
                                        enabled = index > 1, // 跳过系统「未分类」
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Icon(
                                            Icons.Filled.KeyboardArrowUp,
                                            contentDescription = "上移",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    IconButton(
                                        onClick = { viewModel.moveCategory(index, index + 1) },
                                        enabled = index < categories.lastIndex,
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Icon(
                                            Icons.Filled.KeyboardArrowDown,
                                            contentDescription = "下移",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    IconButton(
                                        onClick = { editing = category },
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Icon(
                                            Icons.Filled.Edit,
                                            contentDescription = "编辑",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    IconButton(
                                        onClick = { deleting = category },
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Icon(
                                            Icons.Filled.Delete,
                                            contentDescription = "删除",
                                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (creating) {
        CategoryEditDialog(
            title = "新建分类",
            initialName = "",
            initialColor = 0xFFA94F33,
            initialIcon = "category",
            onConfirm = { name, color, icon ->
                viewModel.addCategory(name, color, icon)
                creating = false
            },
            onDismiss = { creating = false },
        )
    }

    editing?.let { category ->
        CategoryEditDialog(
            title = "编辑分类",
            initialName = category.name,
            initialColor = category.color,
            initialIcon = category.icon,
            onConfirm = { name, color, icon ->
                viewModel.updateCategory(category.copy(name = name, color = color, icon = icon))
                editing = null
            },
            onDismiss = { editing = null },
        )
    }

    deleting?.let { category ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            shape = RoundedCornerShape(4.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            title = {
                Text(
                    "删除分类",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
            text = {
                Text(
                    "「${category.name}」下有 ${counts[category.id] ?: 0} 个纪念日。\n删除后这些事件将自动移入「未分类」，不会丢失。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteCategory(category)
                    deleting = null
                }) {
                    Text(
                        "确认删除",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) {
                    Text(
                        "取消",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
        )
    }
}
