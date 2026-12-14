package com.michaelsam94.brainspark

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.michaelsam94.brainspark.data.model.GameType
import com.michaelsam94.brainspark.data.repository.BrainSparkRepository
import com.michaelsam94.brainspark.ui.auth.AuthScreen
import com.michaelsam94.brainspark.ui.auth.deleteSignedInAccount
import com.michaelsam94.brainspark.ui.auth.signOutUser
import com.michaelsam94.brainspark.ui.screens.FocusArenaScreen
import com.michaelsam94.brainspark.ui.screens.FocusGamePlayScreen
import com.michaelsam94.brainspark.ui.screens.InsightsScreen
import com.michaelsam94.brainspark.ui.screens.TodayDashboardScreen
import com.michaelsam94.brainspark.ui.theme.BrainSparkTheme
import com.michaelsam94.brainspark.ui.viewmodel.BrainSparkViewModel
import com.michaelsam94.brainspark.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

object Routes {
    const val TODAY = "today"
    const val FOCUS_LAB = "focus_lab"
    const val INSIGHTS = "insights"
    const val GAME_PLAY = "game_play/{gameType}/{durationSec}"

    fun gamePlay(gameType: GameType, durationSec: Int): String =
        "game_play/${gameType.name}/$durationSec"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BrainSparkTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = user.uid
        val displayName = user.displayName ?: user.email?.substringBefore("@") ?: "Focus Explorer"
        key(uid) {
            BrainSparkRoot(
                currentUserId = uid,
                displayName = displayName
            )
        }
    }
}

@Composable
private fun BrainSparkRoot(
    currentUserId: String,
    displayName: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: BrainSparkViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                BrainSparkViewModel(
                    repository = BrainSparkRepository(db),
                    currentUserId = currentUserId,
                    displayName = displayName
                )
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(actionMessage) {
        val msg = actionMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearActionMessage()
        }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val isInGamePlay = currentRoute?.startsWith("game_play/") == true

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp && !isInGamePlay

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail && !isInGamePlay) {
                    NavigationBar {
                        NavigationBarItem(
                            selected = currentRoute == Routes.TODAY,
                            onClick = {
                                navController.navigate(Routes.TODAY) {
                                    popUpTo(Routes.TODAY) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == Routes.TODAY) Icons.Rounded.CheckCircle else Icons.Outlined.CheckCircle,
                                    contentDescription = stringResource(R.string.nav_today)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_today)) },
                            modifier = Modifier.testTag("nav_today")
                        )
                        NavigationBarItem(
                            selected = currentRoute == Routes.FOCUS_LAB,
                            onClick = {
                                navController.navigate(Routes.FOCUS_LAB) {
                                    popUpTo(Routes.TODAY) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == Routes.FOCUS_LAB) Icons.Rounded.Bolt else Icons.Outlined.Bolt,
                                    contentDescription = stringResource(R.string.nav_focus)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_focus)) },
                            modifier = Modifier.testTag("nav_focus_lab")
                        )
                        NavigationBarItem(
                            selected = currentRoute == Routes.INSIGHTS,
                            onClick = {
                                navController.navigate(Routes.INSIGHTS) {
                                    popUpTo(Routes.TODAY) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == Routes.INSIGHTS) Icons.Rounded.AutoGraph else Icons.Outlined.AutoGraph,
                                    contentDescription = stringResource(R.string.nav_insights)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_insights)) },
                            modifier = Modifier.testTag("nav_insights")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail {
                        NavigationRailItem(
                            selected = currentRoute == Routes.TODAY,
                            onClick = { navController.navigate(Routes.TODAY) { launchSingleTop = true } },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == Routes.TODAY) Icons.Rounded.CheckCircle else Icons.Outlined.CheckCircle,
                                    contentDescription = stringResource(R.string.nav_today)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_today)) }
                        )
                        NavigationRailItem(
                            selected = currentRoute == Routes.FOCUS_LAB,
                            onClick = { navController.navigate(Routes.FOCUS_LAB) { launchSingleTop = true } },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == Routes.FOCUS_LAB) Icons.Rounded.Bolt else Icons.Outlined.Bolt,
                                    contentDescription = stringResource(R.string.nav_focus)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_focus)) }
                        )
                        NavigationRailItem(
                            selected = currentRoute == Routes.INSIGHTS,
                            onClick = { navController.navigate(Routes.INSIGHTS) { launchSingleTop = true } },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == Routes.INSIGHTS) Icons.Rounded.AutoGraph else Icons.Outlined.AutoGraph,
                                    contentDescription = stringResource(R.string.nav_insights)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_insights)) }
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (val state = uiState) {
                        UiState.Loading -> {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }
                        is UiState.Error -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "Sync interrupted",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    Text(
                                        text = state.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    )
                                    Button(onClick = {
                                        signOutUser(credentialManager, scope)
                                    }) {
                                        Text("Switch Account")
                                    }
                                }
                            }
                        }
                        is UiState.Success -> {
                            val dashboardData = state.data
                            NavHost(
                                navController = navController,
                                startDestination = Routes.TODAY
                            ) {
                                composable(Routes.TODAY) {
                                    TodayDashboardScreen(
                                        data = dashboardData,
                                        onIncrementHabit = viewModel::incrementHabit,
                                        onAddHabit = viewModel::addHabit,
                                        onUpdateHabit = viewModel::updateHabit,
                                        onDeleteHabit = viewModel::deleteHabit,
                                        onQuickStartFocus = { game ->
                                            navController.navigate(Routes.gamePlay(game, 180))
                                        }
                                    )
                                }
                                composable(Routes.FOCUS_LAB) {
                                    FocusArenaScreen(
                                        data = dashboardData,
                                        onLaunchGame = { game, durationSec ->
                                            navController.navigate(Routes.gamePlay(game, durationSec))
                                        }
                                    )
                                }
                                composable(Routes.INSIGHTS) {
                                    InsightsScreen(
                                        data = dashboardData,
                                        onUpdateFocusGoal = viewModel::updateFocusGoal,
                                        onSignOut = {
                                            signOutUser(credentialManager, scope)
                                        },
                                        onDeleteAccount = {
                                            deleteSignedInAccount(
                                                context = context,
                                                credentialManager = credentialManager,
                                                scope = scope,
                                                deleteCloudData = viewModel::deleteAllUserData,
                                                onError = viewModel::showMessage
                                            )
                                        }
                                    )
                                }
                                composable(
                                    route = Routes.GAME_PLAY,
                                    arguments = listOf(
                                        navArgument("gameType") { type = NavType.StringType },
                                        navArgument("durationSec") { type = NavType.IntType }
                                    )
                                ) { entry ->
                                    val gameArg = entry.arguments?.getString("gameType")
                                    val durationArg = entry.arguments?.getInt("durationSec") ?: 180
                                    val gameType = GameType.fromRaw(gameArg)
                                    FocusGamePlayScreen(
                                        gameType = gameType,
                                        durationSeconds = durationArg,
                                        onCompleteWorkout = { score, acc, elapsed, avgMs, maxLvl ->
                                            viewModel.saveFocusSession(
                                                gameType = gameType,
                                                score = score,
                                                accuracyPercent = acc,
                                                durationSeconds = elapsed,
                                                avgReactionMs = avgMs,
                                                maxLevel = maxLvl
                                            )
                                        },
                                        onExit = { navController.popBackStack() }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
