package cn.edu.sicnu.cs.hln.jingshiai.game

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.BorderColor
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.CardWhite
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.EnglishLabelStyle
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.GreenPrimary
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.PageBackground
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.TextHint
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.TextPrimary
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.TextSecondary

// 四类垃圾桶的配色，与首页、识别页的绿色系保持同一套观感
private val RecyclableColor = Color(0xFF1E88E5)
private val KitchenColor = Color(0xFF43A047)
private val HazardousColor = Color(0xFFE53935)
private val OtherColor = Color(0xFF6D7B7F)

private val CorrectColor = Color(0xFF2E7D32)
private val WrongColor = Color(0xFFD32F2F)
private val LockedBackground = Color(0xFFEFF1EF)

/**
 * 垃圾分类游戏页：三档难度顺序闯关，长按卡片拖到对应垃圾桶判分。
 */
@Composable
fun GameScreen(
    modifier: Modifier = Modifier,
    viewModel: GameViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // 四个垃圾桶在屏幕上的位置，拖拽松手时用来判定落点
    val binBounds = remember { mutableStateMapOf<Int, Rect>() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PageBackground)
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 12.dp)
    ) {
        GameHeader()

        Spacer(Modifier.height(6.dp))
        Text(
            text = "长按卡片，拖到对应的垃圾桶里",
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            color = TextHint
        )

        Spacer(Modifier.height(12.dp))

        // 三档难度：按顺序解锁
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GarbageMode.entries.forEach { mode ->
                val unlocked = state.isLevelUnlocked(mode.ordinal)
                ModeChip(
                    mode = mode,
                    selected = state.mode == mode,
                    unlocked = unlocked,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (unlocked) {
                            viewModel.startRound(mode)
                        } else {
                            val previous = GarbageMode.entries[mode.ordinal - 1].label
                            Toast.makeText(
                                context,
                                "🔒 先通过${previous}模式，才能挑战${mode.label}模式",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // 得分 / 错误次数 / 进度
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatCell(label = "得分", value = "${state.score}", modifier = Modifier.weight(1f))
            StatCell(
                label = "错误次数",
                value = "${state.wrongCount}/${state.wrongLimit}",
                valueColor = if (state.wrongCount >= state.wrongLimit) WrongColor else TextPrimary,
                modifier = Modifier.weight(1f)
            )
            StatCell(
                label = "进度",
                value = "${state.answered}/${state.totalCount}",
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(12.dp))

        // 2×2 垃圾桶
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BinCell(
                    type = GarbageType.RECYCLABLE,
                    emoji = "♻️",
                    name = "可回收物",
                    color = RecyclableColor,
                    binBounds = binBounds,
                    modifier = Modifier.weight(1f)
                )
                BinCell(
                    type = GarbageType.KITCHEN,
                    emoji = "🍃",
                    name = "厨余垃圾",
                    color = KitchenColor,
                    binBounds = binBounds,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BinCell(
                    type = GarbageType.HAZARDOUS,
                    emoji = "⚠️",
                    name = "有害垃圾",
                    color = HazardousColor,
                    binBounds = binBounds,
                    modifier = Modifier.weight(1f)
                )
                BinCell(
                    type = GarbageType.OTHER,
                    emoji = "🗑️",
                    name = "其他垃圾",
                    color = OtherColor,
                    binBounds = binBounds,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 当前卡片：长按后可拖出这一区域
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            val item = state.current
            if (item != null && state.phase == GamePhase.Playing) {
                DraggableCard(
                    item = item,
                    bins = binBounds,
                    onDrop = { target ->
                        if (target == null) {
                            Toast.makeText(
                                context,
                                "把卡片拖到垃圾桶里再松手",
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            viewModel.submit(target)
                        }
                    }
                )
            }
        }

        // 对错提示
        val feedback = state.feedback
        Text(
            text = feedback ?: " ",
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = when (state.lastCorrect) {
                true -> CorrectColor
                false -> WrongColor
                null -> TextHint
            }
        )
    }

    when (state.phase) {
        GamePhase.Passed -> {
            val next = state.mode.next()
            if (next != null) {
                AlertDialog(
                    onDismissRequest = {},
                    title = { Text("🎉 通过${state.mode.label}模式") },
                    text = {
                        Text(
                            "本局得分 ${state.score} 分，答错 ${state.wrongCount} 次。\n" +
                                "已解锁「${next.label}」模式，共 ${next.totalCount} 题。"
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = { viewModel.goNextLevel() }) {
                            Text("挑战${next.label}")
                        }
                    }
                )
            }
        }

        GamePhase.AllPassed -> {
            AlertDialog(
                onDismissRequest = {},
                title = { Text("🏆 全部通关") },
                text = {
                    Text(
                        "本局得分 ${state.score} 分，答错 ${state.wrongCount} 次。\n" +
                            "简单、中等、困难三档都已经完成！"
                    )
                },
                confirmButton = {
                    TextButton(onClick = { viewModel.replay() }) {
                        Text("再玩一局")
                    }
                }
            )
        }

        GamePhase.Failed -> {
            AlertDialog(
                onDismissRequest = {},
                title = { Text("❌ 挑战失败") },
                text = {
                    Text(
                        "${state.mode.label}模式最多答错 ${state.mode.maxWrong} 次，" +
                            "本局已答错 ${state.wrongCount} 次。"
                    )
                },
                confirmButton = {
                    TextButton(onClick = { viewModel.retry() }) {
                        Text("重新挑战")
                    }
                }
            )
        }

        else -> Unit
    }
}

/** 标题区：沿用识别页的排版（52dp 行高、左右各 42dp 占位保证标题真正居中） */
@Composable
private fun GameHeader() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(42.dp))
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "垃圾分类挑战",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
            Text(
                text = "GARBAGE SORTING",
                style = EnglishLabelStyle.copy(fontSize = 8.sp, letterSpacing = 0.12.em),
                color = TextHint
            )
        }
        Box(
            modifier = Modifier.size(42.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(text = "♻", color = GreenPrimary, fontSize = 27.sp)
        }
    }
}

/** 难度切换的小胶囊，锁定时灰底加 🔒 */
@Composable
private fun ModeChip(
    mode: GarbageMode,
    selected: Boolean,
    unlocked: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(50)
    val background = when {
        selected -> GreenPrimary
        unlocked -> CardWhite
        else -> LockedBackground
    }
    val textColor = when {
        selected -> Color.White
        unlocked -> TextPrimary
        else -> TextHint
    }

    Box(
        modifier = modifier
            .height(40.dp)
            .clip(shape)
            .background(background)
            .border(1.dp, if (unlocked) BorderColor else LockedBackground, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (unlocked) mode.label else "🔒 ${mode.label}",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = textColor
        )
    }
}

/** 单个统计格 */
@Composable
private fun StatCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = TextPrimary
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(CardWhite)
            .border(1.dp, BorderColor, RoundedCornerShape(12.dp))
            .padding(vertical = 8.dp, horizontal = 10.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextHint)
        Spacer(Modifier.height(2.dp))
        Text(text = value, style = MaterialTheme.typography.titleMedium, color = valueColor)
    }
}

