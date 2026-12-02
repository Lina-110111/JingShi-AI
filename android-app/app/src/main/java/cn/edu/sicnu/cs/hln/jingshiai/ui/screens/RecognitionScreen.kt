package cn.edu.sicnu.cs.hln.jingshiai.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cn.edu.sicnu.cs.hln.jingshiai.R
import cn.edu.sicnu.cs.hln.jingshiai.data.save.RecognitionResult
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.BorderColor
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.CardWhite
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.EnglishLabelStyle
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.GreenPrimary
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.PageBackground
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.SubtleSurface
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.TextAccent
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.TextFooter
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.TextHint
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.TextOnPrimary
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.TextPrimary
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.Locale

// 识别页专用色值，取自原 activity_recognition.xml 的 drawable 与文本色
private val TechBlue = Color(0xFF1565C0)
private val PanelGreen = Color(0xFFEAF4EC)
private val CardStroke = Color(0xFFE3EBE4)
private val SuggestionText = Color(0xFF52645A)

@Composable
fun RecognitionScreen(
    onBack: () -> Unit,
    onRequireLogin: () -> Unit,
    showConfidence: Boolean = true,
    vibrateOnSuccess: Boolean = true,
    modifier: Modifier = Modifier,
    viewModel: RecognitionViewModel = viewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val saveState by viewModel.uiState.collectAsStateWithLifecycle()

    // 已选择的图片由 ViewModel 保存，切换底部 Tab 后仍然保留
    val previewBitmap = saveState.preview

    fun toast(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    fun onImageSelected(bitmap: ImageBitmap?) {
        if (bitmap != null) {
            viewModel.selectImage(bitmap)
            toast("图片添加成功，可以开始识别")
        } else {
            toast("未获取到照片，请重新拍摄")
        }
    }

    LaunchedEffect(saveState.loginRequestToken) {
        if (saveState.loginRequestToken != null) {
            viewModel.consumeLoginRequest()
            onRequireLogin()
        }
    }

    // 识别失败时用 Toast 提示一次
    LaunchedEffect(saveState.recognizeError) {
        val error = saveState.recognizeError
        if (error != null) {
            toast(error)
            viewModel.clearRecognizeError()
        }
    }

    // 识别成功（有结果）时按设置决定是否震动，失败不会走到这里
    LaunchedEffect(saveState.outcome?.token) {
        if (saveState.outcome != null && vibrateOnSuccess) {
            vibrateOnce(context)
        }
    }

    // 相册选择
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bitmap = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use {
                            BitmapFactory.decodeStream(it)
                        }
                    }.getOrNull()
                }
                if (bitmap != null) {
                    onImageSelected(bitmap.asImageBitmap())
                } else {
                    toast("图片读取失败，请重新选择")
                }
            }
        }
    }

    // 系统相机
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        onImageSelected(bitmap?.asImageBitmap())
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PageBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 16.dp)
    ) {
        RecognitionHeader(onBack = onBack)

        Spacer(Modifier.height(12.dp))
        Text(
            text = "拍摄或上传垃圾图片，让 AI 帮你快速识别分类",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )

        Spacer(Modifier.height(16.dp))
        UploadPanel(
            previewBitmap = previewBitmap,
            onCameraClick = {
                runCatching { cameraLauncher.launch(null) }
                    .onFailure { toast("暂时无法打开相机") }
            },
            onGalleryClick = { galleryLauncher.launch("image/*") }
        )

        Spacer(Modifier.height(18.dp))
        StartRecognitionButton(
            enabled = previewBitmap != null && !saveState.isRecognizing,
            loading = saveState.isRecognizing
        ) {
            val bitmap = previewBitmap
            if (bitmap == null) {
                toast("请先选择或拍摄一张图片")
            } else {
                scope.launch {
                    // 压缩成 JPEG 后再上传，控制请求体大小
                    val bytes = withContext(Dispatchers.IO) { bitmap.toJpegBytes() }
                    viewModel.recognize(bytes)
                }
            }
        }

        val outcome = saveState.outcome
        if (outcome != null) {
            Spacer(Modifier.height(22.dp))
            RecognitionResultCard(
                outcome = outcome,
                isSaving = saveState.isSaving,
                isSaved = saveState.savedToken == outcome.token,
                statusMessage = saveState.message,
                showConfidence = showConfidence,
                onSave = {
                    viewModel.save(
                        RecognitionResult(
                            token = outcome.token,
                            objectName = outcome.category,
                            category = outcome.category,
                            confidence = outcome.confidence
                        )
                    )
                }
            )
        }

        Spacer(Modifier.height(22.dp))
        Text(
            text = "净识AI · 让垃圾分类更简单",
            style = MaterialTheme.typography.labelSmall,
            color = TextFooter,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
    }
}

