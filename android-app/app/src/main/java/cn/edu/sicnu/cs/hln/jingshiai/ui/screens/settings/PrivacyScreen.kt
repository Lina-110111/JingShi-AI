package cn.edu.sicnu.cs.hln.jingshiai.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.edu.sicnu.cs.hln.jingshiai.R
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.CardWhite
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.GreenPrimary
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.PageBackground
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.TextPrimary
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.TextSecondary

// 隐私与数据说明页：如实说明当前数据存放位置
@Composable
fun PrivacyScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PageBackground)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = "返回",
                    tint = GreenPrimary
                )
            }
            Text(
                text = "隐私与数据说明",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Spacer(Modifier.height(6.dp))
            PrivacyCard(
                title = "账号信息",
                content = "注册、登录和用户资料由后端服务统一管理。登录状态通过令牌校验，" +
                    "本机只保存令牌和用户名等必要信息，不会保存明文密码。"
            )
            Spacer(Modifier.height(12.dp))
            PrivacyCard(
                title = "个人记录",
                content = "识别记录与游戏成绩保存在本机的 Room 数据库中，并按账号区分。" +
                    "不同账号之间的记录相互隔离，退出登录不会删除已保存的数据。"
            )
            Spacer(Modifier.height(12.dp))
            PrivacyCard(
                title = "数据同步",
                content = "当前版本的个人记录仅保存在本机，尚未实现云端同步。" +
                    "卸载应用或清除应用数据会导致本机记录丢失。"
            )
            Spacer(Modifier.height(12.dp))
            PrivacyCard(
                title = "权限说明",
                content = "网络权限用于登录、注册和图片识别；震动权限仅用于识别完成后的提示反馈，" +
                    "可在设置中关闭。"
            )
            Spacer(Modifier.height(18.dp))
            Text(
                text = "识别照片会上传至后端完成模型推理，不会用于其他用途。",
                color = TextSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
    }
}

@Composable
private fun PrivacyCard(title: String, content: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(CardWhite)
            .padding(18.dp)
    ) {
        Text(text = title, color = TextPrimary, fontSize = 15.sp)
        Spacer(Modifier.height(8.dp))
        Text(text = content, color = TextSecondary, fontSize = 13.sp, lineHeight = 20.sp)
    }
}
