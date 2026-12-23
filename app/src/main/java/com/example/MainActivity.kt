package com.example

import android.Manifest
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color as ComposeColor
import com.example.data.VoiceGender
import com.example.ui.theme.CardDark
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import androidx.compose.ui.platform.LocalDensity
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.ApiSetupScreen
import com.example.ui.AuraBorderOverlay
import com.example.ui.AuraControlScreen
import com.example.ui.BadgesAndShareScreen
import com.example.ui.ChatScreen
import com.example.ui.DailyQuizScreen
import com.example.ui.DeadlinesAndPocketScreen
import com.example.ui.ExamVivaPrepScreen
import com.example.ui.FocusTimerScreen
import com.example.ui.GoalsScreen
import com.example.ui.HomeScreen
import com.example.ui.KruzoBottomBar
import com.example.ui.KruzoViewModel
import com.example.ui.NeuralLensScreen
import com.example.ui.NotesScreen
import com.example.ui.OrbCustomScreen
import com.example.ui.PersonaScreen
import com.example.ui.PricingUpgradeSheet
import com.example.ui.PrivacyControlsScreen
import com.example.ui.PromptLibraryScreen
import com.example.ui.ProteinTrackerScreen
import com.example.ui.ReelScriptScreen
import com.example.ui.SettingsScreen
import com.example.ui.TodayLessonScreen
import com.example.ui.VoiceStudioScreen
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.firebase.AuthResult
import com.example.firebase.CloudAssistantConstants
import com.example.firebase.EmailOtpAuthHelper
import com.example.firebase.OtpSendResult
import com.example.firebase.RemoteAppConfig
import com.example.firebase.RemoteConfigConstants
import com.example.firebase.RemoteConfigRepository
import com.example.firebase.UserProfile
import com.example.firebase.UserRepository
import com.example.firebase.configureAppCheck
import com.example.legal.PrivacyPolicyContent
import com.example.legal.TermsOfServiceContent
import com.example.ui.AccountSettingsScreen
import com.example.ui.AdminConsoleScreen
import com.example.ui.AuthAccountViewModel
import com.example.ui.AuthScreen
import com.example.ui.CreativeStudioScreen
import com.example.ui.ForceUpdateScreen
import com.example.ui.LegalDocumentScreen
import com.example.ui.MaintenanceModeScreen
import com.example.ui.theme.BgAmoled
import com.example.ui.theme.KruzoTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {

    private val viewModel: KruzoViewModel by viewModels()
    private var pendingLaunchAction by mutableStateOf<String?>(null)
    private var pendingOverlayEnable = false
    private var showOverlayDisclosure by mutableStateOf(false)
    private var pendingVoiceAfterPermission = false

    private var showMicRationale by mutableStateOf(false)

    private val micPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && pendingVoiceAfterPermission) {
            pendingVoiceAfterPermission = false
            viewModel.triggerVoice()
        } else {
            pendingVoiceAfterPermission = false
            if (!granted) {
                Toast.makeText(
                    this,
                    "Microphone permission was denied. Enable it in Settings to use voice input.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check BEFORE setContent, ViewModels, or any Firebase call.
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        pendingLaunchAction = intent?.getStringExtra(EXTRA_LAUNCH_ACTION)

        setContent {
            val userRepo = remember { UserRepository(applicationContext) }
            val remoteRepo = remember { RemoteConfigRepository(applicationContext) }
            var remoteConfig by remember { mutableStateOf(remoteRepo.loadCachedOrDefault()) }
            val remoteStatus by remoteRepo.status.collectAsState()
            var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }
            var userProfile by remember { mutableStateOf<UserProfile?>(null) }
            var profileLoaded by remember { mutableStateOf(false) }
            var authLoading by remember { mutableStateOf(false) }
            var authError by remember { mutableStateOf<String?>(null) }
            var authStatus by remember { mutableStateOf<String?>(null) }
            var otpSentToEmail by remember { mutableStateOf<String?>(null) }
            var otpCooldownSeconds by remember { mutableStateOf(0) }
            var preAuthLegal by remember { mutableStateOf<String?>(null) }
            var useDarkTheme by remember { mutableStateOf(true) }
            val authScope = rememberCoroutineScope()
            val isVerifiedAdmin = RemoteConfigConstants.isVerifiedAdmin(currentUser)

            DisposableEffect(Unit) {
                val listener = FirebaseAuth.AuthStateListener { auth ->
                    currentUser = auth.currentUser
                    if (auth.currentUser == null) {
                        userProfile = null
                        profileLoaded = true
                    } else {
                        profileLoaded = false
                    }
                }
                Firebase.auth.addAuthStateListener(listener)
                onDispose { Firebase.auth.removeAuthStateListener(listener) }
            }

            // Observe Firestore profile for consent check
            LaunchedEffect(currentUser?.uid) {
                val uid = currentUser?.uid
                if (uid == null) {
                    userProfile = null
                    profileLoaded = true
                    return@LaunchedEffect
                }
                profileLoaded = false
                userRepo.observeProfile(uid).collect { prof ->
                    userProfile = prof
                    profileLoaded = true
                }
            }

            // Stream public remote-control config in real time for signed-in users
            LaunchedEffect(currentUser?.uid) {
                remoteRepo.observeRemoteConfig().collect { cfgUpdate ->
                    remoteConfig = cfgUpdate
                }
            }

            val cfg by viewModel.config.collectAsState()

            if (preAuthLegal != null) {
                BackHandler { preAuthLegal = null }
                KruzoTheme(palette = cfg.palette, fontStyle = cfg.fontStyle, darkTheme = useDarkTheme) {
                    LegalDocumentScreen(
                        document = if (preAuthLegal == "privacy") {
                            PrivacyPolicyContent.document
                        } else {
                            TermsOfServiceContent.document
                        },
                        externalUrl = if (preAuthLegal == "privacy") {
                            remoteConfig.privacyUrl
                        } else {
                            remoteConfig.termsUrl
                        },
                        onBack = { preAuthLegal = null }
                    )
                }
                return@setContent
            }

            val activeUser = currentUser
            if (activeUser != null && !profileLoaded) {
                KruzoTheme(palette = cfg.palette, fontStyle = cfg.fontStyle, darkTheme = useDarkTheme) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        CircularProgressIndicator()
                    }
                }
                return@setContent
            }

            if (activeUser == null || userProfile?.hasCompleteConsent != true) {
                KruzoTheme(palette = cfg.palette, fontStyle = cfg.fontStyle, darkTheme = useDarkTheme) {
                    AuthScreen(
                        existingSignedInUser = activeUser,
                        isLoading = authLoading,
                        errorMessage = authError,
                        statusMessage = authStatus,
                        otpSentToEmail = otpSentToEmail,
                        resendCooldownSeconds = otpCooldownSeconds,
                        isDarkTheme = useDarkTheme,
                        welcomeTitle = remoteConfig.welcomeTitle,
                        welcomeSubtitle = remoteConfig.welcomeSubtitle,
                        availableVoices = remoteConfig.availableVoices,
                        onSendEmailOtp = { email, _ ->
                            authError = null
                            authStatus = null
                            authLoading = true
                            authScope.launch {
                                when (val res = EmailOtpAuthHelper.sendOtp(email)) {
                                    is OtpSendResult.Sent -> {
                                        otpSentToEmail = EmailOtpAuthHelper.normalizeEmail(email)
                                        otpCooldownSeconds = res.cooldownSeconds
                                        authStatus = "OTP sent! Check your inbox and spam folder."
                                    }
                                    is OtpSendResult.Failed -> {
                                        authError = res.message
                                    }
                                }
                                authLoading = false
                            }
                        },
                        onVerifyEmailOtp = { email, code, ageBracket ->
                            authError = null
                            authStatus = null
                            authLoading = true
                            authScope.launch {
                                when (val res = EmailOtpAuthHelper.verifyOtpAndSignIn(email, code)) {
                                    is AuthResult.SignedIn -> {
                                        try {
                                            userRepo.saveProfileWithConsent(
                                                user = res.user,
                                                termsAccepted = true,
                                                voiceConsentAccepted = true,
                                                ageConfirmed = true,
                                                ageBracket = ageBracket
                                            )
                                            otpSentToEmail = null
                                            otpCooldownSeconds = 0
                                            currentUser = res.user
                                        } catch (e: Exception) {
                                            authError = "Verified email, but couldn't save consent. Check your connection and try again."
                                        }
                                    }
                                    is AuthResult.Cancelled -> Unit
                                    is AuthResult.Failed -> authError = res.message
                                }
                                authLoading = false
                            }
                        },
                        onChangeEmail = {
                            otpSentToEmail = null
                            otpCooldownSeconds = 0
                            authError = null
                            authStatus = null
                        },
                        onSaveConsentForCurrentUser = { ageBracket ->
                            val userForConsent = activeUser
                            if (userForConsent == null) {
                                authError = "Session expired. Please sign in again."
                            } else {
                                authError = null
                                authLoading = true
                                authScope.launch {
                                    try {
                                        userRepo.saveProfileWithConsent(
                                            user = userForConsent,
                                            termsAccepted = true,
                                            voiceConsentAccepted = true,
                                            ageConfirmed = true,
                                            ageBracket = ageBracket
                                        )
                                    } catch (e: Exception) {
                                        authError = "Couldn't save your consent. Please check your internet and try again."
                                    }
                                    authLoading = false
                                }
                            }
                        },
                        onSignOutCurrentUser = {
                            authScope.launch {
                                EmailOtpAuthHelper.signOut()
                                otpSentToEmail = null
                                otpCooldownSeconds = 0
                                authError = null
                                authStatus = null
                                currentUser = null
                                userProfile = null
                                profileLoaded = true
                            }
                        },
                        onOpenPrivacyPolicy = { preAuthLegal = "privacy" },
                        onOpenTermsOfService = { preAuthLegal = "terms" }
                    )
                }
                return@setContent
            }

            if (!isVerifiedAdmin && BuildConfig.VERSION_CODE < remoteConfig.minAppVersionCode) {
                KruzoTheme(palette = cfg.palette, fontStyle = cfg.fontStyle, darkTheme = useDarkTheme) {
                    ForceUpdateScreen(
                        minVersionCode = remoteConfig.minAppVersionCode,
                        currentVersionCode = BuildConfig.VERSION_CODE,
                        onSignOut = {
                            authScope.launch {
                                EmailOtpAuthHelper.signOut()
                                currentUser = null
                                userProfile = null
                                profileLoaded = true
                            }
                        }
                    )
                }
                return@setContent
            }

            if (!isVerifiedAdmin && remoteConfig.maintenanceMode) {
                KruzoTheme(palette = cfg.palette, fontStyle = cfg.fontStyle, darkTheme = useDarkTheme) {
                    MaintenanceModeScreen(
                        message = remoteConfig.maintenanceMessage,
                        onSignOut = {
                            authScope.launch {
                                EmailOtpAuthHelper.signOut()
                                currentUser = null
                                userProfile = null
                                profileLoaded = true
                            }
                        }
                    )
                }
                return@setContent
            }

            key(activeUser.uid) {
            val accountVm: AuthAccountViewModel = viewModel(
                key = activeUser.uid,
                factory = AuthAccountViewModel.factory(application, activeUser.uid)
            )
            val study by viewModel.studyState.collectAsState()
            val msgs by viewModel.messages.collectAsState()
            val notes by viewModel.notes.collectAsState()
            val promptTemplates by viewModel.promptTemplates.collectAsState()
            val focusStats by viewModel.focusStats.collectAsState()
            val goals by viewModel.goals.collectAsState()
            val habits by viewModel.habits.collectAsState()
            val breakingDownGoalId by viewModel.breakingDownGoalId.collectAsState()
            val activeFocusTarget by viewModel.activeFocusTarget.collectAsState()
            val listening by viewModel.isListening.collectAsState()
            val speaking by viewModel.isSpeaking.collectAsState()
            val thinking by viewModel.isThinking.collectAsState()
            val live by viewModel.liveConnected.collectAsState()
            val audioLevel by viewModel.audioLevel.collectAsState()
            val isVoiceMuted by viewModel.isVoiceMuted.collectAsState()
            val activeVoiceLabel by viewModel.activeVoiceLabel.collectAsState()
            val activeVoiceIsNeural by viewModel.activeVoiceIsNeural.collectAsState()
            val voicePackState by viewModel.voicePackState.collectAsState()
            val latestReply by viewModel.latestReply.collectAsState()
            val streamingReply by viewModel.streamingReply.collectAsState()
            val testState by viewModel.testState.collectAsState()
            val vaultUnlocked by viewModel.vaultUnlocked.collectAsState()

            val density = LocalDensity.current
            val isKeyboardOpen = WindowInsets.ime.getBottom(density) > 0
            var showPricingSheet by remember { mutableStateOf(false) }

            val scope = rememberCoroutineScope()
            val navController = rememberNavController()
            val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route ?: "main"
            val offlineNow = viewModel.isOfflineNow(cfg)
            val isVaultLocked = cfg.biometricLockEnabled && !vaultUnlocked

            val tabs = listOf("home", "chat", "lens", "settings")
            val pagerState = rememberPagerState { tabs.size }

            fun navigateTo(dest: String) {
                val tabIdx = tabs.indexOf(dest)
                if (tabIdx >= 0) {
                    if (currentRoute != "main") {
                        navController.popBackStack("main", inclusive = false)
                    }
                    scope.launch { pagerState.animateScrollToPage(tabIdx) }
                } else {
                    navController.navigate(dest)
                }
            }

            fun requestVoiceWithPermission() {
                if (!viewModel.engine.hasMicPermission()) {
                    showMicRationale = true
                } else {
                    viewModel.triggerVoice()
                }
            }

            // Handle deep actions from Home Widget, Quick Settings Tile, and Floating Orb
            LaunchedEffect(pendingLaunchAction) {
                when (pendingLaunchAction) {
                    "voice" -> {
                        navigateTo("home")
                        requestVoiceWithPermission()
                        pendingLaunchAction = null
                    }
                    "chat" -> {
                        navigateTo("chat")
                        pendingLaunchAction = null
                    }
                    "lens" -> {
                        navigateTo("lens")
                        pendingLaunchAction = null
                    }
                    "home" -> {
                        navigateTo("home")
                        pendingLaunchAction = null
                    }
                }
            }

            fun handleToggle(name: String, value: Boolean) {
                if (name == "overlay" && value && !Settings.canDrawOverlays(this@MainActivity)) {
                    showOverlayDisclosure = true
                    return
                }
                if (name == "overlay" && value && Build.VERSION.SDK_INT >= 33) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                if (name == "biometric" && value) {
                    promptBiometricAuth {
                        viewModel.setToggle("biometric", true)
                        viewModel.setVaultUnlocked(true)
                    }
                    return
                }
                viewModel.setToggle(name, value)
            }

            BackHandler(enabled = currentRoute == "main" && pagerState.currentPage != 0) {
                scope.launch { pagerState.animateScrollToPage(0) }
            }

            KruzoTheme(palette = cfg.palette, fontStyle = cfg.fontStyle, darkTheme = useDarkTheme) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Scaffold(
                        containerColor = BgAmoled,
                        contentWindowInsets = WindowInsets(0, 0, 0, 0)
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .windowInsetsPadding(WindowInsets.statusBars)
                                    .then(
                                        if (currentRoute == "main") {
                                            Modifier.imePadding()
                                        } else {
                                            Modifier.windowInsetsPadding(
                                                WindowInsets.navigationBars.union(WindowInsets.ime)
                                            )
                                        }
                                    )
                            ) {
                                NavHost(navController = navController, startDestination = "main") {
                                    composable("main") {
                                        HorizontalPager(
                                            state = pagerState,
                                            userScrollEnabled = !isKeyboardOpen,
                                            modifier = Modifier.fillMaxSize()
                                        ) { page ->
                                            when (page) {
                                                0 -> HomeScreen(
                                                    cfg = cfg,
                                                    study = study,
                                                    isListening = listening,
                                                    isSpeaking = speaking,
                                                    isThinking = thinking,
                                                    live = live,
                                                    offline = offlineNow,
                                                    audioLevel = audioLevel,
                                                    reply = latestReply,
                                                    noteCount = notes.size,
                                                    activeGoalCount = goals.count { !it.isCompleted },
                                                    focusMinutes = focusStats.totalMinutes,
                                                    isKeyboardOpen = isKeyboardOpen,
                                                    remoteConfig = remoteConfig,
                                                    isVerifiedAdmin = isVerifiedAdmin,
                                                    onMic = {
                                                        if (remoteConfig.voiceEnabled) {
                                                            requestVoiceWithPermission()
                                                        } else {
                                                            Toast.makeText(this@MainActivity, "Voice assistant is temporarily paused.", Toast.LENGTH_SHORT).show()
                                                        }
                                                    },
                                                    onStopSpeak = { viewModel.stopSpeaking() },
                                                    onSend = { viewModel.sendPrompt(it) },
                                                    onToggleVoiceGender = {
                                                        val next = if (cfg.voiceGender == VoiceGender.FEMALE) VoiceGender.MALE else VoiceGender.FEMALE
                                                        viewModel.setVoiceGender(next)
                                                        Toast.makeText(this@MainActivity, "${next.label} voice active", Toast.LENGTH_SHORT).show()
                                                    },
                                                    onHomeStyle = { viewModel.setHomeCompanionStyle(it) },
                                                    onBottomBarStyle = { viewModel.setBottomBarStyle(it) },
                                                    onOverlayStyle = { viewModel.setOverlayStyle(it) },
                                                    onApplyAllStyles = { viewModel.setAllCompanionStyles(it) },
                                                    onSaveOverlayName = {
                                                        viewModel.setOverlayCustomName(it)
                                                        Toast.makeText(this@MainActivity, "Overlay name updated", Toast.LENGTH_SHORT).show()
                                                    },
                                                    onToggleOverlay = { handleToggle("overlay", it) },
                                                    onRevealSurprise = { viewModel.revealDailySurprise() },
                                                    onNav = ::navigateTo,
                                                    onSetLanguage = { viewModel.setStudyLanguage(it) },
                                                    onOpenUpgrade = {
                                                        if (remoteConfig.billingEnabled) {
                                                            showPricingSheet = true
                                                        } else {
                                                            Toast.makeText(
                                                                this@MainActivity,
                                                                "Free Beta active — all features are unlocked right now!",
                                                                Toast.LENGTH_SHORT
                                                            ).show()
                                                        }
                                                    }
                                                )
                                            1 -> ChatScreen(
                                                messages = msgs,
                                                cfg = cfg,
                                                offline = offlineNow,
                                                isThinking = thinking,
                                                streamingReply = streamingReply,
                                                vaultLocked = isVaultLocked,
                                                onRequestUnlock = {
                                                    promptBiometricAuth { viewModel.setVaultUnlocked(true) }
                                                },
                                                onLockVault = { viewModel.setVaultUnlocked(false) },
                                                onPickPersona = { viewModel.setPersona(it) },
                                                onSend = { viewModel.sendPrompt(it) },
                                                onSendPhoto = { bmp, question -> viewModel.sendPhotoQuestion(bmp, question) },
                                                onOpenPrompts = { navigateTo("prompts") },
                                                onMic = { requestVoiceWithPermission() },
                                                onSpeak = { viewModel.speak(it) },
                                                onRegenerate = { viewModel.regenerateLastReply() },
                                                onTogglePin = { viewModel.togglePinMessage(it) },
                                                onClear = { viewModel.clearChat() },
                                                onEdit = { id, text -> viewModel.editMessage(id, text) },
                                                onDelete = { viewModel.deleteMessage(it) },
                                                onAnswerShared = { viewModel.recordAnswerShared() },
                                                onStartLiveSession = { requestVoiceWithPermission() },
                                                isVoiceMuted = isVoiceMuted,
                                                onToggleMute = { viewModel.toggleVoiceMute() },
                                                studyLanguage = study.language,
                                                onRecordExport = { viewModel.recordAiExport() }
                                            )
                                            2 -> NeuralLensScreen(
                                                cfg = cfg,
                                                onSpeak = { viewModel.speak(it) },
                                                onAnalyzeImage = { bmp -> viewModel.analyzeImage(bmp) },
                                                onAskAboutScan = { prompt ->
                                                    navigateTo("chat")
                                                    viewModel.sendPrompt(prompt)
                                                },
                                                onBack = { navigateTo("home") }
                                            )
                                            else -> SettingsScreen(
                                                cfg = cfg,
                                                noteCount = notes.size,
                                                remoteConfig = remoteConfig,
                                                isVerifiedAdmin = isVerifiedAdmin,
                                                onNav = ::navigateTo,
                                                onToggle = ::handleToggle,
                                                onSaveName = { viewModel.setUserName(it) }
                                            )
                                        }
                                    }
                                }
                                composable("personas") {
                                    PersonaScreen(
                                        cfg = cfg,
                                        onSave = { persona, prompt -> viewModel.setPersona(persona, prompt) },
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                                composable("orb") {
                                    OrbCustomScreen(
                                        cfg = cfg,
                                        onSave = { type, size, hue, border ->
                                            viewModel.saveOrb(type, size, hue, border)
                                        },
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                                composable("aura") {
                                    AuraControlScreen(
                                        cfg = cfg,
                                        onPalette = { viewModel.setPalette(it) },
                                        onFontStyle = { viewModel.setFontStyle(it) },
                                        onHomeStyle = { viewModel.setHomeCompanionStyle(it) },
                                        onBottomBarStyle = { viewModel.setBottomBarStyle(it) },
                                        onOverlayStyle = { viewModel.setOverlayStyle(it) },
                                        onApplyAllStyles = { viewModel.setAllCompanionStyles(it) },
                                        onSaveOverlayName = {
                                            viewModel.setOverlayCustomName(it)
                                            Toast.makeText(this@MainActivity, "Overlay name saved", Toast.LENGTH_SHORT).show()
                                        },
                                        onToggle = ::handleToggle,
                                        onNav = ::navigateTo,
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                                composable("api") {
                                    ApiSetupScreen(
                                        cfg = cfg,
                                        testState = testState,
                                        vaultLocked = isVaultLocked,
                                        onRequestUnlock = {
                                            promptBiometricAuth { viewModel.setVaultUnlocked(true) }
                                        },
                                        onLockVault = { viewModel.setVaultUnlocked(false) },
                                        onSave = { prov, key, model, url, useLive, liveModel, voice ->
                                            viewModel.saveApiConfig(prov, key, model, url, useLive, liveModel, voice)
                                        },
                                        onClearKey = { viewModel.clearProviderKey(it) },
                                        onTest = { prov, key, model, url ->
                                            viewModel.testApiConnection(prov, key, model, url)
                                        },
                                        onResetTest = { viewModel.resetTestState() },
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                                composable("notes") {
                                    NotesScreen(
                                        notes = notes,
                                        cfg = cfg,
                                        onAdd = { viewModel.saveNote(it) },
                                        onDelete = { viewModel.deleteNote(it) },
                                        onClear = { viewModel.clearNotes() },
                                        onNoteShared = { viewModel.recordNoteShared() },
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                                composable("lesson") {
                                    TodayLessonScreen(
                                        cfg = cfg,
                                        study = study,
                                        onMarkDone = { viewModel.markLessonDoneToday() },
                                        onStartTimer = { navController.navigate("focus") },
                                        onPracticeWithAi = { prompt ->
                                            navigateTo("chat")
                                            viewModel.sendPrompt(prompt)
                                        },
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                                composable("daily_quiz") {
                                    DailyQuizScreen(
                                        cfg = cfg,
                                        study = study,
                                        isWeeklyTest = false,
                                        onFinishQuiz = { score -> viewModel.recordDailyQuiz(score) },
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                                composable("weekly_test") {
                                    DailyQuizScreen(
                                        cfg = cfg,
                                        study = study,
                                        isWeeklyTest = true,
                                        onFinishQuiz = { score -> viewModel.recordWeeklyTest(score) },
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                                composable("deadlines") {
                                    DeadlinesAndPocketScreen(
                                        cfg = cfg,
                                        study = study,
                                        initialTab = 0,
                                        onAddDeadline = { t, tr, d -> viewModel.addDeadline(t, tr, d) },
                                        onDeleteDeadline = { viewModel.deleteDeadline(it) },
                                        onMarkDeadlinesChecked = { viewModel.markDeadlinesCheckedToday() },
                                        onSetBudget = { viewModel.setMonthlyBudget(it) },
                                        onAddExpense = { l, a -> viewModel.addExpense(l, a) },
                                        onDeleteExpense = { viewModel.deleteExpense(it) },
                                        onMarkPocketChecked = { viewModel.markPocketCheckedToday() },
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                                composable("pocket") {
                                    DeadlinesAndPocketScreen(
                                        cfg = cfg,
                                        study = study,
                                        initialTab = 1,
                                        onAddDeadline = { t, tr, d -> viewModel.addDeadline(t, tr, d) },
                                        onDeleteDeadline = { viewModel.deleteDeadline(it) },
                                        onMarkDeadlinesChecked = { viewModel.markDeadlinesCheckedToday() },
                                        onSetBudget = { viewModel.setMonthlyBudget(it) },
                                        onAddExpense = { l, a -> viewModel.addExpense(l, a) },
                                        onDeleteExpense = { viewModel.deleteExpense(it) },
                                        onMarkPocketChecked = { viewModel.markPocketCheckedToday() },
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                                composable("badges") {
                                    BadgesAndShareScreen(
                                        cfg = cfg,
                                        study = study,
                                        onClaimStreakReward = { viewModel.claimStreakReward(it) },
                                        onAnswerShared = { viewModel.recordAnswerShared() },
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                                composable("exam_viva") {
                                    ExamVivaPrepScreen(
                                        study = study,
                                        billingEnabled = remoteConfig.billingEnabled,
                                        onSolveInChat = { prompt ->
                                            navigateTo("chat")
                                            viewModel.sendPrompt(prompt)
                                        },
                                        onOpenUpgrade = {
                                            if (remoteConfig.billingEnabled) {
                                                showPricingSheet = true
                                            } else {
                                                Toast.makeText(
                                                    this@MainActivity,
                                                    "Free Beta active — all features are unlocked right now!",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        },
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                                composable("protein_tracker") {
                                    ProteinTrackerScreen(
                                        study = study,
                                        onAddLog = { viewModel.addProteinLog(it) },
                                        onDeleteLog = { viewModel.deleteProteinLog(it) },
                                        onUpdateTarget = { viewModel.setProteinTarget(it) },
                                        onUpdateBudget = { viewModel.setDailyMessBudget(it) },
                                        onAskCoach = { prompt ->
                                            navigateTo("chat")
                                            viewModel.sendPrompt(prompt)
                                        },
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                                composable("reel_script") {
                                    ReelScriptScreen(
                                        study = study,
                                        onPolishInChat = { prompt ->
                                            navigateTo("chat")
                                            viewModel.sendPrompt(prompt)
                                        },
                                        onRecordExport = { viewModel.recordAiExport() },
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                                composable("privacy") {
                                    PrivacyControlsScreen(
                                        cfg = cfg,
                                        study = study,
                                        onSetExamTrack = { viewModel.setExamTrack(it) },
                                        onSetLanguage = { viewModel.setStudyLanguage(it) },
                                        onToggle = { k, v -> viewModel.setPrivacyToggle(k, v) },
                                        onSaveQuietHours = { s, e, r -> viewModel.setQuietHours(s, e, r) },
                                        onWipeAllData = { viewModel.wipeAllDataDpdp() },
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                                composable("goals") {
                                    GoalsScreen(
                                        goals = goals,
                                        habits = habits,
                                        breakingDownGoalId = breakingDownGoalId,
                                        cfg = cfg,
                                        onCreateGoal = { title, cat, target, autoPlan ->
                                            viewModel.createGoal(title, cat, target, autoPlan)
                                        },
                                        onDeleteGoal = { viewModel.deleteGoal(it) },
                                        onAiBreakdown = { viewModel.aiBreakdownGoal(it) },
                                        onToggleMilestone = { gId, mId -> viewModel.toggleMilestone(gId, mId) },
                                        onAddMilestone = { gId, t -> viewModel.addMilestone(gId, t) },
                                        onDeleteMilestone = { gId, mId -> viewModel.deleteMilestone(gId, mId) },
                                        onStartFocusForStep = { gId, mId, label ->
                                            viewModel.setActiveFocusTarget(gId, mId, label)
                                            navController.navigate("focus")
                                        },
                                        onAddHabit = { viewModel.addHabit(it) },
                                        onToggleHabitDate = { hId, d -> viewModel.toggleHabitDate(hId, d) },
                                        onDeleteHabit = { viewModel.deleteHabit(it) },
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                                composable("prompts") {
                                    PromptLibraryScreen(
                                        templates = promptTemplates,
                                        cfg = cfg,
                                        onRunPrompt = { promptText ->
                                            navigateTo("chat")
                                            viewModel.sendPrompt(promptText)
                                        },
                                        onSaveTemplate = { title, cat, body, existingId ->
                                            viewModel.savePromptTemplate(title, cat, body, existingId)
                                        },
                                        onDeleteTemplate = { viewModel.deletePromptTemplate(it) },
                                        onToggleFavorite = { id, isBuiltIn ->
                                            viewModel.toggleFavoritePrompt(id, isBuiltIn)
                                        },
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                                composable("focus") {
                                    FocusTimerScreen(
                                        cfg = cfg,
                                        stats = focusStats,
                                        activeTarget = activeFocusTarget,
                                        onCompleteSession = { viewModel.recordFocusSession(it) },
                                        onCompleteTargetStep = { viewModel.completeActiveFocusTarget() },
                                        onClearTarget = { viewModel.clearActiveFocusTarget() },
                                        onSpeakCue = { viewModel.speak(it) },
                                        onRunDailyBrief = { viewModel.runDailyBrief(speakAloud = true) },
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                                composable("voice") {
                                    VoiceStudioScreen(
                                        cfg = cfg,
                                        activeVoiceLabel = activeVoiceLabel,
                                        activeVoiceIsNeural = activeVoiceIsNeural,
                                        voicePackState = voicePackState,
                                        onRefreshVoicePack = { viewModel.refreshVoicePackStatus(it) },
                                        onDownloadVoicePack = { viewModel.downloadOfflineVoicePack(it) },
                                        onCancelVoicePack = { viewModel.cancelVoicePackDownload() },
                                        onPreviewVoice = { rate, pitch, gender, voiceName, warmth, tone, sample ->
                                            viewModel.previewVoice(
                                                text = sample,
                                                rate = rate,
                                                pitch = pitch,
                                                gender = gender,
                                                voiceName = voiceName,
                                                warmth = warmth,
                                                tone = tone
                                            )
                                        },
                                        onSave = { rate, pitch, autoSpeak, gender, voiceName, warmth, tone ->
                                            viewModel.saveVoiceTuning(
                                                rate = rate,
                                                pitch = pitch,
                                                autoSpeak = autoSpeak,
                                                gender = gender,
                                                voiceName = voiceName,
                                                warmth = warmth,
                                                tone = tone
                                            )
                                        },
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                                composable("account") {
                                    AccountSettingsScreen(
                                        accountVm = accountVm,
                                        remoteConfig = remoteConfig,
                                        isVerifiedAdmin = isVerifiedAdmin,
                                        isDarkTheme = useDarkTheme,
                                        onToggleLightDark = { useDarkTheme = !useDarkTheme },
                                        onOpenPrivacyPolicy = { navController.navigate("legal_privacy") },
                                        onOpenTermsOfService = { navController.navigate("legal_terms") },
                                        onOpenAdmin = { navController.navigate("admin") },
                                        onSpeakReply = { reply -> viewModel.speak(reply) },
                                        onSignedOut = {
                                            currentUser = null
                                            userProfile = null
                                            profileLoaded = true
                                        },
                                        onAccountDeleted = {
                                            viewModel.wipeAllDataDpdp()
                                            currentUser = null
                                            userProfile = null
                                            profileLoaded = true
                                        },
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                                composable("admin") {
                                    AdminConsoleScreen(
                                        currentConfig = remoteConfig,
                                        status = remoteStatus,
                                        remoteRepo = remoteRepo,
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                                composable("legal_privacy") {
                                    LegalDocumentScreen(
                                        document = PrivacyPolicyContent.document,
                                        externalUrl = remoteConfig.privacyUrl,
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                                composable("legal_terms") {
                                    LegalDocumentScreen(
                                        document = TermsOfServiceContent.document,
                                        externalUrl = remoteConfig.termsUrl,
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                                composable("creative") {
                                    CreativeStudioScreen(
                                        cfg = cfg,
                                        onOpenApiSetup = { navController.navigate("api") },
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                            }
                            }

                            AnimatedVisibility(
                                visible = currentRoute == "main" && !isKeyboardOpen,
                                enter = slideInVertically { it } + fadeIn(),
                                exit = slideOutVertically { it } + fadeOut(),
                                modifier = Modifier.align(Alignment.BottomCenter)
                            ) {
                                KruzoBottomBar(
                                    route = tabs[pagerState.currentPage],
                                    cfg = cfg,
                                    isListening = listening,
                                    isSpeaking = speaking,
                                    isThinking = thinking,
                                    audioLevel = audioLevel,
                                    onNav = ::navigateTo,
                                    onOrb = { requestVoiceWithPermission() }
                                )
                            }
                        }
                    }

                    AuraBorderOverlay(
                        enabled = cfg.auraBorderMode && !study.lowDataMode,
                        primary = cfg.palette.primary,
                        secondary = cfg.palette.secondary
                    )

                    if (showOverlayDisclosure) {
                        AlertDialog(
                            onDismissRequest = { showOverlayDisclosure = false },
                            containerColor = CardDark,
                            title = { Text("Enable Floating Companion?", color = TextPrimary) },
                            text = {
                                Text(
                                    "KRUZO AI needs 'Display over other apps' permission only to show your chosen floating Orb, Cute Pet, or Name bubble on screen when you turn it on. You can drag or hide it anytime, and it never reads other apps' content.",
                                    color = TextMuted
                                )
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        showOverlayDisclosure = false
                                        if (Build.VERSION.SDK_INT >= 33) {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                        pendingOverlayEnable = true
                                        startActivity(
                                            Intent(
                                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                                Uri.parse("package:$packageName")
                                            )
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = cfg.palette.primary)
                                ) {
                                    Text("Continue", color = ComposeColor.White)
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showOverlayDisclosure = false }) {
                                    Text("Not Now", color = TextMuted)
                                }
                            }
                        )
                    }
                    if (showPricingSheet && remoteConfig.billingEnabled) {
                        PricingUpgradeSheet(
                            study = study,
                            onDismiss = { showPricingSheet = false }
                        )
                    }
                    if (showMicRationale) {
                        AlertDialog(
                            onDismissRequest = { showMicRationale = false },
                            containerColor = CardDark,
                            title = { Text("Allow Microphone Access?", color = TextPrimary) },
                            text = {
                                Text(
                                    "Kruzo AI needs the microphone only while you talk to convert your speech into text. Raw audio is never saved to Firestore. ${CloudAssistantConstants.AI_DISCLOSURE_TEXT}",
                                    color = TextMuted
                                )
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        showMicRationale = false
                                        pendingVoiceAfterPermission = true
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = cfg.palette.primary)
                                ) {
                                    Text("Allow Mic", color = ComposeColor.White)
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showMicRationale = false }) {
                                    Text("Not Now", color = TextMuted)
                                }
                            }
                        )
                    }
                }
            }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (pendingOverlayEnable) {
            pendingOverlayEnable = false
            if (Settings.canDrawOverlays(this)) {
                viewModel.setToggle("overlay", true)
                Toast.makeText(this, "Floating quick orb enabled", Toast.LENGTH_SHORT).show()
            }
        } else {
            viewModel.syncOverlayPermission()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingLaunchAction = intent.getStringExtra(EXTRA_LAUNCH_ACTION)
    }

    private fun promptBiometricAuth(onSuccess: () -> Unit) {
        val manager = BiometricManager.from(this)
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        val canAuth = manager.canAuthenticate(authenticators)
        if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
            Toast.makeText(
                this,
                "Set up a screen lock or fingerprint on this device to use Vault Lock.",
                Toast.LENGTH_LONG
            ).show()
            onSuccess()
            return
        }

        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    if (errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                        errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON
                    ) {
                        Toast.makeText(this@MainActivity, errString, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        )
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock Kruzo Vault")
            .setSubtitle("Verify to access API keys and Chat Memory")
            .setAllowedAuthenticators(authenticators)
            .build()
        prompt.authenticate(promptInfo)
    }

    companion object {
        const val EXTRA_LAUNCH_ACTION = "extra_launch_action"
    }
}
