package com.example

import android.os.Bundle
import android.view.View
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Publish
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import com.example.auth.signOutUser
import com.example.data.FirestoreRepository
import com.example.data.OfflineLessonManager
import com.example.model.FoundationTracks
import com.example.ui.LearningViewModel
import com.example.ui.LessonsUiState
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.FoundationDashboardScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LessonViewerScreen
import com.example.ui.screens.ManageContentScreen
import com.example.ui.screens.SubjectLessonsScreen
import com.example.ui.screens.TrackSubjectsScreen
import com.example.ui.theme.EasyWayTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_HOME = "home"
const val ROUTE_MANAGE = "manage"
const val ROUTE_FOUNDATION = "foundation"
const val ROUTE_TRACK_SUBJECTS = "track/{trackId}"
const val ROUTE_SUBJECT = "track/{trackId}/subject/{subjectId}"
const val ROUTE_LESSON = "lesson/{lessonId}"

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    if (!BuildConfig.DEBUG) {
      window.setFlags(
        WindowManager.LayoutParams.FLAG_SECURE,
        WindowManager.LayoutParams.FLAG_SECURE,
      )
    }
    window.decorView.filterTouchesWhenObscured = true
    enableEdgeToEdge()
    setContent { EasyWayTheme { AppRoot() } }
    findViewById<View>(android.R.id.content)?.filterTouchesWhenObscured = true
  }
}

@Composable
fun AppRoot(auth: FirebaseAuth = Firebase.auth) {
  var currentUser by remember { mutableStateOf(auth.currentUser) }

  DisposableEffect(auth) {
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth -> currentUser = firebaseAuth.currentUser }
    auth.addAuthStateListener(listener)
    onDispose { auth.removeAuthStateListener(listener) }
  }

  val user = currentUser
  if (user == null) {
    AuthScreen(onAuthSuccess = { currentUser = auth.currentUser })
  } else {
    val uid = user.uid
    val userEmail = user.email
    val initialIsAdmin =
      user.isEmailVerified && userEmail?.equals(FirestoreRepository.ADMIN_EMAIL, ignoreCase = true) == true

    key(uid) {
      EasyWayApp(
        currentUserId = uid,
        userEmail = userEmail,
        initialIsAdmin = initialIsAdmin,
      )
    }
  }
}

