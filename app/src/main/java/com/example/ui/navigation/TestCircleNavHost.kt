package com.example.ui.navigation

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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
import com.example.auth.GoogleSignInHelper
import com.example.data.local.PreferencesManager
import com.example.data.local.ThemeMode
import com.example.data.local.UserPreferences
import com.example.data.local.db.TestCircleDao
import com.example.data.local.db.TestCircleDatabase
import com.example.data.model.NotificationType
import com.example.data.model.ReportTargetType
import com.example.data.model.UserAccount
import com.example.data.remote.FirebaseConfigHelper
import com.example.data.repository.AppRepository
import com.example.data.repository.CommunityRepository
import com.example.data.repository.PackRepository
import com.example.data.repository.UserRepository
import com.example.notifications.NotificationHelper
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.TestCircleBottomBar
import com.example.ui.components.TestCircleNavRail
import com.example.ui.i18n.ActiveLanguageHolder
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalLocalizedExtras
import com.example.ui.i18n.appStringsForCode
import com.example.ui.i18n.localizedExtrasForCode
import com.example.util.WorldLanguages
import java.util.Locale
import com.example.ui.screens.apps.AddEditAppScreen
import com.example.ui.screens.apps.MyAppsScreen
import com.example.ui.screens.auth.AuthScreen
import com.example.ui.screens.auth.FirebaseSetupRequiredScreen
import com.example.ui.screens.auth.GroupOnboardingWizardScreen
import com.example.ui.screens.auth.LanguageSelectionScreen
import com.example.ui.screens.auth.OnboardingScreen
import com.example.ui.screens.auth.ProfileSetupScreen
import com.example.ui.screens.auth.SplashScreen
import com.example.ui.screens.community.MemberProfileScreen
import com.example.ui.screens.community.NotificationsScreen
import com.example.ui.screens.community.PackChatScreen
import com.example.ui.screens.community.SparksHistoryScreen
import com.example.ui.screens.community.TrustScoreScreen
import com.example.ui.screens.home.AppDetailScreen
import com.example.ui.screens.home.HomeScreen
import com.example.ui.screens.home.QuickAppsScreen
import com.example.ui.screens.info.BlockedUsersScreen
import com.example.ui.screens.info.CommunityGuidelinesScreen
import com.example.ui.screens.info.ContactSupportScreen
import com.example.ui.screens.info.FaqScreen
import com.example.ui.screens.info.PrivacyPolicyScreen
import com.example.ui.screens.info.ReportIssueScreen
import com.example.ui.screens.info.TermsScreen
import com.example.ui.screens.packs.DailyCheckInScreen
import com.example.ui.screens.packs.PackDetailScreen
import com.example.ui.screens.packs.PacksScreen
import com.example.ui.screens.packs.TestingReportScreen
import com.example.ui.screens.profile.EditProfileScreen
import com.example.ui.screens.profile.ProfileScreen
import com.example.ui.screens.profile.SettingsScreen
import com.example.ui.theme.TestCircleTheme
import com.example.ui.viewmodel.AppDetailViewModel
import com.example.ui.viewmodel.ChatViewModel
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.MemberProfileViewModel
import com.example.ui.viewmodel.PackDetailViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

