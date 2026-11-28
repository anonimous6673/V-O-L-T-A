package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.auth.GoogleAuthHelper
import com.example.data.firebase.SkillUpRepository
import com.example.data.model.RoleMode
import com.example.ui.components.LoadingPanel
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AuthLandingScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.CategoryDetailScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.ConversationsScreen
import com.example.ui.screens.CreateEditServiceScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.InstitutionalInfoScreen
import com.example.ui.screens.MyProfileAndPortfolioScreen
import com.example.ui.screens.MyServicesScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.PlansScreen
import com.example.ui.screens.PublicProfileScreen
import com.example.ui.screens.ReviewsScreen
import com.example.ui.screens.ServiceDetailScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SkillScoreScreen
import com.example.ui.state.SkillUpViewModel
import com.example.ui.state.SnackbarMessage
import com.example.ui.state.UiState
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.Graphite
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SecondaryGray
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

object Routes {
    const val EXPLORE = "explorar"
    const val CATEGORIES = "categorias"
    const val ORDERS = "dashboard/pedidos"
    const val MESSAGES = "dashboard/mensagens"
    const val DASHBOARD = "dashboard"
    const val CATEGORY_DETAIL = "categoria/{slug}"
    const val SERVICE_DETAIL = "servico/{serviceId}"
    const val PUBLIC_PROFILE = "profissional/{userId}"
    const val CHAT = "chat/{conversationId}"
    const val MY_PROFILE = "dashboard/perfil"
    const val MY_SERVICES = "dashboard/servicos"
    const val CREATE_SERVICE = "dashboard/servicos/novo"
    const val EDIT_SERVICE = "dashboard/servicos/editar/{serviceId}"
    const val FAVORITES = "dashboard/favoritos"
    const val REVIEWS = "dashboard/avaliacoes"
    const val SKILLSCORE = "dashboard/skillscore"
    const val NOTIFICATIONS = "dashboard/notificacoes"
    const val SETTINGS = "dashboard/configuracoes"
    const val PLANS = "planos"
    const val INSTITUTIONAL = "institucional/{section}"
    const val ADMIN = "admin"
}

private data class BottomNavTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

private val mainTabs = listOf(
    BottomNavTab(Routes.EXPLORE, "Explorar", Icons.Rounded.Explore, "nav_explore"),
    BottomNavTab(Routes.CATEGORIES, "Categorias", Icons.Rounded.Category, "nav_categories"),
    BottomNavTab(Routes.ORDERS, "Pedidos", Icons.Rounded.ReceiptLong, "nav_orders"),
    BottomNavTab(Routes.MESSAGES, "Chat", Icons.AutoMirrored.Rounded.Chat, "nav_messages"),
    BottomNavTab(Routes.DASHBOARD, "Painel", Icons.Rounded.Dashboard, "nav_dashboard")
)

@Composable
fun AppContent(auth: FirebaseAuth = Firebase.auth) {
    var currentUser by remember { mutableStateOf(auth.currentUser) }
    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthLandingScreen(onAuthSuccess = { currentUser = auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedSkillUpShell(currentUserId = user.uid)
        }
    }
}

