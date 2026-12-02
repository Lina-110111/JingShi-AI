package cn.edu.sicnu.cs.hln.jingshiai.ui.screens.settings

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.edu.sicnu.cs.hln.jingshiai.R
import cn.edu.sicnu.cs.hln.jingshiai.data.local.AppSettings
import cn.edu.sicnu.cs.hln.jingshiai.ui.components.SectionTitle
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.BorderColor
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.CardWhite
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.GreenPrimary
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.PageBackground
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.TextHint
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.TextPrimary
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.TextSecondary

// 设置页：两个识别相关开关 + 版本信息 + 隐私说明入口
@Composable
fun SettingsScreen(
    settings: AppSettings,
    onToggleShowConfidence: (Boolean) -> Unit,
    onToggleVibrateOnSuccess: (Boolean) -> Unit,
    onOpenPrivacy: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val versionName = remember { readVersionName(context) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PageBackground)
    ) {
        // 顶部返回栏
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
                text = "设置",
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
            SectionTitle("识别设置")
            Spacer(Modifier.height(12.dp))
            SettingsCard {
                SwitchRow(
                    title = "显示识别置信度",
                    description = "识别结果中展示模型返回的置信度数值",
                    checked = settings.showConfidence,
                    onCheckedChange = onToggleShowConfidence
                )
                HorizontalDivider(
                    color = BorderColor,
                    modifier = Modifier.padding(horizontal = 18.dp)
                )
                SwitchRow(
                    title = "识别完成震动反馈",
                    description = "识别成功后轻微震动一次，识别失败不会触发",
                    checked = settings.vibrateOnSuccess,
                    onCheckedChange = onToggleVibrateOnSuccess
                )
            }

            Spacer(Modifier.height(24.dp))
            SectionTitle("关于")
            Spacer(Modifier.height(12.dp))
            SettingsCard {
                InfoRow(title = "应用版本", value = versionName)
                HorizontalDivider(
                    color = BorderColor,
                    modifier = Modifier.padding(horizontal = 18.dp)
                )
                NavRow(title = "隐私与数据说明", onClick = onOpenPrivacy)
            }

            Spacer(Modifier.height(18.dp))
            Text(
                text = "以上设置仅保存在本机，重启应用后依然生效。",
                color = TextHint,
                fontSize = 12.sp,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(CardWhite)
    ) {
        content()
    }
}

// 开关行：左侧标题与说明，右侧 Switch
@Composable
private fun SwitchRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = TextPrimary, fontSize = 15.sp)
            Spacer(Modifier.height(4.dp))
            Text(text = description, color = TextSecondary, fontSize = 12.sp, lineHeight = 16.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = GreenPrimary,
                checkedBorderColor = GreenPrimary,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = Color(0xFFD7E3D9),
                uncheckedBorderColor = BorderColor
            )
        )
    }
}

// 纯展示信息行
@Composable
private fun InfoRow(title: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 17.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = title, color = TextPrimary, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Text(text = value, color = TextHint, fontSize = 13.sp)
    }
}

// 可点击跳转行
@Composable
private fun NavRow(title: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 17.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = title, color = TextPrimary, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Text(text = "›", color = TextHint, fontSize = 18.sp)
    }
}

// 读取当前安装包的 versionName，不硬编码版本号
private fun readVersionName(context: Context): String {
    return runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager
                .getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
                .versionName
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }
    }.getOrNull().orEmpty().ifBlank { "未知" }
}