@Composable
fun TestCircleAppRoot() {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()

    val preferencesManager = remember(appContext) { PreferencesManager(appContext) }
    val initialPrefs = remember(preferencesManager) { preferencesManager.currentInitialPreferences() }
    val preferences by preferencesManager.preferencesFlow.collectAsStateWithLifecycle(initialValue = initialPrefs)

    LaunchedEffect(preferences.languageCode) {
        ActiveLanguageHolder.set(preferences.languageCode)
        runCatching { Locale.setDefault(Locale.forLanguageTag(preferences.languageCode)) }
    }

    val darkTheme = when (preferences.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> androidx.compose.foundation.isSystemInDarkTheme()
    }

    var configRefreshTick by remember { mutableStateOf(0) }
    val firebaseStatus = remember(appContext, configRefreshTick) {
        FirebaseConfigHelper.inspect(appContext)
    }

    var currentUser by remember(firebaseStatus.isConfigured) {
        mutableStateOf<FirebaseUser?>(
            if (firebaseStatus.isConfigured) runCatching { Firebase.auth.currentUser }.getOrNull()
            else null
        )
    }
    DisposableEffect(firebaseStatus.isConfigured) {
        if (!firebaseStatus.isConfigured) {
            onDispose { }
        } else {
            val auth = Firebase.auth
            val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                currentUser = firebaseAuth.currentUser
            }
            auth.addAuthStateListener(listener)
            onDispose { auth.removeAuthStateListener(listener) }
        }
    }

    var showSplash by rememberSaveable { mutableStateOf(true) }

    val appStrings = remember(preferences.languageCode) {
        appStringsForCode(preferences.languageCode)
    }
    val localizedExtras = remember(preferences.languageCode) {
        localizedExtrasForCode(preferences.languageCode)
    }

    TestCircleTheme(darkTheme = darkTheme) {
        CompositionLocalProvider(
            LocalAppStrings provides appStrings,
            LocalLocalizedExtras provides localizedExtras
        ) {
            when {
                showSplash -> {
                    SplashScreen(onSplashFinished = { showSplash = false })
                }

                !firebaseStatus.isConfigured -> {
                    FirebaseSetupRequiredScreen(
                        missingItems = firebaseStatus.missingItems,
                        onRetryCheck = { configRefreshTick++ }
                    )
                }

                !preferences.languageSelected -> {
                    LanguageSelectionScreen(
                        initialLanguageCode = preferences.languageCode,
                        onLanguageSelected = { code ->
                            scope.launch {
                                preferencesManager.setLanguageCode(code)
                                WorldLanguages.applyAppLocale(context, code)
                            }
                        }
                    )
                }

                !preferences.onboardingCompleted -> {
                    OnboardingScreen(
                        onComplete = {
                            scope.launch { preferencesManager.setOnboardingCompleted(true) }
                        }
                    )
                }

                currentUser == null -> {
                    UnauthenticatedNavHost()
                }

                else -> {
                    val firebaseUser = currentUser!!
                    val uid = firebaseUser.uid
                    key(uid) {
                        AuthenticatedAppTree(
                            firebaseUser = firebaseUser,
                            preferencesManager = preferencesManager,
                            preferences = preferences
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UnauthenticatedNavHost() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = "auth") {
        composable("auth") {
            AuthScreen(
                onAuthSuccess = {},
                onOpenPrivacyPolicy = { navController.navigate("privacy_policy") },
                onOpenTerms = { navController.navigate("terms") }
            )
        }
        composable("privacy_policy") {
            PrivacyPolicyScreen(onBackClick = { navController.popBackStack() })
        }
        composable("terms") {
            TermsScreen(onBackClick = { navController.popBackStack() })
        }
    }
}

@Composable
private fun AuthenticatedAppTree(
    firebaseUser: FirebaseUser,
    preferencesManager: PreferencesManager,
    preferences: UserPreferences
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val db = remember(appContext) {
        FirebaseConfigHelper.getFirestore(appContext)
    }
    val localDao = remember(appContext) {
        TestCircleDatabase.getInstance(appContext).testCircleDao()
    }
    val userRepository = remember(db) { UserRepository(db) }
    val appRepository = remember(db, localDao) { AppRepository(db, Firebase.auth, localDao) }
    val packRepository = remember(db, localDao) { PackRepository(db, Firebase.auth, localDao) }
    val communityRepository = remember(db) { CommunityRepository(db) }

    val uid = firebaseUser.uid
    val mainViewModel: MainViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                MainViewModel(
                    currentUserId = uid,
                    userRepository = userRepository,
                    appRepository = appRepository,
                    packRepository = packRepository,
                    communityRepository = communityRepository,
                    preferencesManager = preferencesManager,
                    localDao = localDao
                )
            }
        }
    )

    val userAccountState by mainViewModel.userAccount.collectAsStateWithLifecycle()

    LaunchedEffect(uid, (userAccountState as? UiState.Success)?.data != null) {
        if ((userAccountState as? UiState.Success)?.data != null) {
            NotificationHelper.syncFcmTokenSafely(appContext, db)
        }
    }

    val s = LocalAppStrings.current
    when (val accountState = userAccountState) {
        is UiState.Loading -> {
            LoadingStateView(s.loadingProfile)
        }

        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    ErrorStateView(message = accountState.message)
                    OutlinedButton(
                        onClick = { GoogleSignInHelper.signOut(credentialManager, scope) }
                    ) {
                        Text(s.signOut)
                    }
                }
            }
        }

        is UiState.Success -> {
            val account = accountState.data
            if (account == null) {
                val setupNav = rememberNavController()
                NavHost(navController = setupNav, startDestination = "profile_setup") {
                    composable("profile_setup") {
                        ProfileSetupScreen(
                            initialName = firebaseUser.displayName.orEmpty(),
                            email = firebaseUser.email.orEmpty(),
                            avatarUrl = firebaseUser.photoUrl?.toString().orEmpty(),
                            onSubmitProfile = { name, bio, ageConfirmed, privacyAccepted ->
                                mainViewModel.createInitialProfile(
                                    displayName = name,
                                    email = firebaseUser.email.orEmpty(),
                                    avatarUrl = firebaseUser.photoUrl?.toString().orEmpty(),
                                    bio = bio,
                                    ageConfirmed18Plus = ageConfirmed,
                                    privacyConsentAccepted = privacyAccepted
                                )
                            },
                            onSignOut = { GoogleSignInHelper.signOut(credentialManager, scope) },
                            onOpenPrivacyPolicy = { setupNav.navigate("privacy_policy") },
                            onOpenTerms = { setupNav.navigate("terms") }
                        )
                    }
                    composable("privacy_policy") {
                        PrivacyPolicyScreen(onBackClick = { setupNav.popBackStack() })
                    }
                    composable("terms") {
                        TermsScreen(onBackClick = { setupNav.popBackStack() })
                    }
                }
            } else if (!account.onboardingComplete) {
                GroupOnboardingWizardScreen(
                    userEmail = account.email.ifBlank { firebaseUser.email.orEmpty() },
                    onCompleteOnboarding = { mainViewModel.completeGroupOnboarding() },
                    onSignOut = { GoogleSignInHelper.signOut(credentialManager, scope) }
                )
            } else {
                MainAuthenticatedScaffold(
                    uid = uid,
                    userAccount = account,
                    preferences = preferences,
                    preferencesManager = preferencesManager,
                    mainViewModel = mainViewModel,
                    userRepository = userRepository,
                    appRepository = appRepository,
                    packRepository = packRepository,
                    communityRepository = communityRepository,
                    localDao = localDao,
                    onSignOut = { GoogleSignInHelper.signOut(credentialManager, scope) }
                )
            }
        }
    }
}