@Composable
fun EasyWayApp(
  currentUserId: String,
  userEmail: String?,
  initialIsAdmin: Boolean,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  val viewModel: LearningViewModel =
    viewModel(
      key = currentUserId,
      factory =
        viewModelFactory {
          initializer {
            val app = checkNotNull(this[APPLICATION_KEY])
            val databaseId = app.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(databaseId)
            val repository = FirestoreRepository(db, Firebase.auth)
            val offlineManager = OfflineLessonManager(app)
            LearningViewModel(
              repository = repository,
              offlineManager = offlineManager,
              currentUserId = currentUserId,
              initialIsAdmin = initialIsAdmin,
            )
          }
        },
    )

  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_HOME

  val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
  val lessonsState by viewModel.lessonsState.collectAsStateWithLifecycle()
  val allLessons = (lessonsState as? LessonsUiState.Success)?.items.orEmpty()
  val formState by viewModel.formState.collectAsStateWithLifecycle()
  val downloadedLessonIds by viewModel.downloadedLessonIds.collectAsStateWithLifecycle()
  val downloadProgress by viewModel.downloadProgress.collectAsStateWithLifecycle()
  val downloadError by viewModel.downloadError.collectAsStateWithLifecycle()

  val isTopLevelRoute = currentRoute == ROUTE_HOME || (isAdmin && currentRoute == ROUTE_MANAGE)

  val navigateTopLevel: (String) -> Unit = { route ->
    navController.navigate(route) {
      popUpTo(ROUTE_HOME) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavigationRail = maxWidth >= 600.dp

    Scaffold(
      containerColor = MaterialTheme.colorScheme.background,
      contentWindowInsets = WindowInsets.safeDrawing,
      bottomBar = {
        if (isAdmin && isTopLevelRoute && !useNavigationRail) {
          NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
            NavigationBarItem(
              selected = currentRoute == ROUTE_HOME,
              onClick = { navigateTopLevel(ROUTE_HOME) },
              icon = {
                Icon(
                  imageVector =
                    if (currentRoute == ROUTE_HOME) Icons.Rounded.Home else Icons.Outlined.Home,
                  contentDescription = stringResource(R.string.nav_learn),
                )
              },
              label = { Text(stringResource(R.string.nav_learn)) },
              modifier = Modifier.testTag("nav_learn_tab"),
            )
            NavigationBarItem(
              selected = currentRoute == ROUTE_MANAGE,
              onClick = { navigateTopLevel(ROUTE_MANAGE) },
              icon = {
                Icon(
                  imageVector =
                    if (currentRoute == ROUTE_MANAGE) Icons.Rounded.Publish
                    else Icons.Outlined.Publish,
                  contentDescription = stringResource(R.string.nav_publish),
                )
              },
              label = { Text(stringResource(R.string.nav_publish)) },
              modifier = Modifier.testTag("nav_manage_tab"),
            )
          }
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (isAdmin && isTopLevelRoute && useNavigationRail) {
          NavigationRail(
            containerColor = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxHeight(),
          ) {
            Spacer(modifier = Modifier.width(8.dp))
            NavigationRailItem(
              selected = currentRoute == ROUTE_HOME,
              onClick = { navigateTopLevel(ROUTE_HOME) },
              icon = {
                Icon(
                  imageVector =
                    if (currentRoute == ROUTE_HOME) Icons.Rounded.Home else Icons.Outlined.Home,
                  contentDescription = stringResource(R.string.nav_learn),
                )
              },
              label = { Text(stringResource(R.string.nav_learn)) },
              modifier = Modifier.testTag("rail_learn_tab"),
            )
            NavigationRailItem(
              selected = currentRoute == ROUTE_MANAGE,
              onClick = { navigateTopLevel(ROUTE_MANAGE) },
              icon = {
                Icon(
                  imageVector =
                    if (currentRoute == ROUTE_MANAGE) Icons.Rounded.Publish
                    else Icons.Outlined.Publish,
                  contentDescription = stringResource(R.string.nav_publish),
                )
              },
              label = { Text(stringResource(R.string.nav_publish)) },
              modifier = Modifier.testTag("rail_manage_tab"),
            )
          }
        }

        NavHost(
          navController = navController,
          startDestination = ROUTE_HOME,
          modifier = Modifier.weight(1f).fillMaxHeight(),
        ) {
          composable(ROUTE_HOME) {
            HomeScreen(
              lessonsState = lessonsState,
              downloadedLessonIds = downloadedLessonIds,
              isAdmin = isAdmin,
              userEmail = userEmail,
              onStartFoundationClick = { navController.navigate(ROUTE_FOUNDATION) },
              onOpenLesson = { lessonId -> navController.navigate("lesson/$lessonId") },
              onPublishClick = { if (isAdmin) navigateTopLevel(ROUTE_MANAGE) },
              onSignOutClick = { signOutUser(credentialManager, scope) },
            )
          }

          composable(ROUTE_FOUNDATION) {
            FoundationDashboardScreen(
              lessons = allLessons,
              onBackClick = { navController.popBackStack() },
              onTrackClick = { trackId -> navController.navigate("track/$trackId") },
            )
          }

          composable(
            route = ROUTE_TRACK_SUBJECTS,
            arguments = listOf(navArgument("trackId") { type = NavType.StringType }),
          ) { backStackEntry ->
            val trackId =
              backStackEntry.arguments?.getString("trackId") ?: FoundationTracks.BASIC_ID
            TrackSubjectsScreen(
              trackId = trackId,
              lessons = allLessons,
              onBackClick = { navController.popBackStack() },
              onSubjectClick = { subjectId ->
                navController.navigate("track/$trackId/subject/$subjectId")
              },
            )
          }

          composable(ROUTE_MANAGE) {
            if (isAdmin) {
              ManageContentScreen(
                formState = formState,
                lessons = allLessons,
                onSelectTrack = viewModel::preselectTrack,
                onSelectSubject = viewModel::preselectSubject,
                onSelectType = viewModel::selectContentType,
                onTitleChange = viewModel::updateTitle,
                onUrlChange = viewModel::updateResourceUrl,
                onDescriptionChange = viewModel::updateDescription,
                onPublishLesson = { emptyErr, invalidUrlErr, savedMsg ->
                  viewModel.publishLesson(emptyErr, invalidUrlErr, savedMsg)
                },
                onClearForm = viewModel::clearForm,
                onOpenLesson = { lessonId -> navController.navigate("lesson/$lessonId") },
                onDeleteLesson = viewModel::deleteLesson,
              )
            }
          }

          composable(
            route = ROUTE_SUBJECT,
            arguments =
              listOf(
                navArgument("trackId") { type = NavType.StringType },
                navArgument("subjectId") { type = NavType.StringType },
              ),
          ) { backStackEntry ->
            val trackId =
              backStackEntry.arguments?.getString("trackId") ?: FoundationTracks.BASIC_ID
            val subjectId = backStackEntry.arguments?.getString("subjectId") ?: "science"
            val subjectLessons =
              remember(allLessons, trackId, subjectId) {
                allLessons.filter {
                  it.lesson.trackId == trackId && it.lesson.subjectId == subjectId
                }
              }

            SubjectLessonsScreen(
              trackId = trackId,
              subjectId = subjectId,
              lessons = subjectLessons,
              downloadedLessonIds = downloadedLessonIds,
              isAdmin = isAdmin,
              onBackClick = { navController.popBackStack() },
              onLessonClick = { lessonId -> navController.navigate("lesson/$lessonId") },
              onToggleCompleted = viewModel::toggleCompleted,
              onPublishLessonForSubject = { tId, sId ->
                if (isAdmin) {
                  viewModel.preselectTrackAndSubject(tId, sId)
                  navigateTopLevel(ROUTE_MANAGE)
                }
              },
            )
          }

          composable(
            route = ROUTE_LESSON,
            arguments = listOf(navArgument("lessonId") { type = NavType.StringType }),
          ) { backStackEntry ->
            val lessonId = backStackEntry.arguments?.getString("lessonId").orEmpty()
            val item by
              viewModel.lessonItemById(lessonId).collectAsStateWithLifecycle(initialValue = null)
            val isDownloaded = downloadedLessonIds.contains(lessonId)
            val isDownloading = downloadProgress.containsKey(lessonId)
            val progressPercent = downloadProgress[lessonId]
            val localFile =
              remember(lessonId, isDownloaded) {
                if (isDownloaded) viewModel.localFileForLesson(lessonId) else null
              }
            val currentDownloadError =
              downloadError?.takeIf { it.first == lessonId }?.second

            LessonViewerScreen(
              item = item,
              isAdmin = isAdmin,
              isDownloaded = isDownloaded,
              isDownloading = isDownloading,
              downloadProgress = progressPercent,
              localFile = localFile,
              downloadErrorMessage = currentDownloadError,
              onDismissDownloadError = viewModel::clearDownloadError,
              onDownloadClick = { item?.lesson?.let(viewModel::downloadLesson) },
              onRemoveDownloadClick = { viewModel.removeDownload(lessonId) },
              createOpenFileIntent = { file, type ->
                viewModel.createOpenDownloadedFileIntent(file, type)
              },
              onBackClick = { navController.popBackStack() },
              onToggleCompleted = viewModel::toggleCompleted,
              onDeleteLesson = viewModel::deleteLesson,
            )
          }
        }
      }
    }
  }
}
