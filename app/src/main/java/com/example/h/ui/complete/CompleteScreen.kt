package com.example.h.ui.complete

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.h.util.FeedbackManager
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun CompleteScreen(
    onNavigateToHome: () -> Unit,
    totalDuration: Int = 0,
    workoutName: String = ""
) {
    // 获取 Context
    val context = LocalContext.current
    
    // 使用 FeedbackManager
    val feedbackManager = remember { FeedbackManager.getInstance(context) }
    
    // 在页面进入时播放音效
    LaunchedEffect(Unit) {
        feedbackManager.playOverSound()
    }
    
    // 在页面销毁时释放资源
    DisposableEffect(Unit) {
        onDispose {
            feedbackManager.release()
        }
    }

    // 获取当前日期和时间
    val currentDateTime = remember {
        SimpleDateFormat("yyyy年MM月dd日 HH:mm", Locale.getDefault()).format(Date())
    }

    // 完成页面UI
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp),
            modifier = Modifier.padding(32.dp)
        ) {
            // 恭喜文案
            Text(
                text = "恭喜完成训练！",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.primary
            )
            
            // 显示完成的课程名称
            if (workoutName.isNotEmpty()) {
                Text(
                    text = workoutName,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // 显示完成日期和时间
            Text(
                text = "完成时间: $currentDateTime",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            
            // 显示总耗时
            Text(
                text = "总耗时: ${formatDuration(totalDuration)}",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            
            Spacer(modifier = Modifier.height(32.dp))
            
            // 完成按钮
            Button(
                onClick = onNavigateToHome,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text("返回主页")
            }
        }
    }
}

// 格式化时间
private fun formatDuration(seconds: Int): String {
    val minutes = seconds / 60
    val remainingSeconds = seconds % 60
    return "${minutes}分${remainingSeconds}秒"
} 