@Composable
private fun MainAuthenticatedScaffold(
    uid: String,
    userAccount: UserAccount,
    preferences: UserPreferences,
    preferencesManager: PreferencesManager,
    mainViewModel: MainViewModel,
    userRepository: UserRepository,
    appRepository: AppRepository,
    packRepository: PackRepository,
    communityRepository: CommunityRepository,
    localDao: TestCircleDao,
    onSignOut: () -> Unit
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    val publishedAppsState by mainViewModel.publishedApps.collectAsStateWithLifecycle()
    val appStatsState by mainViewModel.appStats.collectAsStateWithLifecycle()
    val myAppsState by mainViewModel.myApps.collectAsStateWithLifecycle()
    val availablePacksState by mainViewModel.availablePacks.collectAsStateWithLifecycle()
    val myPacksState by mainViewModel.myPacks.collectAsStateWithLifecycle()
    val allPackMembersState by mainViewModel.allPackMembers.collectAsStateWithLifecycle()
    val notificationsState by mainViewModel.notifications.collectAsStateWithLifecycle()
    val sparksState by mainViewModel.sparksTransactions.collectAsStateWithLifecycle()
    val trustHistoryState by mainViewModel.trustHistory.collectAsStateWithLifecycle()
    val checkInsState by mainViewModel.allCheckIns.collectAsStateWithLifecycle()
    val feedbackState by mainViewModel.userFeedback.collectAsStateWithLifecycle()
    val blockedUsersState by mainViewModel.blockedUsers.collectAsStateWithLifecycle()
    val myReportsState by mainViewModel.myReports.collectAsStateWithLifecycle()
    val homeTestProgressMap by mainViewModel.homeTestProgress.collectAsStateWithLifecycle()
    val currentAppsLimit by mainViewModel.publishedAppsLimit.collectAsStateWithLifecycle()
    val actionMessage by mainViewModel.actionMessage.collectAsStateWithLifecycle()

    LaunchedEffect(uid) {
        mainViewModel.runAppIntegrityAndBlueTickSync(appContext, force = true)
    }

    DisposableEffect(lifecycleOwner, uid) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                mainViewModel.runAppIntegrityAndBlueTickSync(appContext)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationsList = (notificationsState as? UiState.Success)?.data.orEmpty()
    val hasUnreadGroupNotifications = remember(notificationsList) {
        notificationsList.any { notif ->
            !notif.readFlag && NotificationType.fromString(notif.type) in setOf(
                NotificationType.NEW_PACK,
                NotificationType.PACK_MEMBERSHIP,
                NotificationType.PACK_STARTING,
                NotificationType.PACK_STARTED,
                NotificationType.PACK_COMPLETED,
                NotificationType.DAILY_REMINDER,
                NotificationType.NEW_TESTER,
                NotificationType.GROUP_KICK_VIOLATION
            )
        }
    }

    LaunchedEffect(actionMessage) {
        val msg = actionMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            mainViewModel.clearActionMessage()
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val topLevelRoutes = remember { setOf("home", "packs", "my_apps", "profile") }
    val showTopLevelNav = currentRoute in topLevelRoutes

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (showTopLevelNav && useNavRail) {
                TestCircleNavRail(
                    currentRoute = currentRoute,
                    showGroupsBadge = hasUnreadGroupNotifications,
                    onSelectRoute = navigateToTab
                )
            }

            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (showTopLevelNav && !useNavRail) {
                        TestCircleBottomBar(
                            currentRoute = currentRoute,
                            showGroupsBadge = hasUnreadGroupNotifications,
                            onSelectRoute = navigateToTab
                        )
                    }
                }
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = "home",
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    composable("home") {
                        HomeScreen(
                            currentUserId = uid,
                            userAccount = userAccount,
                            publishedAppsState = publishedAppsState,
                            sparksTransactionsState = sparksState,
                            notificationsState = notificationsState,
                            appStatsState = appStatsState,
                            homeTestProgressMap = homeTestProgressMap,
                            initialCategoryFilter = preferences.homeCategoryFilter,
                            onCategoryFilterChanged = { mainViewModel.setHomeCategoryFilter(it) },
                            currentAppsLimit = currentAppsLimit,
                            onLoadMoreApps = { mainViewModel.loadMorePublishedApps() },
                            onOpenNotifications = { navController.navigate("notifications") },
                            onOpenSparks = { navController.navigate("sparks_history") },
                            onOpenAppDetails = { appId -> navController.navigate("app_details/$appId") },
                            onOpenAddApp = { navController.navigate("add_app") },
                            onVerifyStep1Installed = { app -> mainViewModel.verifyHomeAppStep1Installed(appContext, app) },
                            onStartStep2Session = { app -> mainViewModel.startHomeAppStep2Session(appContext, app) },
                            onRefreshStep2Timer = { app -> mainViewModel.refreshHomeAppStep2Timer(appContext, app) },
                            onVerifyReviewScreenshot = { app, uri -> mainViewModel.verifyReviewScreenshot(appContext, app, uri) },
                            onCompleteStep3Review = { app -> mainViewModel.completeHomeAppStep3Review(appContext, app) },
                            onTestAppNow = { app -> mainViewModel.recordAppInstall(app, null) }
                        )
                    }

                    composable(
                        route = "quick_apps?query={query}&category={category}",
                        arguments = listOf(
                            navArgument("query") { type = NavType.StringType; defaultValue = "" },
                            navArgument("category") { type = NavType.StringType; defaultValue = "All Apps" }
                        )
                    ) { backStack ->
                        val q = backStack.arguments?.getString("query").orEmpty()
                        val cat = backStack.arguments?.getString("category").orEmpty()
                        QuickAppsScreen(
                            initialQuery = q,
                            initialCategory = cat,
                            appsState = publishedAppsState,
                            onBackClick = { navController.popBackStack() },
                            onOpenAppDetails = { appId -> navController.navigate("app_details/$appId") },
                            onOpenAddApp = { navController.navigate("add_app") }
                        )
                    }

                    composable(
                        route = "app_details/{appId}?packId={packId}",
                        arguments = listOf(
                            navArgument("appId") { type = NavType.StringType },
                            navArgument("packId") { type = NavType.StringType; defaultValue = "" }
                        )
                    ) { backStack ->
                        val appId = backStack.arguments?.getString("appId").orEmpty()
                        val packIdArg = backStack.arguments?.getString("packId").orEmpty()
                        val detailVm: AppDetailViewModel = viewModel(
                            key = "${uid}_app_$appId",
                            factory = viewModelFactory {
                                initializer { AppDetailViewModel(appId, appRepository) }
                            }
                        )
                        val appState by detailVm.app.collectAsStateWithLifecycle()
                        val appFeedbackState by detailVm.feedback.collectAsStateWithLifecycle()

                        AppDetailScreen(
                            currentUserId = uid,
                            currentUserName = userAccount.displayName,
                            packId = packIdArg,
                            appState = appState,
                            feedbackState = appFeedbackState,
                            myPacksState = myPacksState,
                            allPackMembersState = allPackMembersState,
                            homeTestProgressMap = homeTestProgressMap,
                            onBackClick = { navController.popBackStack() },
                            onOpenDeveloperProfile = { devId -> navController.navigate("member_profile/$devId") },
                            onOpenReportIssue = { type, id ->
                                navController.navigate("report_issue?targetType=${type.name}&targetId=${Uri.encode(id)}")
                            },
                            onOpenAppDetails = { targetAppId, pId ->
                                val route = if (pId.isNotBlank()) {
                                    "app_details/$targetAppId?packId=${Uri.encode(pId)}"
                                } else {
                                    "app_details/$targetAppId"
                                }
                                navController.navigate(route)
                            },
                            onRecordInstall = { app, pId -> mainViewModel.recordAppInstall(app, pId) },
                            onVerifyStep1Installed = { app -> mainViewModel.verifyHomeAppStep1Installed(appContext, app) },
                            onStartStep2Session = { app -> mainViewModel.startHomeAppStep2Session(appContext, app) },
                            onRefreshStep2Timer = { app -> mainViewModel.refreshHomeAppStep2Timer(appContext, app) },
                            onVerifyReviewScreenshot = { app, uri -> mainViewModel.verifyReviewScreenshot(appContext, app, uri) },
                            onCompleteStep3Review = { app -> mainViewModel.completeHomeAppStep3Review(appContext, app) },
                            onCreatePackForApp = { app, title -> mainViewModel.createTestingPack(app, title) },
                            onPackCreated = { newPackId -> navController.navigate("pack_details/$newPackId") }
                        )
                    }

                    composable("my_apps") {
                        MyAppsScreen(
                            userSparksBalance = userAccount.sparksBalance,
                            userEmail = userAccount.email,
                            myAppsState = myAppsState,
                            myPacksState = myPacksState,
                            onAddApp = { navController.navigate("add_app") },
                            onEditApp = { appId -> navController.navigate("edit_app/$appId") },
                            onDeleteApp = { appId -> mainViewModel.deleteApp(appId) },
                            onViewDetails = { appId -> navController.navigate("app_details/$appId") },
                            onListAppFreePlan = { app -> mainViewModel.listAppInQuickAppsFreePlan(app) }
                        )
                    }

                    composable("add_app") {
                        AddEditAppScreen(
                            existingApp = null,
                            defaultDeveloperName = userAccount.displayName,
                            onBackClick = { navController.popBackStack() },
                            onSaveApp = { appName, devName, pkg, url, desc, cat, instr, contact, icon, iconUrl, status, requiresLogin, loginEmail, loginPass, setupDone ->
                                mainViewModel.submitApp(
                                    appName = appName,
                                    developerName = devName,
                                    packageName = pkg,
                                    playStoreUrl = url,
                                    description = desc,
                                    category = cat,
                                    testingInstructions = instr,
                                    testingContact = contact,
                                    iconBase64 = icon,
                                    iconUrl = iconUrl,
                                    status = status,
                                    requiresTestLogin = requiresLogin,
                                    testLoginEmail = loginEmail,
                                    testLoginPassword = loginPass,
                                    playConsoleSetupCompleted = setupDone
                                )
                            }
                        )
                    }

                    composable(
                        route = "edit_app/{appId}",
                        arguments = listOf(navArgument("appId") { type = NavType.StringType })
                    ) { backStack ->
                        val appId = backStack.arguments?.getString("appId").orEmpty()
                        val existingApp = (myAppsState as? UiState.Success)?.data?.firstOrNull { it.id == appId }
                        AddEditAppScreen(
                            existingApp = existingApp,
                            defaultDeveloperName = userAccount.displayName,
                            onBackClick = { navController.popBackStack() },
                            onSaveApp = { appName, devName, pkg, url, desc, cat, instr, contact, icon, iconUrl, status, requiresLogin, loginEmail, loginPass, setupDone ->
                                if (existingApp == null) {
                                    mainViewModel.submitApp(
                                        appName = appName,
                                        developerName = devName,
                                        packageName = pkg,
                                        playStoreUrl = url,
                                        description = desc,
                                        category = cat,
                                        testingInstructions = instr,
                                        testingContact = contact,
                                        iconBase64 = icon,
                                        iconUrl = iconUrl,
                                        status = status,
                                        requiresTestLogin = requiresLogin,
                                        testLoginEmail = loginEmail,
                                        testLoginPassword = loginPass,
                                        playConsoleSetupCompleted = setupDone
                                    )
                                } else {
                                    mainViewModel.updateApp(
                                        appId = existingApp.id,
                                        appName = appName,
                                        developerName = devName,
                                        packageName = pkg,
                                        playStoreUrl = url,
                                        description = desc,
                                        category = cat,
                                        testingInstructions = instr,
                                        testingContact = contact,
                                        iconBase64 = icon,
                                        iconUrl = iconUrl,
                                        status = status,
                                        requiresTestLogin = requiresLogin,
                                        testLoginEmail = loginEmail,
                                        testLoginPassword = loginPass,
                                        playConsoleSetupCompleted = setupDone
                                    ).map { existingApp.id }
                                }
                            }
                        )
                    }

                    composable("packs") {
                        PacksScreen(
                            currentUserId = uid,
                            userSparksBalance = userAccount.sparksBalance,
                            userEmail = userAccount.email,
                            availablePacksState = availablePacksState,
                            myPacksState = myPacksState,
                            myAppsState = myAppsState,
                            allPackMembersState = allPackMembersState,
                            hasUnreadGroupNotifications = hasUnreadGroupNotifications,
                            onOpenPackDetails = { packId -> navController.navigate("pack_details/$packId") },
                            onOpenTestingReport = { navController.navigate("testing_report") },
                            onOpenAddApp = { navController.navigate("add_app") },
                            onJoinQueueWithApp = { app -> mainViewModel.joinTestingQueue(app) }
                        )
                    }

                    composable(
                        route = "pack_details/{packId}",
                        arguments = listOf(navArgument("packId") { type = NavType.StringType })
                    ) { backStack ->
                        val packId = backStack.arguments?.getString("packId").orEmpty()
                        val packVm: PackDetailViewModel = viewModel(
                            key = "${uid}_pack_$packId",
                            factory = viewModelFactory {
                                initializer { PackDetailViewModel(packId, uid, packRepository, localDao) }
                            }
                        )
                        val packState by packVm.pack.collectAsStateWithLifecycle()
                        val membersState by packVm.members.collectAsStateWithLifecycle()
                        val packCheckInsState by packVm.userCheckIns.collectAsStateWithLifecycle()

                        PackDetailScreen(
                            currentUserId = uid,
                            userDisplayName = userAccount.displayName,
                            userAvatarUrl = userAccount.avatarUrl,
                            packState = packState,
                            membersState = membersState,
                            checkInsState = packCheckInsState,
                            onBackClick = { navController.popBackStack() },
                            onViewApp = { appId ->
                                navController.navigate("app_details/$appId?packId=${Uri.encode(packId)}")
                            },
                            onOpenDailyCheckIn = { pId, day -> navController.navigate("daily_checkin/$pId/$day") },
                            onOpenPackChat = { pId -> navController.navigate("pack_chat/$pId") },
                            onOpenMemberProfile = { memberId -> navController.navigate("member_profile/$memberId") },
                            onJoinPack = { name, avatar -> packVm.joinPack(name, avatar) },
                            onLeavePack = { pack -> packVm.leavePack(pack) },
                            onCancelPack = { packVm.cancelPack() }
                        )
                    }

                    composable(
                        route = "daily_checkin/{packId}/{dayNumber}",
                        arguments = listOf(
                            navArgument("packId") { type = NavType.StringType },
                            navArgument("dayNumber") { type = NavType.IntType }
                        )
                    ) { backStack ->
                        val packId = backStack.arguments?.getString("packId").orEmpty()
                        val dayNumber = backStack.arguments?.getInt("dayNumber") ?: 1
                        val packVm: PackDetailViewModel = viewModel(
                            key = "${uid}_pack_$packId",
                            factory = viewModelFactory {
                                initializer { PackDetailViewModel(packId, uid, packRepository, localDao) }
                            }
                        )
                        val packState by packVm.pack.collectAsStateWithLifecycle()
                        val packCheckInsState by packVm.userCheckIns.collectAsStateWithLifecycle()

                        DailyCheckInScreen(
                            dayNumber = dayNumber,
                            authorName = userAccount.displayName,
                            packState = packState,
                            userCheckInsState = packCheckInsState,
                            onBackClick = { navController.popBackStack() },
                            onSubmitCheckIn = { pack, appOwnerId, authorName, day, voluntary, func, usability, bugs, suggestions ->
                                packVm.submitCheckIn(
                                    pack = pack,
                                    appOwnerId = appOwnerId,
                                    authorName = authorName,
                                    dayNumber = day,
                                    voluntaryConfirmed = voluntary,
                                    functionalityNotes = func,
                                    usabilityFeedback = usability,
                                    bugsEncountered = bugs,
                                    suggestions = suggestions
                                )
                            }
                        )
                    }

                    composable("testing_report") {
                        TestingReportScreen(
                            myPacksState = myPacksState,
                            checkInsState = checkInsState,
                            feedbackState = feedbackState,
                            onBackClick = { navController.popBackStack() }
                        )
                    }

                    composable("sparks_history") {
                        SparksHistoryScreen(
                            userAccount = userAccount,
                            sparksState = sparksState,
                            onBackClick = { navController.popBackStack() }
                        )
                    }

                    composable("trust_score") {
                        TrustScoreScreen(
                            userAccount = userAccount,
                            trustHistoryState = trustHistoryState,
                            onBackClick = { navController.popBackStack() }
                        )
                    }

                    composable("notifications") {
                        NotificationsScreen(
                            notificationsState = notificationsState,
                            onBackClick = { navController.popBackStack() },
                            onMarkRead = { id -> mainViewModel.markNotificationRead(id) },
                            onMarkAllRead = { ids -> mainViewModel.markAllNotificationsRead(ids) },
                            onNavigateRelated = { type, relatedId ->
                                when (type) {
                                    NotificationType.NEW_FEEDBACK,
                                    NotificationType.NEW_TESTER -> {
                                        if (relatedId.isNotBlank()) navController.navigate("app_details/$relatedId")
                                    }
                                    NotificationType.SPARKS_EARNED -> {
                                        if (relatedId.isNotBlank()) {
                                            navController.navigate("app_details/$relatedId")
                                        } else {
                                            navController.navigate("sparks_history")
                                        }
                                    }
                                    NotificationType.UNINSTALL_WARNING -> navigateToTab("my_apps")
                                    NotificationType.GROUP_KICK_VIOLATION -> {
                                        if (relatedId.isNotBlank()) {
                                            navController.navigate("pack_details/$relatedId")
                                        } else {
                                            navigateToTab("packs")
                                        }
                                    }
                                    NotificationType.SECURITY_UPDATE -> navController.navigate("settings")
                                    else -> {
                                        if (relatedId.isNotBlank()) {
                                            navController.navigate("pack_details/$relatedId")
                                        } else {
                                            navigateToTab("packs")
                                        }
                                    }
                                }
                            }
                        )
                    }

                    composable(
                        route = "pack_chat/{packId}",
                        arguments = listOf(navArgument("packId") { type = NavType.StringType })
                    ) { backStack ->
                        val packId = backStack.arguments?.getString("packId").orEmpty()
                        val chatVm: ChatViewModel = viewModel(
                            key = "${uid}_chat_$packId",
                            factory = viewModelFactory {
                                initializer { ChatViewModel(packId, uid, communityRepository, preferencesManager) }
                            }
                        )
                        val packVm: PackDetailViewModel = viewModel(
                            key = "${uid}_pack_$packId",
                            factory = viewModelFactory {
                                initializer { PackDetailViewModel(packId, uid, packRepository, localDao) }
                            }
                        )
                        val chatRoomState by chatVm.chatRoom.collectAsStateWithLifecycle()
                        val messagesState by chatVm.messages.collectAsStateWithLifecycle()
                        val membersState by packVm.members.collectAsStateWithLifecycle()
                        val chatPrefs by chatVm.preferences.collectAsStateWithLifecycle()

                        PackChatScreen(
                            packId = packId,
                            currentUserId = uid,
                            currentUserName = userAccount.displayName,
                            chatRoomState = chatRoomState,
                            messagesState = messagesState,
                            membersState = membersState,
                            blockedUsersState = blockedUsersState,
                            isMuted = packId in chatPrefs.mutedRoomIds,
                            onToggleMute = { chatVm.toggleMuteRoom() },
                            onBackClick = { navController.popBackStack() },
                            onSendMessage = { senderName, text, memberUids ->
                                chatVm.sendMessage(senderName, text, memberUids)
                            },
                            onBlockUser = { userId, userName -> chatVm.blockUser(userId, userName) },
                            onReportMessage = { messageId ->
                                navController.navigate(
                                    "report_issue?targetType=${ReportTargetType.CHAT_MESSAGE.name}&targetId=${Uri.encode(messageId)}"
                                )
                            },
                            onOpenMemberProfile = { memberId -> navController.navigate("member_profile/$memberId") }
                        )
                    }

                    composable(
                        route = "member_profile/{memberId}",
                        arguments = listOf(navArgument("memberId") { type = NavType.StringType })
                    ) { backStack ->
                        val memberId = backStack.arguments?.getString("memberId").orEmpty()
                        val memberVm: MemberProfileViewModel = viewModel(
                            key = "${uid}_member_$memberId",
                            factory = viewModelFactory {
                                initializer { MemberProfileViewModel(memberId, userRepository, communityRepository) }
                            }
                        )
                        val memberState by memberVm.profile.collectAsStateWithLifecycle()

                        MemberProfileScreen(
                            currentUserId = uid,
                            profileState = memberState,
                            onBackClick = { navController.popBackStack() },
                            onBlockMember = { name -> memberVm.blockMember(name) },
                            onReportMember = { id ->
                                navController.navigate(
                                    "report_issue?targetType=${ReportTargetType.USER.name}&targetId=${Uri.encode(id)}"
                                )
                            }
                        )
                    }

                    composable("profile") {
                        ProfileScreen(
                            userAccount = userAccount,
                            currentLanguageCode = preferences.languageCode,
                            onEditProfile = { navController.navigate("edit_profile") },
                            onOpenSettings = { navController.navigate("settings") },
                            onOpenLanguagePicker = { navController.navigate("language_picker") },
                            onOpenNotifications = { navController.navigate("notifications") },
                            onOpenSparks = { navController.navigate("sparks_history") },
                            onOpenTrustScore = { navController.navigate("trust_score") },
                            onOpenTestingReport = { navController.navigate("testing_report") },
                            onOpenPrivacyPolicy = { navController.navigate("privacy_policy") },
                            onOpenTerms = { navController.navigate("terms") },
                            onOpenGuidelines = { navController.navigate("guidelines") },
                            onOpenFaq = { navController.navigate("faq") },
                            onOpenContactSupport = { navController.navigate("contact_support") },
                            onOpenReportIssue = {
                                navController.navigate(
                                    "report_issue?targetType=${ReportTargetType.OTHER.name}&targetId=general"
                                )
                            },
                            onLogout = onSignOut,
                            onDeleteAccount = { mainViewModel.deleteAccount() }
                        )
                    }

                    composable("edit_profile") {
                        EditProfileScreen(
                            userAccount = userAccount,
                            onBackClick = { navController.popBackStack() },
                            onSaveProfile = { name, bio, avatar ->
                                mainViewModel.updateProfile(name, bio, avatar)
                            }
                        )
                    }

                    composable("settings") {
                        SettingsScreen(
                            preferences = preferences,
                            onBackClick = { navController.popBackStack() },
                            onThemeModeChanged = { mainViewModel.setThemeMode(it) },
                            onLanguageChanged = { mainViewModel.setLanguageCode(it) },
                            onOpenLanguagePicker = { navController.navigate("language_picker") },
                            onNotificationToggle = { key, enabled ->
                                mainViewModel.setNotificationPreference(key, enabled)
                            },
                            onHideBioToggle = { mainViewModel.setHideBioFromPublic(it) },
                            onOpenBlockedUsers = { navController.navigate("blocked_users") },
                            onLogout = onSignOut,
                            onDeleteAccount = { mainViewModel.deleteAccount() }
                        )
                    }

                    composable("language_picker") {
                        LanguageSelectionScreen(
                            initialLanguageCode = preferences.languageCode,
                            onLanguageSelected = { code ->
                                scope.launch {
                                    preferencesManager.setLanguageCode(code)
                                    WorldLanguages.applyAppLocale(context, code)
                                    navController.popBackStack()
                                }
                            },
                            onBackClick = { navController.popBackStack() }
                        )
                    }

                    composable("blocked_users") {
                        BlockedUsersScreen(
                            blockedUsersState = blockedUsersState,
                            onBackClick = { navController.popBackStack() },
                            onUnblockUser = { blockedUid -> mainViewModel.unblockUser(blockedUid) }
                        )
                    }

                    composable(
                        route = "report_issue?targetType={targetType}&targetId={targetId}",
                        arguments = listOf(
                            navArgument("targetType") {
                                type = NavType.StringType
                                defaultValue = ReportTargetType.OTHER.name
                            },
                            navArgument("targetId") {
                                type = NavType.StringType
                                defaultValue = "general"
                            }
                        )
                    ) { backStack ->
                        val rawType = backStack.arguments?.getString("targetType") ?: ReportTargetType.OTHER.name
                        val parsedType = ReportTargetType.entries.firstOrNull { it.name == rawType }
                            ?: ReportTargetType.OTHER
                        val targetId = backStack.arguments?.getString("targetId").orEmpty()

                        ReportIssueScreen(
                            initialTargetType = parsedType,
                            initialTargetId = targetId,
                            myReportsState = myReportsState,
                            onBackClick = { navController.popBackStack() },
                            onSubmitReport = { type, id, reason, details ->
                                mainViewModel.submitReport(type, id, reason, details)
                            }
                        )
                    }

                    composable("faq") {
                        FaqScreen(onBackClick = { navController.popBackStack() })
                    }

                    composable("guidelines") {
                        CommunityGuidelinesScreen(onBackClick = { navController.popBackStack() })
                    }

                    composable("privacy_policy") {
                        PrivacyPolicyScreen(onBackClick = { navController.popBackStack() })
                    }

                    composable("terms") {
                        TermsScreen(onBackClick = { navController.popBackStack() })
                    }

                    composable("contact_support") {
                        ContactSupportScreen(
                            onBackClick = { navController.popBackStack() },
                            onOpenReportIssue = {
                                navController.navigate(
                                    "report_issue?targetType=${ReportTargetType.OTHER.name}&targetId=support"
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}
