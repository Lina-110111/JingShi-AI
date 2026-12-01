package cn.edu.sicnu.cs.hln.jingshiai.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.CardWhite
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.GreenPrimary
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.TextHint
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.TextSecondary

// 环保数据统计：累计识别次数 + 游戏完成次数，可选展示个人最高分
@Composable
fun StatsRow(
    recognitionCount: Int,
    gameCount: Int,
    highestScore: Int? = null,
    modifier: Modifier = Modifier
) {
    val compactTitles = highestScore != null
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StatCard(
            title = if (compactTitles) "识别次数" else "累计识别次数",
            count = recognitionCount,
            suffix = "次",
            modifier = Modifier.weight(1f)
        )
        StatCard(
            title = if (compactTitles) "游戏次数" else "游戏完成次数",
            count = gameCount,
            suffix = "次",
            modifier = Modifier.weight(1f)
        )
        if (highestScore != null) {
            StatCard(
                title = "最高成绩",
                count = highestScore,
                suffix = "分",
                statusText = if (highestScore == 0) "暂无记录" else "个人最佳",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StatCard(
    title: String,
    count: Int,
    suffix: String,
    statusText: String = if (count == 0) "暂无记录" else "持续累积中",
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(CardWhite)
            .padding(16.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = count.toString(),
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = GreenPrimary
            )
            Text(
                text = suffix,
                style = MaterialTheme.typography.labelSmall,
                color = TextHint,
                modifier = Modifier.padding(start = 3.dp, bottom = 3.dp)
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = statusText,
            style = MaterialTheme.typography.labelSmall,
            color = TextHint
        )
    }
}
