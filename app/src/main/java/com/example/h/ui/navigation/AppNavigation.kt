package com.example.h.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.h.data.model.Workout
import com.example.h.ui.home.HomeScreen
import com.example.h.ui.home.HomeViewModel
import com.example.h.ui.home.HomeViewModelFactory
import com.example.h.ui.player.WorkoutPlayerScreen
import com.example.h.ui.player.WorkoutPlayerViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import android.content.Context
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.h.data.local.WorkoutStateStore
import com.example.h.util.FeedbackManager
import com.example.h.ui.complete.CompleteScreen
import com.example.h.ui.edit.WorkoutEditScreen
import com.example.h.data.repository.WorkoutRepository
import kotlinx.coroutines.launch
import com.example.h.ui.history.HistoryScreen
import com.example.h.ui.history.HistoryViewModel
import com.example.h.ui.history.HistoryViewModelFactory
import com.example.h.ui.trash.TrashScreen
import com.example.h.ui.trash.TrashViewModel
import com.example.h.ui.trash.TrashViewModelFactory
import androidx.compose.runtime.collectAsState
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.example.h.ui.player.WorkoutPlayerViewModelFactory
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.h.ui.theme.ThemeManager
import com.example.h.ui.theme.ThemeDialog

@Composable
fun AppNavigation(
    navController: NavHostController = rememberNavController()
) {
    val context = LocalContext.current
    val repository = remember { WorkoutRepository(context) }
    val scope = rememberCoroutineScope()
    
    NavHost(
        navController = navController,
        startDestination = "home"
    ) {
        composable("home") {
            val viewModel = viewModel<HomeViewModel>(
                factory = HomeViewModelFactory(
                    repository = repository,
                    workoutStateStore = WorkoutStateStore(context)
                )
            )
            HomeScreen(
                viewModel = viewModel,
                onNavigateToPlayer = { workout ->
                    WorkoutStateHolder.currentWorkout = workout
                    navController.navigate("player")
                },
                onNavigateToEdit = { workout ->
                    WorkoutStateHolder.editingWorkout = workout
                    navController.navigate("edit")
                },
                onNavigateToHistory = {
                    navController.navigate("history")
                },
                onNavigateToTrash = {
                    navController.navigate("trash")
                },
                onNavigateToComplete = { duration, name ->
                    navController.navigate("complete/$duration/$name")
                }
            )
        }
        
        composable("player") {
            val viewModel: WorkoutPlayerViewModel = viewModel(
                factory = WorkoutPlayerViewModelFactory(context, repository)
            )
            
            WorkoutStateHolder.currentWorkout?.let { workout ->
                WorkoutPlayerScreen(
                    viewModel = viewModel,
                    workout = workout,
                    onNavigateToComplete = {
                        navController.navigate("complete/${viewModel.totalDuration}/${viewModel.workoutName}") {
                            popUpTo("home")
                        }
                    },
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }

        composable(
            route = "complete/{duration}/{name}",
            arguments = listOf(
                navArgument("duration") { 
                    type = NavType.IntType 
                    defaultValue = 0
                },
                navArgument("name") { 
                    type = NavType.StringType 
                    defaultValue = ""
                }
            )
        ) { backStackEntry ->
            val duration = backStackEntry.arguments?.getInt("duration") ?: 0
            val name = backStackEntry.arguments?.getString("name") ?: ""
            
            CompleteScreen(
                onNavigateToHome = { navController.navigate("home") {
                    popUpTo("home") { inclusive = true }
                }},
                totalDuration = duration,
                workoutName = name
            )
        }

        composable("edit") {
            WorkoutEditScreen(
                workout = WorkoutStateHolder.editingWorkout,
                onSave = { updatedWorkout ->
                    scope.launch {
                        repository.saveWorkout(updatedWorkout)
                    }
                    navController.navigateUp()
                },
                onNavigateBack = {
                    navController.navigateUp()
                },
                repository = repository
            )
        }

        composable("history") {
            val viewModel = viewModel<HistoryViewModel>(
                factory = HistoryViewModelFactory(repository)
            )
            val history = viewModel.workoutHistory.collectAsState().value
            HistoryScreen(
                history = history,
                onNavigateBack = { navController.navigateUp() },
                onDeleteHistory = { history ->
                    viewModel.deleteWorkoutHistory(history)
                },
                onReplayWorkout = { history ->
                    WorkoutStateHolder.currentWorkout = history.workout
                    navController.navigate("player")
                }
            )
        }

        composable("trash") {
            val viewModel = viewModel<TrashViewModel>(
                factory = TrashViewModelFactory(repository)
            )
            val trashedWorkouts = viewModel.trashedWorkouts.collectAsState().value
            TrashScreen(
                workouts = trashedWorkouts,
                onRestore = { workout ->
                    viewModel.restoreWorkout(workout)
                },
                onDelete = { workout ->
                    viewModel.deleteWorkout(workout)
                },
                onNavigateBack = { navController.navigateUp() }
            )
        }
    }
}

class WorkoutPlayerViewModelFactory(
    private val context: Context,
    private val repository: WorkoutRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(WorkoutPlayerViewModel::class.java)) {
            return WorkoutPlayerViewModel(
                workoutStateStore = WorkoutStateStore(context),
                feedbackManager = FeedbackManager.getInstance(context),
                repository = repository
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

// 临时的状态持有者，实际项目中应该使用更好的状态管理方案
object WorkoutStateHolder {
    var currentWorkout: Workout? = null
    var editingWorkout: Workout? = null
}

@Composable
fun DrawerContent(
    // onNavigate参数未使用，已移除
    onCloseDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showCalculator by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val currentTheme by remember {
        ThemeManager.getThemeColor(context)
    }.collectAsState(initial = ThemeManager.ThemeColor.Default)

    Column(modifier = modifier) {
        // 添加主题选择按钮
        NavigationDrawerItem(
            icon = { Icon(Icons.Default.Palette, "主题设置") },
            label = { Text("主题设置") },
            selected = false,
            onClick = { 
                showThemeDialog = true
                onCloseDrawer()
            }
        )

        // 强壮指数计算器按钮
        NavigationDrawerItem(
            icon = { Icon(Icons.Default.Calculate, "强壮指数计算器") },
            label = { Text("强壮指数计算器") },
            selected = false,
            onClick = { 
                showCalculator = true
                onCloseDrawer()
            }
        )
    }

    // 显示计算器对话框
    if (showCalculator) {
        FfmiCalculatorDialog(onDismiss = { showCalculator = false })
    }

    // 显示主题选择对话框
    if (showThemeDialog) {
        ThemeDialog(
            currentTheme = currentTheme,
            onDismiss = { showThemeDialog = false },
            onThemeSelected = { /* 主题会自动通过 DataStore 更新 */ }
        )
    }
}

@Composable
private fun FfmiCalculatorDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("强壮指数计算器") },
        text = { Text("强壮指数计算器功能实现") },
        confirmButton = { 
            Button(onClick = onDismiss) {
                Text("关闭")
            }
        }
    )
}



@Composable
private fun ThemeDialog(
    // 移除未使用的参数
    // currentTheme: ThemeManager.ThemeColor,
    onDismiss: () -> Unit
    // onThemeSelected: (ThemeManager.ThemeColor) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("主题选择") },
        text = { Text("主题选择对话框功能实现") },
        confirmButton = { 
            Button(onClick = onDismiss) {
                Text("关闭")
            }
        }
    )
} 