/** 一个垃圾桶投放区，位置写入 [binBounds] 供拖拽判定 */
@Composable
private fun BinCell(
    type: Int,
    emoji: String,
    name: String,
    color: Color,
    binBounds: MutableMap<Int, Rect>,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = modifier
            .height(104.dp)
            .clip(shape)
            .background(color.copy(alpha = 0.10f))
            .border(1.5.dp, color.copy(alpha = 0.32f), shape)
            .onGloballyPositioned { binBounds[type] = it.boundsInRoot() }
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(text = emoji, fontSize = 26.sp)
        Spacer(Modifier.height(4.dp))
        Text(text = name, style = MaterialTheme.typography.labelLarge, color = color)
        Spacer(Modifier.height(2.dp))
        Text(text = "拖到这里", style = MaterialTheme.typography.labelSmall, color = color.copy(alpha = 0.65f))
    }
}

/**
 * 可拖拽的垃圾卡片。
 *
 * 使用的是布局坐标 + graphicsLayer 平移，布局本身不动，
 * 松手时用"卡片中心点"判断落在哪个垃圾桶上。
 */
@Composable
private fun DraggableCard(
    item: GarbageItem,
    bins: Map<Int, Rect>,
    onDrop: (Int?) -> Unit
) {
    var dragOffset by remember(item) { mutableStateOf(Offset.Zero) }
    var dragging by remember(item) { mutableStateOf(false) }
    var cardBounds by remember(item) { mutableStateOf(Rect.Zero) }

    val shape = RoundedCornerShape(20.dp)

    Box(
        modifier = Modifier
            .graphicsLayer {
                translationX = dragOffset.x
                translationY = dragOffset.y
                val scale = if (dragging) 1.08f else 1f
                scaleX = scale
                scaleY = scale
                shadowElevation = if (dragging) 24f else 6f
                this.shape = shape
                clip = false
            }
            .zIndex(if (dragging) 1f else 0f)
            .onGloballyPositioned {
                // 拖动过程中位置会带偏移，只在静止时记录真实布局位置
                if (!dragging) cardBounds = it.boundsInRoot()
            }
            .pointerInput(item) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { dragging = true },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        dragOffset += dragAmount
                    },
                    onDragEnd = {
                        val center = cardBounds.center + dragOffset
                        val target = bins.entries
                            .firstOrNull { it.value.contains(center) }
                            ?.key
                        dragging = false
                        dragOffset = Offset.Zero
                        onDrop(target)
                    },
                    onDragCancel = {
                        dragging = false
                        dragOffset = Offset.Zero
                    }
                )
            }
    ) {
        Column(
            modifier = Modifier
                .width(170.dp)
                .clip(shape)
                .background(CardWhite)
                .border(1.dp, BorderColor, shape)
                .padding(vertical = 18.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = item.emoji, fontSize = 42.sp)
            Spacer(Modifier.height(8.dp))
            Text(
                text = item.name,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Spacer(Modifier.height(4.dp))
            Text(text = "长按住拖到垃圾桶", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
    }
}
