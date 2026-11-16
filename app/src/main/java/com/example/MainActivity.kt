package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.auth.AuthManager
import com.example.data.local.LocalPreferencesRepository
import com.example.data.repository.RubikRepository
import com.example.domain.academy.LearningCurriculum
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.screens.AcademyScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CameraScanScreen
import com.example.ui.screens.ChallengeScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ManualInputScreen
import com.example.ui.screens.PuzzleCatalogScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SolveResultScreen
import com.example.ui.screens.TimerStatsScreen
import com.example.ui.theme.RubikMasterTheme
import com.example.ui.viewmodel.RubikMainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

object Routes {
    const val HOME = "home"
    const val CATALOG = "catalog"
    const val CAMERA = "camera"
    const val MANUAL = "manual"
    const val SOLVE_RESULT = "solve_result"
    const val CHALLENGE = "challenge"
    const val TIMER = "timer"
    const val ACADEMY = "academy"
    const val HISTORY = "history"
    const val SETTINGS = "settings"
}

private data class TopNavTab(
    val route: String,
    val labelFor: (AppStrings) -> String,
    val icon: ImageVector,
    val testTag: String
)

private val primaryTabs = listOf(
    TopNavTab(Routes.HOME, { it.navHome }, Icons.Default.Home, "nav_home"),
    TopNavTab(Routes.MANUAL, { it.navSolve }, Icons.Default.Edit, "nav_manual"),
    TopNavTab(Routes.CHALLENGE, { it.navChallenge }, Icons.Default.Casino, "nav_challenge"),
    TopNavTab(Routes.TIMER, { it.navTimer }, Icons.Default.Timer, "nav_timer"),
    TopNavTab(Routes.ACADEMY, { it.navAcademy }, Icons.Default.School, "nav_academy")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val localPrefs = remember(context) { LocalPreferencesRepository(context.applicationContext) }
            val prefsState by localPrefs.preferencesFlow.collectAsStateWithLifecycle(
                initialValue = com.example.data.local.LocalPrefsState()
            )
            val useDark = when (prefsState.themeMode) {
                "light" -> false
                "system" -> isSystemInDarkTheme()
                else -> true
            }

            val appScope = rememberCoroutineScope()
            val currentUser by AuthManager.authStateFlow()
                .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)
            val appStrings = remember(prefsState.language) { AppStrings.forLanguage(prefsState.language) }

            CompositionLocalProvider(LocalAppStrings provides appStrings) {
                RubikMasterTheme(
                    darkTheme = useDark,
                    accentTheme = prefsState.accentTheme
                ) {
                    if (currentUser == null && !prefsState.guestMode) {
                        AuthScreen(
                            prefs = prefsState,
                            onUpdateLanguage = { lang -> appScope.launch { localPrefs.setLanguage(lang) } },
                            onUpdateTheme = { mode -> appScope.launch { localPrefs.setThemeMode(mode) } },
                            onUpdateAccentTheme = { acc -> appScope.launch { localPrefs.setAccentTheme(acc) } },
                            onAuthenticated = {
                                appScope.launch { localPrefs.setGuestMode(false) }
                            },
                            onContinueAsGuest = {
                                appScope.launch { localPrefs.setGuestMode(true) }
                            }
                        )
                    } else {
                        MainRubikShell(
                            user = currentUser,
                            localPrefs = localPrefs
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MainRubikShell(
    user: FirebaseUser?,
    localPrefs: LocalPreferencesRepository
) {
    val context = LocalContext.current
    val shellScope = rememberCoroutineScope()
    val repository = remember(context) { RubikRepository(context.applicationContext) }
    val activeUserId = user?.uid ?: RubikMainViewModel.GUEST_USER_ID
    val viewModel: RubikMainViewModel = viewModel(
        key = "rubik_vm_$activeUserId",
        factory = RubikMainViewModel.Factory(
            userId = activeUserId,
            repository = repository,
            localPrefs = localPrefs
        )
    )

    val editor by viewModel.editor.collectAsStateWithLifecycle()
    val scanSession by viewModel.scanSession.collectAsStateWithLifecycle()
    val solverState by viewModel.solverState.collectAsStateWithLifecycle()
    val challenge by viewModel.challenge.collectAsStateWithLifecycle()
    val savedCubes by viewModel.savedCubes.collectAsStateWithLifecycle()
    val solveRecords by viewModel.solveRecords.collectAsStateWithLifecycle()
    val learningProgress by viewModel.learningProgress.collectAsStateWithLifecycle()
    val localPrefsState by viewModel.localPrefsState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.HOME
    var academyInitialTab by remember { mutableIntStateOf(0) }

    fun navigateTopTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val s = LocalAppStrings.current
    val showChromeNav = currentRoute in primaryTabs.map { it.route }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (isWide && showChromeNav) {
                NavigationRail {
                    primaryTabs.forEach { tab ->
                        val tabLabel = tab.labelFor(s)
                        NavigationRailItem(
                            selected = currentRoute == tab.route,
                            onClick = { navigateTopTab(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = tabLabel) },
                            label = { Text(tabLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
            }

            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (!isWide && showChromeNav) {
                        NavigationBar {
                            primaryTabs.forEach { tab ->
                                val tabLabel = tab.labelFor(s)
                                NavigationBarItem(
                                    selected = currentRoute == tab.route,
                                    onClick = { navigateTopTab(tab.route) },
                                    icon = { Icon(tab.icon, contentDescription = tabLabel) },
                                    label = { Text(tabLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (isWide) Modifier.widthIn(max = 960.dp) else Modifier)
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = Routes.HOME
                        ) {
                            composable(Routes.HOME) {
                                val doneLessons = LearningCurriculum.lessons.count {
                                    learningProgress[it.id]?.completed == true
                                }
                                HomeScreen(
                                    user = user,
                                    editorState = editor,
                                    savedCubes = savedCubes,
                                    solveRecords = solveRecords,
                                    completedLessonsCount = doneLessons,
                                    onSelectQuickPuzzle = { pid -> viewModel.selectPuzzle(pid) },
                                    onOpenCatalog = { navController.navigate(Routes.CATALOG) },
                                    onOpenCamera = { navController.navigate(Routes.CAMERA) },
                                    onOpenManual = { navigateTopTab(Routes.MANUAL) },
                                    onOpenChallenge = { navigateTopTab(Routes.CHALLENGE) },
                                    onOpenTimer = { navigateTopTab(Routes.TIMER) },
                                    onOpenAcademyCourses = {
                                        academyInitialTab = 0
                                        navigateTopTab(Routes.ACADEMY)
                                    },
                                    onOpenAcademyFormulas = {
                                        academyInitialTab = 1
                                        navigateTopTab(Routes.ACADEMY)
                                    },
                                    onOpenHistory = { navController.navigate(Routes.HISTORY) },
                                    onOpenSettings = { navController.navigate(Routes.SETTINGS) }
                                )
                            }

                            composable(Routes.CATALOG) {
                                PuzzleCatalogScreen(
                                    selectedPuzzleId = editor.selectedPuzzleId,
                                    selectedDimension = editor.dimension,
                                    onSelectPuzzle = { pid, dim -> viewModel.selectPuzzle(pid, dim) },
                                    onOpenManual = {
                                        navController.popBackStack()
                                        navigateTopTab(Routes.MANUAL)
                                    },
                                    onOpenCamera = {
                                        navController.popBackStack()
                                        navController.navigate(Routes.CAMERA)
                                    },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(Routes.CAMERA) {
                                CameraScanScreen(
                                    dimension = editor.dimension,
                                    cameraSupported = editor.activePuzzleInfo.cameraSupported,
                                    scanSession = scanSession,
                                    palette = localPrefsState.colorPalette,
                                    hasSavedTempScan = localPrefsState.tempScanState.isNotBlank(),
                                    onSelectFace = { viewModel.selectScanFace(it) },
                                    onLiveAnalysis = { viewModel.updateLiveAnalysis(it) },
                                    onCaptureFace = { viewModel.captureCurrentFace(it) },
                                    onCorrectCell = { f, idx, c -> viewModel.correctScannedCell(f, idx, c) },
                                    onRetakeFace = { viewModel.retakeFace(it) },
                                    onToggleTorch = { viewModel.toggleTorch() },
                                    onRestoreTempScan = { viewModel.restoreTempScanIfAvailable() },
                                    onDoneToManual = {
                                        navController.popBackStack()
                                        navigateTopTab(Routes.MANUAL)
                                    },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(Routes.MANUAL) {
                                ManualInputScreen(
                                    editor = editor,
                                    solverState = solverState,
                                    palette = localPrefsState.colorPalette,
                                    isWideScreen = isWide,
                                    onPaintSticker = { f, s -> viewModel.paintSticker(f, s) },
                                    onSelectPaintColor = { viewModel.setPaintColor(it) },
                                    onSelectSolveMode = { viewModel.setSolveMode(it) },
                                    onSelectMetric = { viewModel.setTurnMetric(it) },
                                    onUndo = { viewModel.undoEdit() },
                                    onRedo = { viewModel.redoEdit() },
                                    onClearBlank = { viewModel.clearToBlankInput() },
                                    onResetSolved = { viewModel.resetToSolved() },
                                    onScramble = { viewModel.scrambleEditorCube() },
                                    onSolve = {
                                        viewModel.solveCurrentPuzzle {
                                            navController.navigate(Routes.SOLVE_RESULT)
                                        }
                                    },
                                    onOpenCamera = { navController.navigate(Routes.CAMERA) },
                                    onOpenCatalog = { navController.navigate(Routes.CATALOG) },
                                    onOpenSettings = { navController.navigate(Routes.SETTINGS) }
                                )
                            }

                            composable(Routes.SOLVE_RESULT) {
                                SolveResultScreen(
                                    solverState = solverState,
                                    palette = localPrefsState.colorPalette,
                                    onSaveToCloud = { name, res -> viewModel.saveCurrentSolutionToCloud(name, res) },
                                    onApplyDeviationResolve = { curState, dev ->
                                        viewModel.applyManualDeviationAndResolve(curState, dev)
                                    },
                                    onNotify = { viewModel.notifyMessage(it) },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(Routes.CHALLENGE) {
                                ChallengeScreen(
                                    state = challenge,
                                    palette = localPrefsState.colorPalette,
                                    onUpdateConfig = { pid, dim, diff, mode, limit, sec, showSc, hints ->
                                        viewModel.updateChallengeConfig(
                                            puzzleId = pid,
                                            dimension = dim,
                                            difficulty = diff,
                                            mode = mode,
                                            useTimeLimit = limit,
                                            timeLimitSec = sec,
                                            showScramble = showSc,
                                            allowHints = hints
                                        )
                                    },
                                    onNewChallenge = { viewModel.generateNewChallenge() },
                                    onRequestHint = { viewModel.requestNextChallengeHint() },
                                    onOpenInSolver = {
                                        viewModel.openChallengeInFullSolver {
                                            navController.navigate(Routes.SOLVE_RESULT)
                                        }
                                    },
                                    onSaveAttempt = { durMs, completed, penalty ->
                                        viewModel.recordSolveTime(
                                            puzzleId = challenge.puzzleId,
                                            dimension = challenge.dimension,
                                            scramble = challenge.currentScramble?.notationString ?: "",
                                            durationMs = durMs,
                                            inspectionUsedMs = 0L,
                                            mode = "challenge_${challenge.mode.code}",
                                            difficulty = challenge.difficulty.code,
                                            penalty = penalty,
                                            completed = completed
                                        )
                                    },
                                    onOpenSettings = { navController.navigate(Routes.SETTINGS) }
                                )
                            }

                            composable(Routes.TIMER) {
                                TimerStatsScreen(
                                    solveRecords = solveRecords,
                                    inspectionSecondsSetting = localPrefsState.inspectionSeconds,
                                    targetTimeMs = localPrefsState.targetTimeMs,
                                    onSaveSolve = { pid, dim, scramble, durMs, inspMs, penalty, completed ->
                                        viewModel.recordSolveTime(
                                            puzzleId = pid,
                                            dimension = dim,
                                            scramble = scramble,
                                            durationMs = durMs,
                                            inspectionUsedMs = inspMs,
                                            mode = "timer",
                                            difficulty = "wca",
                                            penalty = penalty,
                                            completed = completed
                                        )
                                    },
                                    onUpdatePenalty = { rec, p -> viewModel.updateSolveRecordPenalty(rec, p) },
                                    onToggleFavorite = { rec -> viewModel.toggleSolveRecordFavorite(rec) },
                                    onDeleteRecord = { id -> viewModel.deleteSolveRecord(id) },
                                    onOpenSettings = { navController.navigate(Routes.SETTINGS) }
                                )
                            }

                            composable(Routes.ACADEMY) {
                                AcademyScreen(
                                    initialTab = academyInitialTab,
                                    progressMap = learningProgress,
                                    palette = localPrefsState.colorPalette,
                                    onSaveLessonQuiz = { lid, done, score ->
                                        viewModel.saveLessonQuizProgress(lid, done, score)
                                    },
                                    onPracticeFormula = { fid ->
                                        viewModel.incrementFormulaPractice(fid)
                                    },
                                    onOpenSettings = { navController.navigate(Routes.SETTINGS) }
                                )
                            }

                            composable(Routes.HISTORY) {
                                HistoryScreen(
                                    savedCubes = savedCubes,
                                    onOpenCube = { cube ->
                                        viewModel.loadSavedCube(cube) {
                                            if (cube.solutionMoves.isNotBlank()) {
                                                navController.navigate(Routes.SOLVE_RESULT)
                                            } else {
                                                navigateTopTab(Routes.MANUAL)
                                            }
                                        }
                                    },
                                    onToggleFavorite = { viewModel.toggleSavedCubeFavorite(it) },
                                    onRenameCube = { cube, name -> viewModel.renameSavedCube(cube, name) },
                                    onDeleteCube = { viewModel.deleteSavedCube(it) },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(Routes.SETTINGS) {
                                SettingsScreen(
                                    user = user,
                                    prefs = localPrefsState,
                                    savedCubesCount = savedCubes.size,
                                    solveRecordsCount = solveRecords.size,
                                    onUpdateLanguage = { viewModel.updateLanguage(it) },
                                    onUpdateTheme = { viewModel.updateThemeMode(it) },
                                    onUpdateAccentTheme = { viewModel.updateAccentTheme(it) },
                                    onUpdatePalette = { viewModel.updateCustomPalette(it) },
                                    onSavePreferences = { insp, metric, sync, target ->
                                        viewModel.updatePreferences(insp, metric, sync, target)
                                    },
                                    onBuildBackupJson = { viewModel.buildBackupJson() },
                                    onImportBackupJson = { viewModel.importBackupJson(it) },
                                    onSignedIn = {
                                        shellScope.launch { localPrefs.setGuestMode(false) }
                                    },
                                    onSignedOut = {
                                        shellScope.launch { localPrefs.setGuestMode(false) }
                                    },
                                    onExitGuestMode = {
                                        shellScope.launch { localPrefs.setGuestMode(false) }
                                    },
                                    onNotify = { viewModel.notifyMessage(it) },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
