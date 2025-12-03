package com.example.h.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*

/**
 * 四阶段训练进度条组件
 * @param concentricMs 向心阶段时长（毫秒）
 * @param topPauseMs 顶峰收缩停顿时长（毫秒）
 * @param eccentricMs 离心阶段时长（毫秒）
 * @param bottomPauseMs 底部停顿时长（毫秒）
 * @param height 进度条高度
 */
@Composable
fun TempoProgressBar(
    concentricMs: Int,
    topPauseMs: Int,
    eccentricMs: Int,
    bottomPauseMs: Int,
    height: Double,
    isActive: Boolean = true
) {
    // 总时长
    val totalDuration = concentricMs + topPauseMs + eccentricMs + bottomPauseMs
    
    // 动画控制器
    val animationState = remember {
        Animatable(0f)
    }
    
    // 启动动画
    LaunchedEffect(concentricMs, topPauseMs, eccentricMs, bottomPauseMs, isActive) {
        animationState.snapTo(0f)
        launch {
            while (isActive) {
                // 向心阶段
                animationState.animateTo(1f, animationSpec = tween(concentricMs, easing = LinearEasing))
                // 顶峰收缩停顿
                delay(topPauseMs.toLong())
                // 离心阶段
                animationState.animateTo(0f, animationSpec = tween(eccentricMs, easing = LinearEasing))
                // 底部停顿
                delay(bottomPauseMs.toLong())
            }
        }
    }
    
    // 当前动画进度（0f-1f）
    val animatedValue = animationState.value
    
    // 当前阶段
    val currentPhase = remember {
        mutableStateOf("Concentric")
    }
    
    // 跟踪当前阶段
    LaunchedEffect(concentricMs, topPauseMs, eccentricMs, bottomPauseMs, isActive) {
        if (!isActive) {
            currentPhase.value = "Concentric"
            return@LaunchedEffect
        }
        
        while (isActive) {
            currentPhase.value = "Concentric"
            delay(concentricMs.toLong())
            currentPhase.value = "TopPause"
            delay(topPauseMs.toLong())
            currentPhase.value = "Eccentric"
            delay(eccentricMs.toLong())
            currentPhase.value = "BottomPause"
            delay(bottomPauseMs.toLong())
        }
        
        // 暂停时重置到初始阶段
        currentPhase.value = "Concentric"
    }
    
    // 绘制进度条
    Canvas(
        modifier = Modifier
            .width(100.dp)
            .height(height.dp)
    ) {
        val canvasWidth = size.width
        val canvasHeight = size.height
        val strokeWidth = 8.dp.toPx()
        
        when (currentPhase.value) {
            "Concentric" -> {
                // 向心阶段：从中间向上生长，亮绿色 #00FF57
                drawLine(
                    color = Color(0xFF00FF57),
                    start = Offset(canvasWidth / 2, canvasHeight / 2),
                    end = Offset(canvasWidth / 2, canvasHeight / 2 - (canvasHeight / 2) * animatedValue),
                    strokeWidth = strokeWidth
                )
            }
            "TopPause" -> {
                // 顶峰收缩停顿：顶部水平细线，金黄色 #FFD700
                drawLine(
                    color = Color(0xFFFFD700),
                    start = Offset(0f, 0f),
                    end = Offset(canvasWidth * animatedValue, 0f),
                    strokeWidth = strokeWidth / 2
                )
            }
            "Eccentric" -> {
                // 离心阶段：从顶部向下缩回，亮红色 #FF3B30
                drawLine(
                    color = Color(0xFFFF3B30),
                    start = Offset(canvasWidth / 2, 0f),
                    end = Offset(canvasWidth / 2, (canvasHeight / 2) * (1 - animatedValue)),
                    strokeWidth = strokeWidth
                )
            }
            "BottomPause" -> {
                // 底部停顿：底部水平细线，深蓝色 #1E90FF
                drawLine(
                    color = Color(0xFF1E90FF),
                    start = Offset(0f, canvasHeight),
                    end = Offset(canvasWidth * animatedValue, canvasHeight),
                    strokeWidth = strokeWidth / 2
                )
            }
        }
    }
}
