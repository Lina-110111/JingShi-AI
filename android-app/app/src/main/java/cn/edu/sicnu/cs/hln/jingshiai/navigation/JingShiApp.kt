package cn.edu.sicnu.cs.hln.jingshiai.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import cn.edu.sicnu.cs.hln.jingshiai.R
import cn.edu.sicnu.cs.hln.jingshiai.game.GameScreen
import cn.edu.sicnu.cs.hln.jingshiai.ui.screens.GameHistoryViewModel
import cn.edu.sicnu.cs.hln.jingshiai.ui.screens.GameRecordCard
import cn.edu.sicnu.cs.hln.jingshiai.ui.screens.HomeScreen
import cn.edu.sicnu.cs.hln.jingshiai.ui.screens.KnowledgeScreen
import cn.edu.sicnu.cs.hln.jingshiai.ui.screens.KnowledgeDetailScreen
import cn.edu.sicnu.cs.hln.jingshiai.ui.screens.MineScreen
import cn.edu.sicnu.cs.hln.jingshiai.ui.screens.MineViewModel
import cn.edu.sicnu.cs.hln.jingshiai.ui.screens.RecognitionHistoryViewModel
import cn.edu.sicnu.cs.hln.jingshiai.ui.screens.RecognitionRecordCard
import cn.edu.sicnu.cs.hln.jingshiai.ui.screens.RecognitionScreen
import cn.edu.sicnu.cs.hln.jingshiai.ui.screens.RecordsScreen
import cn.edu.sicnu.cs.hln.jingshiai.ui.screens.StatsViewModel
import cn.edu.sicnu.cs.hln.jingshiai.ui.screens.login.AuthViewModel
import cn.edu.sicnu.cs.hln.jingshiai.ui.screens.login.LoginScreen
import cn.edu.sicnu.cs.hln.jingshiai.ui.screens.login.RegisterScreen
import cn.edu.sicnu.cs.hln.jingshiai.ui.screens.settings.PrivacyScreen
import cn.edu.sicnu.cs.hln.jingshiai.ui.screens.settings.SettingsScreen
import cn.edu.sicnu.cs.hln.jingshiai.ui.screens.settings.SettingsViewModel
import cn.edu.sicnu.cs.hln.jingshiai.ui.session.SessionViewModel
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.CardWhite
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.GreenLight
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.GreenPrimary
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.PageBackground
import cn.edu.sicnu.cs.hln.jingshiai.ui.theme.TextHint

