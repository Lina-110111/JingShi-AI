package cn.edu.sicnu.cs.hln.jingshiai.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import cn.edu.sicnu.cs.hln.jingshiai.R
import cn.edu.sicnu.cs.hln.jingshiai.data.local.KnowledgeData
import cn.edu.sicnu.cs.hln.jingshiai.data.local.KnowledgeItem
import cn.edu.sicnu.cs.hln.jingshiai.data.model.Stats
import cn.edu.sicnu.cs.hln.jingshiai.ui.components.SectionTitle
import cn.edu.sicnu.cs.hln.jingshiai.ui.components.StatsRow
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.CardWhite
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.GreenLight
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.GreenPrimary
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.GreenPrimaryDark
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.PageBackground
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.TextHint
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.TextOnPrimary
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.TextPrimary
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.TextSecondary
import kotlinx.coroutines.delay

// 首页轮播间隔
private const val CAROUSEL_INTERVAL_MS = 5_000L

@Composable
fun HomeScreen(
    stats: Stats,
    onStartRecognition: () -> Unit,
    onOpenKnowledge: () -> Unit,
    onOpenKnowledgeDetail: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PageBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 24.dp)
    ) {
        BrandHeader()

        Spacer(Modifier.height(20.dp))
        AiRecognitionCard(onStartRecognition)

        // 环保数据紧跟在 AI 识别卡片下方
        Spacer(Modifier.height(22.dp))
        SectionTitle("环保数据")
        Spacer(Modifier.height(12.dp))
        StatsRow(
            recognitionCount = stats.recognitionCount,
            gameCount = stats.gameCount
        )

        Spacer(Modifier.height(26.dp))
        SectionTitle(
            title = "今日分类知识",
            actionText = "查看全部",
            onAction = onOpenKnowledge
        )
        Spacer(Modifier.height(12.dp))
        KnowledgeCarousel(
            items = KnowledgeData.featuredItems,
            onOpenDetail = onOpenKnowledgeDetail
        )
    }
}

// 顶部品牌区域：与识别页使用同一个三箭头回收图标
@Composable
private fun BrandHeader() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            painter = painterResource(R.drawable.ic_recycle),
            contentDescription = "净识AI 循环环保标识",
            tint = GreenPrimary,
            modifier = Modifier.size(28.dp)
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 10.dp)
        ) {
            Text(
                text = "净识AI",
                style = MaterialTheme.typography.headlineSmall,
                color = GreenPrimary
            )
            Text(
                text = "让垃圾分类更简单",
                style = MaterialTheme.typography.labelSmall,
                color = TextHint
            )
        }
        Text(
            text = "AI 环保助手",
            style = MaterialTheme.typography.labelSmall,
            color = GreenPrimary,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(GreenLight)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

// AI 智能识别主卡片
@Composable
private fun AiRecognitionCard(onStartRecognition: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(GreenPrimary, GreenPrimaryDark)))
    ) {
        // 背景装饰图标，不参与交互
        Icon(
            painter = painterResource(R.drawable.ic_nav_scan),
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.16f),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 14.dp)
                .size(110.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth(0.82f)
                .padding(22.dp)
        ) {
            Text(
                text = "AI 智能识别",
                color = TextOnPrimary,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "拍摄或上传一张图片，快速判断垃圾类别",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.85f)
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onStartRecognition,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TextOnPrimary,
                    contentColor = GreenPrimary
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
            ) {
                Text("立即识别")
            }
        }
    }
}

// 今日分类知识轮播：5 秒自动切换，点击可进详情
@Composable
private fun KnowledgeCarousel(
    items: List<KnowledgeItem>,
    onOpenDetail: (Int) -> Unit
) {
    if (items.isEmpty()) return

    var currentIndex by remember { mutableIntStateOf(0) }
    // 手指按住卡片时暂停轮播，松手后恢复
    var isPressed by remember { mutableStateOf(false) }
    var isResumed by remember { mutableStateOf(true) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) isResumed = true
            if (event == Lifecycle.Event.ON_PAUSE) isResumed = false
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // 页面不在前台或用户交互时停止计时，每次切换后重新计时 5 秒
    LaunchedEffect(isResumed, isPressed, currentIndex, items.size) {
        if (!isResumed || isPressed || items.size <= 1) return@LaunchedEffect
        delay(CAROUSEL_INTERVAL_MS)
        currentIndex = (currentIndex + 1) % items.size
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(CardWhite)
            .padding(18.dp)
    ) {
        AnimatedContent(
            targetState = currentIndex,
            transitionSpec = {
                (slideInHorizontally { it / 8 } + fadeIn()) togetherWith
                    (slideOutHorizontally { -it / 8 } + fadeOut())
            },
            label = "knowledge_carousel"
        ) { index ->
            val item = items[index]
            KnowledgeSlide(
                item = item,
                onPress = { pressed -> isPressed = pressed },
                onClick = { onOpenDetail(item.id) }
            )
        }

        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(items.size) { index ->
                    Box(
                        modifier = Modifier
                            .height(7.dp)
                            .width(if (index == currentIndex) 18.dp else 7.dp)
                            .clip(CircleShape)
                            .background(
                                if (index == currentIndex) GreenPrimary else Color(0xFFD8E3DA)
                            )
                    )
                }
            }
            Text(
                text = "下一条",
                style = MaterialTheme.typography.labelSmall,
                color = GreenPrimary,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { currentIndex = (currentIndex + 1) % items.size }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
    }
}

// 轮播中的单条知识内容
@Composable
private fun KnowledgeSlide(
    item: KnowledgeItem,
    onPress: (Boolean) -> Unit,
    onClick: () -> Unit
) {
    val style = categoryStyle(item.category)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 150.dp)
            .pointerInput(item.id) {
                detectTapGestures(
                    onPress = {
                        onPress(true)
                        tryAwaitRelease()
                        onPress(false)
                    },
                    onTap = { onClick() }
                )
            }
    ) {
        Text(
            text = item.category,
            style = MaterialTheme.typography.labelSmall,
            color = style.accent,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(style.container)
                .padding(horizontal = 10.dp, vertical = 4.dp)
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = item.content,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
    }
}