@Composable
private fun AuthenticatedSkillUpShell(currentUserId: String) {
    val viewModel: SkillUpViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                SkillUpViewModel(SkillUpRepository(db), currentUserId)
            }
        }
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            val msg = when (event) {
                is SnackbarMessage.Success -> event.text
                is SnackbarMessage.Error -> event.text
            }
            snackbarHostState.showSnackbar(msg)
        }
    }

    val myProfileState by viewModel.myProfileState.collectAsStateWithLifecycle()
    val privateAccountState by viewModel.privateAccountState.collectAsStateWithLifecycle()
    val filteredServicesState by viewModel.filteredServicesState.collectAsStateWithLifecycle()
    val activeServicesState by viewModel.activeServicesState.collectAsStateWithLifecycle()
    val myServicesState by viewModel.myServicesState.collectAsStateWithLifecycle()
    val activeProfilesState by viewModel.activeProfilesState.collectAsStateWithLifecycle()
    val favoritesState by viewModel.favoritesState.collectAsStateWithLifecycle()
    val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()
    val orderHistoryState by viewModel.activeOrderHistoryState.collectAsStateWithLifecycle()
    val conversationsState by viewModel.conversationsState.collectAsStateWithLifecycle()
    val messagesState by viewModel.activeMessagesState.collectAsStateWithLifecycle()
    val publicReviewsState by viewModel.publicReviewsState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val subscriptionsState by viewModel.subscriptionsState.collectAsStateWithLifecycle()
    val platformConfigState by viewModel.platformConfigState.collectAsStateWithLifecycle()
    val myPortfolioState by viewModel.myPortfolioState.collectAsStateWithLifecycle()
    val inspectedPortfolioState by viewModel.inspectedPortfolioState.collectAsStateWithLifecycle()
    val skillScore by viewModel.mySkillScoreState.collectAsStateWithLifecycle()
    val filters by viewModel.filters.collectAsStateWithLifecycle()
    val isActionLoading by viewModel.isActionLoading.collectAsStateWithLifecycle()

    val adminUsersState by viewModel.adminUsersState.collectAsStateWithLifecycle()
    val adminServicesState by viewModel.adminServicesState.collectAsStateWithLifecycle()
    val adminOrdersState by viewModel.adminOrdersState.collectAsStateWithLifecycle()
    val adminReportsState by viewModel.adminReportsState.collectAsStateWithLifecycle()
    val adminLogsState by viewModel.adminLogsState.collectAsStateWithLifecycle()

    // Gate until profile exists (Onboarding for new Google users)
    when (val prof = myProfileState) {
        is UiState.Loading -> {
            Scaffold(containerColor = DeepBlack, snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
                Box(Modifier.fillMaxSize().padding(padding)) { LoadingPanel("Carregando sua conta SKILLUP...") }
            }
            return
        }
        is UiState.Success if prof.data == null -> {
            OnboardingScreen(
                isSaving = isActionLoading,
                onSaveProfile = { name, username, role, bio, loc, skills, cats ->
                    viewModel.saveProfile(name, username, role, bio, loc, skills, cats)
                }
            )
            return
        }
        else -> Unit
    }

    val currentProfile = (myProfileState as? UiState.Success)?.data
    val privateAccount = (privateAccountState as? UiState.Success)?.data
    val favorites = (favoritesState as? UiState.Success)?.data.orEmpty()
    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val subscriptions = (subscriptionsState as? UiState.Success)?.data.orEmpty()
    val platformConfig = (platformConfigState as? UiState.Success)?.data ?: com.example.data.model.PlatformConfig()
    val conversations = (conversationsState as? UiState.Success)?.data.orEmpty()
    val unreadChats = remember(conversations, currentUserId) {
        conversations.count { currentUserId in it.unreadBy }
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showMainNav = currentRoute in mainTabs.map { it.route }

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = DeepBlack,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showMainNav && !useNavRail) {
                    NavigationBar(containerColor = Graphite) {
                        mainTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                modifier = Modifier.testTag(tab.testTag),
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (tab.route == Routes.MESSAGES && unreadChats > 0) {
                                                Badge(containerColor = ElectricCyan, contentColor = DeepBlack) {
                                                    Text("$unreadChats")
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(tab.icon, contentDescription = tab.label)
                                    }
                                },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ElectricCyan,
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = NeonPurple.copy(alpha = 0.25f),
                                    unselectedIconColor = SecondaryGray,
                                    unselectedTextColor = SecondaryGray
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showMainNav && useNavRail) {
                    NavigationRail(containerColor = Graphite) {
                        mainTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = Routes.EXPLORE,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(Routes.EXPLORE) {
                        ExploreScreen(
                            filteredServicesState = filteredServicesState,
                            profilesState = activeProfilesState,
                            favorites = favorites,
                            notifications = notifications,
                            filters = filters,
                            onSearchChange = viewModel::setSearchQuery,
                            onCategoryFilterChange = viewModel::setCategoryFilter,
                            onMaxDeliveryChange = viewModel::setMaxDeliveryDays,
                            onSortChange = viewModel::setSortOption,
                            onClearFilters = viewModel::clearFilters,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onServiceClick = { id -> navController.navigate("servico/$id") },
                            onCategoryClick = { slug -> navController.navigate("categoria/$slug") },
                            onProfessionalClick = { uid ->
                                viewModel.inspectUserPortfolio(uid)
                                navController.navigate("profissional/$uid")
                            },
                            onPublishServiceClick = { navController.navigate(Routes.CREATE_SERVICE) },
                            onNotificationsClick = { navController.navigate(Routes.NOTIFICATIONS) }
                        )
                    }

                    composable(Routes.CATEGORIES) {
                        CategoriesScreen(
                            servicesState = activeServicesState,
                            onCategorySelected = { slug -> navController.navigate("categoria/$slug") }
                        )
                    }

                    composable(
                        route = Routes.CATEGORY_DETAIL,
                        arguments = listOf(navArgument("slug") { type = NavType.StringType })
                    ) { backStack ->
                        val slug = backStack.arguments?.getString("slug").orEmpty()
                        CategoryDetailScreen(
                            slug = slug,
                            servicesState = activeServicesState,
                            favorites = favorites,
                            onBack = { navController.popBackStack() },
                            onToggleFavorite = viewModel::toggleFavorite,
                            onServiceClick = { id -> navController.navigate("servico/$id") },
                            onPublishInCategory = { navController.navigate(Routes.CREATE_SERVICE) }
                        )
                    }

                    composable(
                        route = Routes.SERVICE_DETAIL,
                        arguments = listOf(navArgument("serviceId") { type = NavType.StringType })
                    ) { backStack ->
                        val serviceId = backStack.arguments?.getString("serviceId").orEmpty()
                        ServiceDetailScreen(
                            serviceId = serviceId,
                            currentUserId = currentUserId,
                            servicesState = activeServicesState,
                            myServicesState = myServicesState,
                            reviewsState = publicReviewsState,
                            favorites = favorites,
                            isActionLoading = isActionLoading,
                            onBack = { navController.popBackStack() },
                            onViewRecorded = viewModel::recordServiceView,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onProviderClick = { uid ->
                                viewModel.inspectUserPortfolio(uid)
                                navController.navigate("profissional/$uid")
                            },
                            onChatClick = { srv ->
                                viewModel.openConversationWith(srv.providerId, srv.providerName, srv) { convId ->
                                    navController.navigate("chat/$convId")
                                }
                            },
                            onSubmitOrder = { srv, req, days ->
                                viewModel.createOrder(srv, req, days) {
                                    navigateToTab(Routes.ORDERS)
                                }
                            },
                            onSubmitReport = { type, id, cat, desc -> viewModel.createReport(type, id, cat, desc) },
                            onReportReview = viewModel::reportReview,
                            onOtherServiceClick = { id -> navController.navigate("servico/$id") }
                        )
                    }

                    composable(
                        route = Routes.PUBLIC_PROFILE,
                        arguments = listOf(navArgument("userId") { type = NavType.StringType })
                    ) { backStack ->
                        val uid = backStack.arguments?.getString("userId").orEmpty()
                        PublicProfileScreen(
                            targetUserId = uid,
                            currentUserId = currentUserId,
                            profilesState = activeProfilesState,
                            servicesState = activeServicesState,
                            reviewsState = publicReviewsState,
                            portfolioState = inspectedPortfolioState,
                            favorites = favorites,
                            onBack = { navController.popBackStack() },
                            onChatUser = { prof ->
                                viewModel.openConversationWith(prof.userId, prof.fullName) { convId ->
                                    navController.navigate("chat/$convId")
                                }
                            },
                            onServiceClick = { id -> navController.navigate("servico/$id") },
                            onToggleFavorite = viewModel::toggleFavorite,
                            onReportUser = { id, cat, desc ->
                                viewModel.createReport(com.example.data.model.ReportTargetType.USER, id, cat, desc)
                            }
                        )
                    }

                    composable(Routes.ORDERS) {
                        OrdersScreen(
                            currentUserId = currentUserId,
                            ordersState = ordersState,
                            orderHistoryState = orderHistoryState,
                            onTransitionStatus = viewModel::transitionOrderStatus,
                            onSelectOrderForHistory = viewModel::selectOrderForHistory,
                            onOpenChat = { otherId, otherName ->
                                viewModel.openConversationWith(otherId, otherName) { convId ->
                                    navController.navigate("chat/$convId")
                                }
                            },
                            onSubmitReview = { order, q, c, p, o, comment ->
                                viewModel.submitReview(order, q, c, p, o, comment)
                            },
                            onExploreServices = { navigateToTab(Routes.EXPLORE) }
                        )
                    }

                    composable(Routes.MESSAGES) {
                        ConversationsScreen(
                            currentUserId = currentUserId,
                            conversationsState = conversationsState,
                            onOpenConversation = { conv -> navController.navigate("chat/${conv.id}") },
                            onExploreServices = { navigateToTab(Routes.EXPLORE) }
                        )
                    }

                    composable(
                        route = Routes.CHAT,
                        arguments = listOf(navArgument("conversationId") { type = NavType.StringType })
                    ) { backStack ->
                        val convId = backStack.arguments?.getString("conversationId").orEmpty()
                        ChatScreen(
                            conversationId = convId,
                            currentUserId = currentUserId,
                            conversationsState = conversationsState,
                            messagesState = messagesState,
                            onBack = { navController.popBackStack() },
                            onSelectConversation = viewModel::selectConversation,
                            onMarkRead = viewModel::markConversationRead,
                            onSendMessage = viewModel::sendMessage,
                            onReportMessage = { msgId, cat, desc ->
                                viewModel.createReport(com.example.data.model.ReportTargetType.MESSAGE, msgId, cat, desc)
                            }
                        )
                    }

                    composable(Routes.DASHBOARD) {
                        DashboardScreen(
                            currentUserId = currentUserId,
                            isAdmin = viewModel.isAdmin,
                            profileState = myProfileState,
                            myServicesState = myServicesState,
                            ordersState = ordersState,
                            favorites = favorites,
                            reviewsState = publicReviewsState,
                            notifications = notifications,
                            skillScore = skillScore,
                            onNavigate = { route ->
                                if (route == "sobre") navController.navigate("institucional/sobre")
                                else navController.navigate(route)
                            }
                        )
                    }

                    composable(Routes.MY_PROFILE) {
                        MyProfileAndPortfolioScreen(
                            profileState = myProfileState,
                            portfolioState = myPortfolioState,
                            isSaving = isActionLoading,
                            onBack = { navController.popBackStack() },
                            onSaveProfile = { name, user, role, bio, loc, skills, cats, photo ->
                                viewModel.saveProfile(name, user, role, bio, loc, skills, cats, photo)
                            },
                            onAddPortfolioItem = { title, desc, cat, img, link ->
                                viewModel.addPortfolioItem(title, desc, cat, img, link)
                            },
                            onDeletePortfolioItem = viewModel::deletePortfolioItem
                        )
                    }

                    composable(Routes.MY_SERVICES) {
                        MyServicesScreen(
                            myServicesState = myServicesState,
                            onBack = { navController.popBackStack() },
                            onCreateService = { navController.navigate(Routes.CREATE_SERVICE) },
                            onEditService = { id -> navController.navigate("dashboard/servicos/editar/$id") },
                            onTogglePause = viewModel::toggleServicePause,
                            onDeleteService = viewModel::deleteService,
                            onViewService = { id -> navController.navigate("servico/$id") }
                        )
                    }

                    composable(Routes.CREATE_SERVICE) {
                        CreateEditServiceScreen(
                            editingService = null,
                            isSaving = isActionLoading,
                            onBack = { navController.popBackStack() },
                            onPublish = { t, d, c, s, img, p, bt, days, info, tags ->
                                viewModel.publishService(t, d, c, s, img, p, bt, days, info, tags) {
                                    navController.popBackStack()
                                }
                            },
                            onUpdate = { _, _, _, _, _, _, _, _, _, _, _, _ -> }
                        )
                    }

                    composable(
                        route = Routes.EDIT_SERVICE,
                        arguments = listOf(navArgument("serviceId") { type = NavType.StringType })
                    ) { backStack ->
                        val srvId = backStack.arguments?.getString("serviceId").orEmpty()
                        val editing = (myServicesState as? UiState.Success)?.data?.firstOrNull { it.id == srvId }
                        CreateEditServiceScreen(
                            editingService = editing,
                            isSaving = isActionLoading,
                            onBack = { navController.popBackStack() },
                            onPublish = { _, _, _, _, _, _, _, _, _, _ -> },
                            onUpdate = { id, t, d, c, s, img, p, bt, days, info, tags, st ->
                                viewModel.updateService(id, t, d, c, s, img, p, bt, days, info, tags, st) {
                                    navController.popBackStack()
                                }
                            }
                        )
                    }

                    composable(Routes.FAVORITES) {
                        FavoritesScreen(
                            favorites = favorites,
                            onBack = { navController.popBackStack() },
                            onServiceClick = { id -> navController.navigate("servico/$id") },
                            onRemoveFavorite = { fav ->
                                viewModel.toggleFavorite(
                                    com.example.data.model.ServiceListing(
                                        id = fav.serviceId,
                                        title = fav.serviceTitle,
                                        categoryId = fav.categoryId,
                                        priceBrl = fav.priceBrl,
                                        providerName = fav.providerName
                                    ),
                                    isFav = true
                                )
                            },
                            onExplore = { navigateToTab(Routes.EXPLORE) }
                        )
                    }

                    composable(Routes.REVIEWS) {
                        ReviewsScreen(
                            currentUserId = currentUserId,
                            reviewsState = publicReviewsState,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.SKILLSCORE) {
                        SkillScoreScreen(
                            skillScore = skillScore,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.NOTIFICATIONS) {
                        NotificationsScreen(
                            notifications = notifications,
                            onBack = { navController.popBackStack() },
                            onMarkRead = viewModel::markNotificationRead
                        )
                    }

                    composable(Routes.PLANS) {
                        PlansScreen(
                            currentProfile = currentProfile,
                            subscriptions = subscriptions,
                            platformConfig = platformConfig,
                            isLoading = isActionLoading,
                            onBack = { navController.popBackStack() },
                            onSelectPlan = viewModel::requestPlan
                        )
                    }

                    composable(Routes.SETTINGS) {
                        SettingsScreen(
                            profile = currentProfile,
                            privateAccount = privateAccount,
                            onBack = { navController.popBackStack() },
                            onSwitchRole = { role: RoleMode ->
                                currentProfile?.let { p ->
                                    viewModel.saveProfile(
                                        p.fullName,
                                        p.username,
                                        role,
                                        p.bio.orEmpty(),
                                        p.location.orEmpty(),
                                        p.skills,
                                        p.categories,
                                        p.photoUrl
                                    )
                                }
                            },
                            onUpdateNotifications = viewModel::updateNotificationPrefs,
                            onOpenInstitutional = { sec -> navController.navigate("institucional/$sec") },
                            onSignOut = {
                                GoogleAuthHelper.signOut(credentialManager, scope)
                            }
                        )
                    }

                    composable(
                        route = Routes.INSTITUTIONAL,
                        arguments = listOf(navArgument("section") { type = NavType.StringType })
                    ) { backStack ->
                        val section = backStack.arguments?.getString("section").orEmpty()
                        InstitutionalInfoScreen(
                            section = section,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.ADMIN) {
                        if (viewModel.isAdmin) {
                            AdminPanelScreen(
                                usersState = adminUsersState,
                                servicesState = adminServicesState,
                                ordersState = adminOrdersState,
                                reportsState = adminReportsState,
                                logsState = adminLogsState,
                                onBack = { navController.popBackStack() },
                                onToggleVerifyUser = viewModel::adminToggleVerify,
                                onToggleSuspendUser = viewModel::adminToggleSuspend,
                                onModerateService = viewModel::adminModerateService,
                                onResolveReport = viewModel::adminResolveReport
                            )
                        } else {
                            InstitutionalInfoScreen(
                                section = "ajuda",
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
