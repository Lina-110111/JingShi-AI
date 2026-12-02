package cn.edu.sicnu.cs.hln.jingshiai.navigation

import androidx.annotation.DrawableRes
import cn.edu.sicnu.cs.hln.jingshiai.R

// 页面路由
object Routes {
    const val HOME = "home"
    const val RECOGNITION = "recognition"
    const val GAME = "game"
    const val MINE = "mine"
    const val KNOWLEDGE = "knowledge"
    const val KNOWLEDGE_DETAIL = "knowledge_detail/{knowledgeId}"
    const val RECOGNITION_HISTORY = "recognition_history"
    const val GAME_HISTORY = "game_history"
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val SETTINGS = "settings"
    const val PRIVACY = "privacy"

    // 知识详情页路由，id 为本地知识条目的编号
    fun knowledgeDetail(id: Int): String = "knowledge_detail/$id"
}

// 底部导航的四个入口
enum class BottomTab(val route: String, val label: String, @param:DrawableRes val iconRes: Int) {
    Home(Routes.HOME, "首页", R.drawable.ic_nav_home),
    Recognition(Routes.RECOGNITION, "AI 识别", R.drawable.ic_nav_scan),
    Game(Routes.GAME, "分类游戏", R.drawable.ic_nav_game),
    Mine(Routes.MINE, "我的", R.drawable.ic_nav_mine)
}
