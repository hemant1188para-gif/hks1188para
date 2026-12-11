package com.example

import android.os.Bundle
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
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.AppDatabase
import com.example.data.LessonFileStorage
import com.example.data.LessonRepository
import com.example.model.FoundationTracks
import com.example.ui.LearningViewModel
import com.example.ui.screens.FoundationDashboardScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LessonViewerScreen
import com.example.ui.screens.ManageContentScreen
import com.example.ui.screens.SubjectLessonsScreen
import com.example.ui.screens.TrackSubjectsScreen
import com.example.ui.theme.EasyWayTheme

const val ROUTE_HOME = "home"
const val ROUTE_MANAGE = "manage"
const val ROUTE_FOUNDATION = "foundation"
const val ROUTE_TRACK_SUBJECTS = "track/{trackId}"
const val ROUTE_SUBJECT = "track/{trackId}/subject/{subjectId}"
const val ROUTE_LESSON = "lesson/{lessonId}"

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent { EasyWayTheme { EasyWayApp() } }
  }
}

@Composable
fun EasyWayApp() {
  val context = LocalContext.current.applicationContext
  val repository = remember {
    val db = AppDatabase.getInstance(context)
    LessonRepository(db.lessonDao(), LessonFileStorage(context))
  }
  val viewModel: LearningViewModel = viewModel(factory = LearningViewModel.factory(repository))

  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_HOME

  val allLessons by viewModel.allLessons.collectAsStateWithLifecycle()
  val formState by viewModel.formState.collectAsStateWithLifecycle()

  val isTopLevelRoute = currentRoute == ROUTE_HOME || currentRoute == ROUTE_MANAGE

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
        if (isTopLevelRoute && !useNavigationRail) {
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
                    if (currentRoute == ROUTE_MANAGE) Icons.Rounded.EditNote
                    else Icons.Outlined.EditNote,
                  contentDescription = stringResource(R.string.nav_manage),
                )
              },
              label = { Text(stringResource(R.string.nav_manage)) },
              modifier = Modifier.testTag("nav_manage_tab"),
            )
          }
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (isTopLevelRoute && useNavigationRail) {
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
                    if (currentRoute == ROUTE_MANAGE) Icons.Rounded.EditNote
                    else Icons.Outlined.EditNote,
                  contentDescription = stringResource(R.string.nav_manage),
                )
              },
              label = { Text(stringResource(R.string.nav_manage)) },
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
              lessons = allLessons,
              onStartFoundationClick = { navController.navigate(ROUTE_FOUNDATION) },
              onAddLessonClick = { navigateTopLevel(ROUTE_MANAGE) },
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
            ManageContentScreen(
              formState = formState,
              lessons = allLessons,
              onSelectTrack = viewModel::preselectTrack,
              onSelectSubject = viewModel::preselectSubject,
              onTitleChange = viewModel::updateTitle,
              onDescriptionChange = viewModel::updateDescription,
              onAttachFile = viewModel::attachFile,
              onRemoveAttachment = viewModel::removeAttachment,
              onSaveLesson = { emptyErr, savedMsg -> viewModel.saveLesson(emptyErr, savedMsg) },
              onClearForm = viewModel::clearForm,
              onOpenLesson = { lessonId -> navController.navigate("lesson/$lessonId") },
              onDeleteLesson = viewModel::deleteLesson,
            )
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
            val subjectLessons by
              viewModel
                .lessonsForTrackAndSubject(trackId, subjectId)
                .collectAsStateWithLifecycle(initialValue = emptyList())

            SubjectLessonsScreen(
              trackId = trackId,
              subjectId = subjectId,
              lessons = subjectLessons,
              onBackClick = { navController.popBackStack() },
              onLessonClick = { lessonId -> navController.navigate("lesson/$lessonId") },
              onToggleCompleted = viewModel::toggleCompleted,
              onAddLessonForSubject = { tId, sId ->
                viewModel.preselectTrackAndSubject(tId, sId)
                navigateTopLevel(ROUTE_MANAGE)
              },
            )
          }

          composable(
            route = ROUTE_LESSON,
            arguments = listOf(navArgument("lessonId") { type = NavType.LongType }),
          ) { backStackEntry ->
            val lessonId = backStackEntry.arguments?.getLong("lessonId") ?: 0L
            val lesson by
              viewModel.lessonById(lessonId).collectAsStateWithLifecycle(initialValue = null)

            LessonViewerScreen(
              lesson = lesson,
              onBackClick = { navController.popBackStack() },
              onToggleCompleted = viewModel::toggleCompleted,
              onDeleteLesson = viewModel::deleteLesson,
              onReadTextFile = viewModel::readTextFile,
              onGetShareableUri = viewModel::getShareableUri,
            )
          }
        }
      }
    }
  }
}
