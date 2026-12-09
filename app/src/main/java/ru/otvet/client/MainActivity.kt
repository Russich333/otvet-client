package ru.otvet.client

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import coil.compose.AsyncImage
import ru.otvet.client.data.network.SessionManager
import ru.otvet.client.ui.screens.*
import ru.otvet.client.ui.theme.*
import ru.otvet.client.viewmodel.OtvetViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            OtvetTheme {
                OtvetMainApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OtvetMainApp(viewModel: OtvetViewModel = viewModel()) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: "feed"
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel.actionMessage) {
        viewModel.actionMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.actionMessage = null
        }
    }

    val isMainTab = currentRoute in listOf("feed", "create", "profile")
    val topAvatarUrl = viewModel.userProfile?.resolvedAvatarUrl()
        ?: SessionManager.getAvatarUrl().ifBlank { null }

    Scaffold(
        containerColor = BgDark,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (isMainTab) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = BgDark),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(AccentBlue),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "@",
                                    color = TextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "ответы",
                                color = TextPrimary,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = { navController.navigate("search") }) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Поиск",
                                tint = TextPrimary
                            )
                        }
                        IconButton(onClick = {
                            viewModel.refreshProfile()
                            viewModel.actionMessage = if (viewModel.unreadCount > 0) {
                                "Непрочитанных уведомлений: ${viewModel.unreadCount}"
                            } else {
                                "Новых уведомлений нет"
                            }
                        }) {
                            BadgedBox(
                                badge = {
                                    if (viewModel.unreadCount > 0) {
                                        Badge { Text(viewModel.unreadCount.toString()) }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Notifications,
                                    contentDescription = "Уведомления",
                                    tint = TextPrimary
                                )
                            }
                        }
                        IconButton(onClick = {
                            navController.navigate("profile") {
                                popUpTo("feed") { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }) {
                            if (topAvatarUrl != null) {
                                AsyncImage(
                                    model = topAvatarUrl,
                                    contentDescription = "Профиль",
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(SurfaceElevated),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AccountCircle,
                                    contentDescription = "Профиль",
                                    tint = if (viewModel.isLoggedIn) AccentBlue else TextSecondary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }
                )
            }
        },
        bottomBar = {
            if (isMainTab) {
                NavigationBar(
                    containerColor = CardDark,
                    tonalElevation = 0.dp
                ) {
                    NavigationBarItem(
                        selected = currentRoute == "feed",
                        onClick = {
                            navController.navigate("feed") {
                                popUpTo("feed") { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(Icons.Rounded.Home, contentDescription = "Лента") },
                        label = { Text("Лента", fontSize = 12.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = AccentBlue,
                            selectedTextColor = AccentBlue,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary,
                            indicatorColor = SurfaceElevated
                        )
                    )
                    NavigationBarItem(
                        selected = currentRoute == "create",
                        onClick = {
                            navController.navigate("create") {
                                popUpTo("feed") { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(Icons.Outlined.AddBox, contentDescription = "Создать") },
                        label = { Text("Создать", fontSize = 12.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = AccentBlue,
                            selectedTextColor = AccentBlue,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary,
                            indicatorColor = SurfaceElevated
                        )
                    )
                    NavigationBarItem(
                        selected = currentRoute == "profile",
                        onClick = {
                            navController.navigate("profile") {
                                popUpTo("feed") { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(Icons.Rounded.Person, contentDescription = "Профиль") },
                        label = { Text("Профиль", fontSize = 12.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = AccentBlue,
                            selectedTextColor = AccentBlue,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary,
                            indicatorColor = SurfaceElevated
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NavHost(
                navController = navController,
                startDestination = "feed",
                enterTransition = { fadeIn(animationSpec = tween(220)) },
                exitTransition = { fadeOut(animationSpec = tween(180)) }
            ) {
                composable("feed") {
                    FeedScreen(
                        viewModel = viewModel,
                        onOpenQuestion = { id -> navController.navigate("question/$id") }
                    )
                }
                composable("create") {
                    CreateQuestionScreen(
                        viewModel = viewModel,
                        onQuestionPublished = { newId -> navController.navigate("question/$newId") }
                    )
                }
                composable("profile") {
                    ProfileScreen(
                        viewModel = viewModel,
                        onOpenQuestion = { id -> navController.navigate("question/$id") }
                    )
                }
                composable(
                    route = "search",
                    enterTransition = { slideInHorizontally(initialOffsetX = { it / 3 }) + fadeIn(tween(220)) },
                    exitTransition = { slideOutHorizontally(targetOffsetX = { it / 3 }) + fadeOut(tween(180)) }
                ) {
                    SearchScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onOpenQuestion = { id -> navController.navigate("question/$id") }
                    )
                }
                composable(
                    route = "question/{id}",
                    arguments = listOf(navArgument("id") { type = NavType.LongType }),
                    enterTransition = { slideInHorizontally(initialOffsetX = { it / 3 }) + fadeIn(tween(240)) },
                    exitTransition = { slideOutHorizontally(targetOffsetX = { it / 3 }) + fadeOut(tween(180)) }
                ) { entry ->
                    val id = entry.arguments?.getLong("id") ?: 0L
                    QuestionDetailScreen(
                        topicId = id,
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