// 顶部导航栏
@Composable
private fun RecognitionHeader(onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onBack),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "‹",
                color = GreenPrimary,
                fontSize = 34.sp
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "AI 智能识别",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
            Text(
                text = "SMART RECOGNITION",
                style = EnglishLabelStyle.copy(fontSize = 8.sp, letterSpacing = 0.12.em),
                color = TextHint
            )
        }
        Box(
            modifier = Modifier.size(42.dp),
            contentAlignment = Alignment.Center
        ) {
            // 与首页左上角保持一致的绿色三箭头回收标识
            Icon(
                painter = painterResource(R.drawable.ic_recycle),
                contentDescription = "净识AI 循环环保标识",
                tint = GreenPrimary,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

// 上传区域
@Composable
private fun UploadPanel(
    previewBitmap: ImageBitmap?,
    onCameraClick: () -> Unit,
    onGalleryClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(PanelGreen)
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "上传识别图片",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "IMAGE UPLOAD",
                style = EnglishLabelStyle,
                color = TextAccent
            )
        }

        Spacer(Modifier.height(14.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(CardWhite)
                .border(1.dp, CardStroke, RoundedCornerShape(20.dp))
        ) {
            if (previewBitmap == null) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "▧",
                        color = GreenPrimary,
                        fontSize = 48.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "选择一张垃圾图片",
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = "支持 JPG、PNG 等常见图片格式",
                        color = TextHint,
                        fontSize = 11.sp
                    )
                }
            } else {
                Image(
                    bitmap = previewBitmap,
                    contentDescription = "待识别图片",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                )
            }
        }

        Spacer(Modifier.height(15.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = onCameraClick,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = GreenPrimary,
                    contentColor = TextOnPrimary
                ),
                contentPadding = PaddingValues(0.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
            ) {
                Text(
                    text = "📷  拍照",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            OutlinedButton(
                onClick = onGalleryClick,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize(),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.5.dp, GreenPrimary),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = CardWhite,
                    contentColor = GreenPrimary
                ),
                contentPadding = PaddingValues(0.dp)
            ) {
                Text(
                    text = "▧  相册选择",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// 开始识别按钮：未选择图片时置灰，识别过程中显示加载文案
@Composable
private fun StartRecognitionButton(enabled: Boolean, loading: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(15.dp)
    // 直接绘制渐变底色，禁用时换成浅色，保证颜色一定可见
    val gradient = if (enabled) {
        listOf(GreenPrimary, TechBlue)
    } else {
        listOf(Color(0xFFC3D5C6), Color(0xFFC6D2DE))
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(shape)
            .background(Brush.horizontalGradient(gradient))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (loading) "识别中，请稍候…" else "✦  开始智能识别",
            color = if (enabled) TextOnPrimary else Color(0xFF7E9584),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

// 识别结果卡片：展示后端返回的真实类别、置信度与投放建议
@Composable
private fun RecognitionResultCard(
    outcome: RecognitionOutcome,
    isSaving: Boolean,
    isSaved: Boolean,
    statusMessage: String?,
    showConfidence: Boolean,
    onSave: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(CardWhite)
            .border(1.dp, CardStroke, RoundedCornerShape(20.dp))
            .padding(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "识别结果",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "AI 识别",
                color = GreenPrimary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(PanelGreen)
                    .padding(horizontal = 11.dp, vertical = 6.dp)
            )
        }

        Spacer(Modifier.height(20.dp))
        Text(
            text = "识别类别",
            color = TextHint,
            fontSize = 12.sp
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = outcome.category,
            style = MaterialTheme.typography.headlineSmall,
            color = TextPrimary
        )

        Spacer(Modifier.height(17.dp))
        HorizontalDivider(color = BorderColor, thickness = 1.dp)

        // 关闭"显示识别置信度"后隐藏该行，不影响后端返回结果
        if (showConfidence) {
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "识别置信度",
                    color = TextHint,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = String.format(
                        Locale.getDefault(),
                        "%.1f%%",
                        outcome.confidence * 100f
                    ),
                    color = GreenPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(Modifier.height(15.dp))
        Text(
            text = "投放建议：${outcome.suggestion.ifBlank { "暂无投放建议" }}",
            color = SuggestionText,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            modifier = Modifier
                .fillMaxWidth()
                .background(SubtleSurface)
                .padding(13.dp)
        )

        Spacer(Modifier.height(16.dp))
        Button(
            onClick = onSave,
            enabled = !isSaving && !isSaved,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = GreenPrimary,
                contentColor = TextOnPrimary,
                disabledContainerColor = PanelGreen,
                disabledContentColor = GreenPrimary
            ),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
        ) {
            Text(
                text = when {
                    isSaved -> "已保存到我的记录"
                    isSaving -> "保存中…"
                    else -> "保存识别记录"
                },
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (statusMessage != null) {
            Spacer(Modifier.height(9.dp))
            Text(
                text = statusMessage,
                modifier = Modifier.fillMaxWidth(),
                color = if (isSaved) GreenPrimary else TextHint,
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

// 把预览图压缩成 JPEG 字节数组，长边限制在 1024 像素以内，避免上传过大
private fun ImageBitmap.toJpegBytes(maxSide: Int = 1024, quality: Int = 85): ByteArray {
    val source = asAndroidBitmap()
    val longest = maxOf(source.width, source.height)
    val scaled = if (longest > maxSide) {
        val ratio = maxSide.toFloat() / longest
        Bitmap.createScaledBitmap(
            source,
            (source.width * ratio).toInt().coerceAtLeast(1),
            (source.height * ratio).toInt().coerceAtLeast(1),
            true
        )
    } else {
        source
    }
    val output = ByteArrayOutputStream()
    scaled.compress(Bitmap.CompressFormat.JPEG, quality, output)
    return output.toByteArray()
}

// 识别成功后的轻微震动，兼容不同系统版本；无马达的设备直接跳过
@Suppress("DEPRECATION")
private fun vibrateOnce(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)
            ?.defaultVibrator
    } else {
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    } ?: return

    if (!vibrator.hasVibrator()) return

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        vibrator.vibrate(VibrationEffect.createOneShot(60L, VibrationEffect.DEFAULT_AMPLITUDE))
    } else {
        vibrator.vibrate(60L)
    }
}
