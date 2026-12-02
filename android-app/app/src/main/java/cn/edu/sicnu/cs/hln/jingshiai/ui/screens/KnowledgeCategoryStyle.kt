package cn.edu.sicnu.cs.hln.jingshiai.ui.screens

import androidx.compose.ui.graphics.Color

// 四类垃圾的辅助配色，整体仍以绿色环保主题为主
data class CategoryStyle(
    val accent: Color,
    val container: Color
)

fun categoryStyle(category: String): CategoryStyle = when (category) {
    "厨余垃圾" -> CategoryStyle(
        accent = Color(0xFF3F7D45),
        container = Color(0xFFE8F4E9)
    )
    "可回收物" -> CategoryStyle(
        accent = Color(0xFF2F6FB2),
        container = Color(0xFFE9F1F9)
    )
    "有害垃圾" -> CategoryStyle(
        accent = Color(0xFFB6403A),
        container = Color(0xFFFBECEA)
    )
    else -> CategoryStyle(
        accent = Color(0xFF6B7A70),
        container = Color(0xFFEEF1EF)
    )
}
