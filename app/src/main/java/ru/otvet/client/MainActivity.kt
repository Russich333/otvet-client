package ru.otvet.client

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import ru.otvet.client.data.model.SpaceItem
import ru.otvet.client.data.network.SessionManager
import ru.otvet.client.ui.components.OtvetBrandLogo
import ru.otvet.client.ui.components.SilentSessionRefresher
import ru.otvet.client.ui.screens.*
import ru.otvet.client.ui.theme.*
import ru.otvet.client.viewmodel.OtvetViewModel

class MainActivity : ComponentActivity() {
    private val deepLinkUriState = mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        deepLinkUriState.value = intent?.data
        setContent {
            val vm: OtvetViewModel = viewModel()
            OtvetTheme(fontScaleMultiplier = vm.fontScaleMultiplier) {
                OtvetMainApp(
                    viewModel = vm,
                    incomingDeepLink = deepLinkUriState.value,
                    onDeepLinkConsumed = { deepLinkUriState.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        deepLinkUriState.value = intent.data
    }
}

private data class BottomTabDef(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OtvetMainApp(
    viewModel: OtvetViewModel = viewModel(),
    incomingDeepLink: Uri? = null,
    onDeepLinkConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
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

    val bottomTabs = remember {
        listOf(
            BottomTabDef("feed", "Главная", Icons.Rounded.Home, Icons.Outlined.Home),
            BottomTabDef("my_feed", "Подписки", Icons.Rounded.Favorite, Icons.Outlined.FavoriteBorder),
            BottomTabDef("create", "Создать", Icons.Rounded.AddCircle, Icons.Outlined.AddCircleOutline),
            BottomTabDef("spaces", "Темы", Icons.Rounded.GridView, Icons.Outlined.GridView),
            BottomTabDef("profile", "Профиль", Icons.Rounded.Person, Icons.Outlined.Person)
        )
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo("feed") { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openSpaceInTab(space: SpaceItem) {
        viewModel.openSpace(space)
        navigateToTab("spaces")
    }

    fun openUserProfile(rawUsername: String) {
        val clean = rawUsername.trim().removePrefix("@")
        if (clean.isBlank() || clean == "anonymous") return
        val myUname = viewModel.userProfile?.username ?: SessionManager.getUsername()
        if (myUname.isNotBlank() && clean.equals(myUname, ignoreCase = true)) {
            navigateToTab("profile")
        } else {
            viewModel.loadForeignProfile(clean)
            navController.navigate("user/${Uri.encode(clean)}")
        }
    }

    fun openSearchWithTag(tag: String) {
        val clean = tag.trim().removePrefix("#")
        if (clean.isBlank()) return
        viewModel.search(clean)
        navController.navigate("search") {
            launchSingleTop = true
        }
    }

    LaunchedEffect(incomingDeepLink) {
        val uri = incomingDeepLink ?: return@LaunchedEffect
        val path = uri.path.orEmpty()
        val qMatch = Regex("""/question/(\d+)""").find(path)
        val pMatch = Regex("""/profile/([^/?#]+)""").find(path)
        when {
            qMatch != null -> {
                val qId = qMatch.groupValues[1].toLongOrNull()
                if (qId != null && qId > 0) {
                    navController.navigate("question/$qId")
                }
            }
            pMatch != null -> {
                openUserProfile(pMatch.groupValues[1])
            }
        }
        onDeepLinkConsumed()
    }

    var lastBackPressTime by remember { mutableLongStateOf(0L) }
    BackHandler(enabled = currentRoute == "feed") {
        val now = System.currentTimeMillis()
        if (now - lastBackPressTime < 2000L) {
            (context as? ComponentActivity)?.finish()
        } else {
            lastBackPressTime = now
            Toast.makeText(context, "Нажмите ещё раз для выхода", Toast.LENGTH_SHORT).show()
        }
    }

    val isMainTab = currentRoute in bottomTabs.map { it.route }
    val topAvatarUrl = viewModel.userProfile?.resolvedAvatarUrl()
        ?: SessionManager.getAvatarUrl().ifBlank { null }

    Scaffold(
        containerColor = BgDark,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (isMainTab) {
                Column(modifier = Modifier.background(BgDark)) {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = BgDark),
                        navigationIcon = {
                            IconButton(
                                onClick = {
                                    viewModel.closeSpace()
                                    navigateToTab("spaces")
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Menu,
                                    contentDescription = "Темы",
                                    tint = TextSecondary
                                )
                            }
                        },
                        title = { OtvetBrandLogo() },
                        actions = {
                            IconButton(onClick = { navController.navigate("search") }) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = "Поиск",
                                    tint = TextPrimary
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(SurfaceElevated)
                                    .clickable { navController.navigate("notifications") },
                                contentAlignment = Alignment.Center
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (viewModel.unreadCount > 0) {
                                            Badge(containerColor = DownvoteRed) {
                                                Text(
                                                    text = if (viewModel.unreadCount > 99) "99+" else viewModel.unreadCount.toString(),
                                                    fontSize = 9.sp
                                                )
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Notifications,
                                        contentDescription = "Уведомления",
                                        tint = TextPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            IconButton(onClick = { navigateToTab("profile") }) {
                                if (topAvatarUrl != null) {
                                    AsyncImage(
                                        model = topAvatarUrl,
                                        contentDescription = "Профиль",
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(SurfaceElevated),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountCircle,
                                        contentDescription = "Профиль",
                                        tint = if (viewModel.isLoggedIn) AccentBlueBright else TextSecondary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                        }
                    )
                    HorizontalDivider(color = CardBorder, thickness = 0.6.dp)
                }
            }
        },
        bottomBar = {
            if (isMainTab) {
                Surface(
                    color = NavBarBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                    ) {
                        HorizontalDivider(color = CardBorder, thickness = 0.75.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(62.dp)
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            bottomTabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                val isCreate = tab.route == "create"
                                val tint = when {
                                    isCreate -> AccentBlueBright
                                    selected -> TextPrimary
                                    else -> TextSecondary
                                }
                                val interactionSource = remember { MutableInteractionSource() }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clickable(
                                            interactionSource = interactionSource,
                                            indication = null
                                        ) {
                                            if (currentRoute == tab.route) {
                                                if (tab.route == "spaces" && viewModel.selectedSpace != null) {
                                                    viewModel.closeSpace()
                                                } else {
                                                    viewModel.triggerScrollToTop()
                                                }
                                            } else {
                                                navigateToTab(tab.route)
                                            }
                                        },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                if (selected && !isCreate) AccentBlue.copy(alpha = 0.16f)
                                                else Color.Transparent
                                            )
                                            .padding(horizontal = 12.dp, vertical = 3.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label,
                                            tint = tint,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = tab.label,
                                        color = tint,
                                        fontSize = 10.sp,
                                        fontWeight = if (selected || isCreate) FontWeight.SemiBold else FontWeight.Normal,
                                        maxLines = 1,
                                        softWrap = false,
                                        textAlign = TextAlign.Center,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            SilentSessionRefresher(
                triggerId = viewModel.silentRefreshTrigger,
                onRefreshed = { ok -> viewModel.onSilentRefreshFinished(ok) }
            )
            NavHost(
                navController = navController,
                startDestination = "feed",
                enterTransition = { fadeIn(animationSpec = tween(200)) },
                exitTransition = { fadeOut(animationSpec = tween(160)) }
            ) {
                composable("feed") {
                    FeedScreen(
                        viewModel = viewModel,
                        onOpenQuestion = { id -> navController.navigate("question/$id") },
                        onOpenSpace = { sp -> openSpaceInTab(sp) },
                        onOpenUserProfile = { u -> openUserProfile(u) },
                        onSearchTag = { tag -> openSearchWithTag(tag) }
                    )
                }
                composable("my_feed") {
                    MyFeedScreen(
                        viewModel = viewModel,
                        onOpenQuestion = { id -> navController.navigate("question/$id") },
                        onOpenSpace = { sp -> openSpaceInTab(sp) },
                        onOpenUserProfile = { u -> openUserProfile(u) },
                        onSearchTag = { tag -> openSearchWithTag(tag) }
                    )
                }
                composable("create") {
                    CreateQuestionScreen(
                        viewModel = viewModel,
                        onQuestionPublished = { newId -> navController.navigate("question/$newId") }
                    )
                }
                composable("spaces") {
                    SpacesScreen(
                        viewModel = viewModel,
                        onOpenQuestion = { id -> navController.navigate("question/$id") },
                        onOpenUserProfile = { u -> openUserProfile(u) },
                        onSearchTag = { tag -> openSearchWithTag(tag) }
                    )
                }
                composable("profile") {
                    ProfileScreen(
                        viewModel = viewModel,
                        onOpenQuestion = { id -> navController.navigate("question/$id") },
                        onOpenSpace = { sp -> openSpaceInTab(sp) },
                        onOpenBlacklist = { navController.navigate("blacklist") },
                        onOpenUserProfile = { u -> openUserProfile(u) },
                        onSearchTag = { tag -> openSearchWithTag(tag) }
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
                        onOpenQuestion = { id -> navController.navigate("question/$id") },
                        onOpenSpace = { sp -> openSpaceInTab(sp) },
                        onOpenUserProfile = { u -> openUserProfile(u) }
                    )
                }
                composable(
                    route = "notifications",
                    enterTransition = { slideInHorizontally(initialOffsetX = { it / 3 }) + fadeIn(tween(220)) },
                    exitTransition = { slideOutHorizontally(targetOffsetX = { it / 3 }) + fadeOut(tween(180)) }
                ) {
                    NotificationsScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onOpenQuestion = { id -> navController.navigate("question/$id") },
                        onOpenUserProfile = { u -> openUserProfile(u) }
                    )
                }
                composable(
                    route = "blacklist",
                    enterTransition = { slideInHorizontally(initialOffsetX = { it / 3 }) + fadeIn(tween(220)) },
                    exitTransition = { slideOutHorizontally(targetOffsetX = { it / 3 }) + fadeOut(tween(180)) }
                ) {
                    BlacklistScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(
                    route = "user/{username}",
                    arguments = listOf(navArgument("username") { type = NavType.StringType }),
                    enterTransition = { slideInHorizontally(initialOffsetX = { it / 3 }) + fadeIn(tween(220)) },
                    exitTransition = { slideOutHorizontally(targetOffsetX = { it / 3 }) + fadeOut(tween(180)) }
                ) { entry ->
                    val uname = Uri.decode(entry.arguments?.getString("username").orEmpty())
                    UserProfileScreen(
                        username = uname,
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onOpenQuestion = { id -> navController.navigate("question/$id") },
                        onOpenSpace = { sp -> openSpaceInTab(sp) },
                        onOpenUserProfile = { u -> openUserProfile(u) },
                        onSearchTag = { tag -> openSearchWithTag(tag) }
                    )
                }
                composable(
                    route = "question/{id}",
                    arguments = listOf(navArgument("id") { type = NavType.LongType }),
                    enterTransition = { slideInHorizontally(initialOffsetX = { it / 3 }) + fadeIn(tween(220)) },
                    exitTransition = { slideOutHorizontally(targetOffsetX = { it / 3 }) + fadeOut(tween(180)) }
                ) { entry ->
                    val id = entry.arguments?.getLong("id") ?: 0L
                    QuestionDetailScreen(
                        topicId = id,
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onOpenSpace = { sp -> openSpaceInTab(sp) },
                        onOpenUserProfile = { u -> openUserProfile(u) },
                        onSearchTag = { tag -> openSearchWithTag(tag) }
                    )
                }
            }
        }
    }
}