@Composable
fun JingShiApp() {
    val navController = rememberNavController()

    // 启动时创建会话 ViewModel，用本地 Token 调用 /auth/me 校验登录状态
    val sessionViewModel: SessionViewModel = viewModel()
    val sessionState by sessionViewModel.uiState.collectAsStateWithLifecycle()

    // 设置项在应用级别共享，识别页和设置页读取同一份状态
    val settingsViewModel: SettingsViewModel = viewModel()
    val appSettings by settingsViewModel.settings.collectAsStateWithLifecycle()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    // 只在四个主页面显示底部导航
    val showBottomBar = BottomTab.entries.any { it.route == currentRoute }

    Scaffold(
        containerColor = PageBackground,
        bottomBar = {
            if (showBottomBar) {
                JingShiBottomBar(
                    currentRoute = currentRoute,
                    onTabSelected = { tab -> navController.navigateToTab(tab) }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Routes.HOME) {
                val viewModel: StatsViewModel = viewModel()
                val stats by viewModel.stats.collectAsStateWithLifecycle()
                HomeScreen(
                    stats = stats,
                    onStartRecognition = { navController.navigateToTab(BottomTab.Recognition) },
                    onOpenKnowledge = { navController.navigate(Routes.KNOWLEDGE) },
                    onOpenKnowledgeDetail = { id ->
                        navController.navigate(Routes.knowledgeDetail(id))
                    }
                )
            }
            composable(Routes.RECOGNITION) {
                RecognitionScreen(
                    showConfidence = appSettings.showConfidence,
                    vibrateOnSuccess = appSettings.vibrateOnSuccess,
                    onBack = { navController.popBackStack() },
                    onRequireLogin = { navController.navigate(Routes.LOGIN) }
                )
            }
            composable(Routes.GAME) {
                GameScreen(
                    onExit = { navController.popBackStack() },
                    onRequireLogin = { navController.navigate(Routes.LOGIN) }
                )
            }
            composable(Routes.MINE) {
                val viewModel: MineViewModel = viewModel()
                val mineState by viewModel.uiState.collectAsStateWithLifecycle()
                MineScreen(
                    stats = mineState.stats,
                    session = sessionState.session,
                    validationStatus = sessionState.validationStatus,
                    recognitionRecords = mineState.recognitionRecords,
                    gameRecords = mineState.gameRecords,
                    onOpenRecognitionHistory = { navController.navigate(Routes.RECOGNITION_HISTORY) },
                    onOpenGameHistory = { navController.navigate(Routes.GAME_HISTORY) },
                    onOpenLogin = { navController.navigate(Routes.LOGIN) },
                    onLogout = sessionViewModel::logout,
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) }
                )
            }
            composable(Routes.LOGIN) {
                val viewModel: AuthViewModel = viewModel()
                val authState by viewModel.uiState.collectAsStateWithLifecycle()
                LoginScreen(
                    state = authState,
                    onLogin = viewModel::login,
                    onClearError = viewModel::clearError,
                    onLoginHandled = viewModel::consumeLoginResult,
                    onLoginSuccess = { navController.popBackStack() },
                    onOpenRegister = { navController.navigate(Routes.REGISTER) },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Routes.REGISTER) {
                val viewModel: AuthViewModel = viewModel()
                val authState by viewModel.uiState.collectAsStateWithLifecycle()
                RegisterScreen(
                    state = authState,
                    onRegister = viewModel::register,
                    onClearError = viewModel::clearError,
                    onRegisterHandled = viewModel::consumeRegisterResult,
                    onRegisterSuccess = { navController.popBackStack() },
                    onBackToLogin = { navController.popBackStack() }
                )
            }
            composable(Routes.KNOWLEDGE) {
                KnowledgeScreen(
                    onBack = { navController.popBackStack() },
                    onOpenDetail = { id -> navController.navigate(Routes.knowledgeDetail(id)) }
                )
            }
            composable(
                route = Routes.KNOWLEDGE_DETAIL,
                arguments = listOf(navArgument("knowledgeId") { type = NavType.IntType })
            ) { entry ->
                val knowledgeId = entry.arguments?.getInt("knowledgeId") ?: 0
                KnowledgeDetailScreen(
                    knowledgeId = knowledgeId,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    settings = appSettings,
                    onToggleShowConfidence = settingsViewModel::setShowConfidence,
                    onToggleVibrateOnSuccess = settingsViewModel::setVibrateOnSuccess,
                    onOpenPrivacy = { navController.navigate(Routes.PRIVACY) },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Routes.PRIVACY) {
                PrivacyScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.RECOGNITION_HISTORY) {
                val viewModel: RecognitionHistoryViewModel = viewModel()
                val records by viewModel.records.collectAsStateWithLifecycle()
                RecordsScreen(
                    title = "识别历史",
                    iconRes = R.drawable.ic_nav_scan,
                    emptyTitle = "暂无识别记录",
                    emptyHint = "完成一次 AI 识别后，识别结果会显示在这里。",
                    records = records,
                    onBack = { navController.popBackStack() }
                ) { record ->
                    RecognitionRecordCard(record)
                }
            }
            composable(Routes.GAME_HISTORY) {
                val viewModel: GameHistoryViewModel = viewModel()
                val records by viewModel.records.collectAsStateWithLifecycle()
                RecordsScreen(
                    title = "游戏记录",
                    iconRes = R.drawable.ic_nav_game,
                    emptyTitle = "暂无游戏记录",
                    emptyHint = "完成一局垃圾分类游戏后，成绩会显示在这里。",
                    records = records,
                    onBack = { navController.popBackStack() }
                ) { record ->
                    GameRecordCard(record)
                }
            }
        }
    }
}

@Composable
private fun JingShiBottomBar(
    currentRoute: String?,
    onTabSelected: (BottomTab) -> Unit
) {
    NavigationBar(
        containerColor = CardWhite,
        tonalElevation = 0.dp
    ) {
        BottomTab.entries.forEach { tab ->
            NavigationBarItem(
                selected = currentRoute == tab.route,
                onClick = { onTabSelected(tab) },
                icon = {
                    Icon(
                        painter = painterResource(tab.iconRes),
                        contentDescription = tab.label
                    )
                },
                label = {
                    Text(text = tab.label, fontSize = 11.sp)
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = GreenPrimary,
                    selectedTextColor = GreenPrimary,
                    indicatorColor = GreenLight,
                    unselectedIconColor = TextHint,
                    unselectedTextColor = TextHint
                )
            )
        }
    }
}

// 切换底部导航：保留各 Tab 状态，避免重复入栈
private fun NavHostController.navigateToTab(tab: BottomTab) {
    navigate(tab.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
