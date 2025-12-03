package com.example.h.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 2D动作路径指示器组件
 * 显示一个梯形波路径，包含向心、顶峰收缩、离心和底部停顿四个阶段
 * @param concentricMs 向心阶段时长（毫秒）
 * @param topPauseMs 顶峰收缩停顿时长（毫秒）
 * @param eccentricMs 离心阶段时长（毫秒）
 * @param bottomPauseMs 底部停顿时长（毫秒）
 * @param height 组件高度
 * @param isActive 是否激活动画
 */
@Composable
fun ActionPathIndicator(
    concentricMs: Int,
    topPauseMs: Int,
    eccentricMs: Int,
    bottomPauseMs: Int,
    height: Dp = 150.dp,
    isActive: Boolean = true
) {
    // 计算总动画时长
    val totalDurationMs = concentricMs + topPauseMs + eccentricMs + bottomPauseMs
    
    // 创建动画值 - 使用0到1之间的值表示整个路径的进度
    val animationProgress = remember {
        Animatable(0f)
    }
    
    // 当isActive状态改变时控制动画
    LaunchedEffect(isActive, concentricMs, topPauseMs, eccentricMs, bottomPauseMs) {
        if (isActive) {
            // 如果组件处于活动状态，启动无限循环动画
            animationProgress.animateTo(
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = totalDurationMs,
                        easing = LinearEasing
                    ),
                    repeatMode = RepeatMode.Restart
                )
            )
        } else {
            // 如果组件不处于活动状态，暂停动画
            animationProgress.stop()
        }
    }
    
    // 保存计算出的路径点和指示器位置
    val (pathPoints, indicatorPosition) = remember(animationProgress.value, concentricMs, topPauseMs, eccentricMs, bottomPauseMs) {
        calculatePathAndIndicatorPosition(
            animationProgress = animationProgress.value,
            concentricMs = concentricMs,
            topPauseMs = topPauseMs,
            eccentricMs = eccentricMs,
            bottomPauseMs = bottomPauseMs,
            totalDurationMs = totalDurationMs
        )
    }
    
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .padding(8.dp)
    ) {
        // 绘制路径和指示器
        Canvas(modifier = Modifier.fillMaxSize()) {
            // 获取实际画布尺寸
            val canvasWidth = size.width
            val canvasHeight = size.height
            
            // 计算实际路径点（将相对坐标转换为实际画布坐标）
            val actualPathPoints = pathPoints.map {
                Offset(
                    x = it.x * canvasWidth,
                    y = it.y * canvasHeight
                )
            }
            
            // 计算实际指示器位置
            val actualIndicatorPosition = Offset(
                x = indicatorPosition.x * canvasWidth,
                y = indicatorPosition.y * canvasHeight
            )
            
            // 绘制路径线条 - 不同阶段使用不同颜色
            drawLine(
                start = actualPathPoints[0],
                end = actualPathPoints[1],
                color = Color.Green,
                strokeWidth = 4f,
                cap = StrokeCap.Round
            )
            drawLine(
                start = actualPathPoints[1],
                end = actualPathPoints[2],
                color = Color.Yellow,
                strokeWidth = 4f,
                cap = StrokeCap.Round
            )
            drawLine(
                start = actualPathPoints[2],
                end = actualPathPoints[3],
                color = Color.Red,
                strokeWidth = 4f,
                cap = StrokeCap.Round
            )
            drawLine(
                start = actualPathPoints[3],
                end = actualPathPoints[0],
                color = Color.Blue,
                strokeWidth = 4f,
                cap = StrokeCap.Round
            )
            
            // 绘制圆形指示器 - 使用双层设计增强视觉效果
            drawCircle(
                color = Color.Black,
                radius = 12f,
                center = actualIndicatorPosition
            )
            drawCircle(
                color = Color.White,
                radius = 8f,
                center = actualIndicatorPosition
            )
        }
        
        // 显示阶段标签 - 底部居中显示，颜色与路径对应
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "向心",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = Color.Green
            )
            Text(
                text = "顶峰",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = Color.Yellow
            )
            Text(
                text = "离心",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = Color.Red
            )
            Text(
                text = "底部",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = Color.Blue
            )
        }
    }
}

// 计算路径点和指示器位置
private fun calculatePathAndIndicatorPosition(
    animationProgress: Float,
    concentricMs: Int,
    topPauseMs: Int,
    eccentricMs: Int,
    bottomPauseMs: Int,
    totalDurationMs: Int
): Pair<List<Offset>, Offset> {
    // 计算各阶段的时间百分比
    val concentricPercentage = concentricMs.toFloat() / totalDurationMs
    val topPausePercentage = topPauseMs.toFloat() / totalDurationMs
    val eccentricPercentage = eccentricMs.toFloat() / totalDurationMs
    val bottomPausePercentage = bottomPauseMs.toFloat() / totalDurationMs
    
    // 根据时间参数动态计算路径点位置
    // 基础坐标定义
    val leftBottomX = 0.1f
    val rightBottomX = 0.9f
    val bottomY = 0.7f
    val topY = 0.3f
    
    // 计算顶部点的X坐标，根据顶峰收缩时间动态调整
    // 当顶峰收缩时间为0时，顶部左右点合并为一个点
    val centerX = 0.5f
    val topLeftX = if (topPauseMs > 0) {
        // 根据顶峰收缩时间比例调整顶部左侧点位置
        centerX - topPausePercentage * 0.5f
    } else {
        centerX  // 合并为中心点
    }
    val topRightX = if (topPauseMs > 0) {
        // 根据顶峰收缩时间比例调整顶部右侧点位置
        centerX + topPausePercentage * 0.5f
    } else {
        centerX  // 合并为中心点
    }
    
    // 根据向心和离心时间比例调整路径斜率
    // 计算时间比率 - 用于调整斜率
    val timeRatio = if (concentricMs > 0 && eccentricMs > 0) {
        concentricMs.toFloat() / eccentricMs.toFloat()
    } else {
        1.0f
    }
    
    // 辅助函数：限制值在指定范围内
    fun clamp(value: Float, min: Float, max: Float): Float {
        return if (value < min) min else if (value > max) max else value
    }
    
    // 调整向心和离心阶段的X坐标，基于时间比率，并确保不会超出合理范围
    val adjustedTopLeftX = clamp(
        value = if (timeRatio > 1.0f) {
            // 向心时间较长，向心阶段路径更平缓（更靠右）
            topLeftX + (0.3f * (timeRatio - 1.0f)) // 增加调整因子使效果更明显
        } else {
            topLeftX
        },
        min = leftBottomX + 0.1f, // 确保不与底部左侧点太近
        max = centerX // 确保不超过中心点
    )
    
    val adjustedTopRightX = clamp(
        value = if (timeRatio < 1.0f) {
            // 离心时间较长，离心阶段路径更平缓（更靠左）
            topRightX - (0.3f * (1.0f - timeRatio)) // 增加调整因子使效果更明显
        } else {
            topRightX
        },
        min = centerX, // 确保不超过中心点
        max = rightBottomX - 0.1f // 确保不与底部右侧点太近
    )
    
    // 构建动态路径点
    val pathPoints = listOf(
        Offset(leftBottomX, bottomY),      // 底部左侧（起点）
        Offset(adjustedTopLeftX, topY),    // 顶部左侧（向心阶段终点）
        Offset(adjustedTopRightX, topY),   // 顶部右侧（顶峰阶段终点）
        Offset(rightBottomX, bottomY)      // 底部右侧（离心阶段终点）
    )
    
    // 根据当前动画进度确定指示器位置
    val indicatorPosition = when {
        // 向心阶段（0% - concentricPercentage）
        animationProgress < concentricPercentage -> {
            val phaseProgress = animationProgress / concentricPercentage
            // 从底部左侧到顶部左侧 - 斜向上
            Offset(
                x = pathPoints[0].x + (pathPoints[1].x - pathPoints[0].x) * phaseProgress,
                y = pathPoints[0].y - (pathPoints[0].y - pathPoints[1].y) * phaseProgress
            )
        }
        // 顶峰阶段（concentricPercentage - concentricPercentage + topPausePercentage）
        animationProgress < concentricPercentage + topPausePercentage -> {
            val phaseProgress = 
                (animationProgress - concentricPercentage) / topPausePercentage
            // 从顶部左侧到顶部右侧 - 水平向右
            Offset(
                x = pathPoints[1].x + (pathPoints[2].x - pathPoints[1].x) * phaseProgress,
                y = pathPoints[1].y
            )
        }
        // 离心阶段（concentricPercentage + topPausePercentage - 
        //         concentricPercentage + topPausePercentage + eccentricPercentage）
        animationProgress < concentricPercentage + topPausePercentage + eccentricPercentage -> {
            val phaseProgress = 
                (animationProgress - concentricPercentage - topPausePercentage) / eccentricPercentage
            // 从顶部右侧到底部右侧 - 斜向下
            Offset(
                x = pathPoints[2].x + (pathPoints[3].x - pathPoints[2].x) * phaseProgress,
                y = pathPoints[2].y + (pathPoints[3].y - pathPoints[2].y) * phaseProgress
            )
        }
        // 底部阶段（剩余部分）
        else -> {
            val phaseProgress = 
                (animationProgress - concentricPercentage - topPausePercentage - eccentricPercentage) / bottomPausePercentage
            // 从底部右侧到底部左侧 - 水平向左
            Offset(
                x = pathPoints[3].x - (pathPoints[3].x - pathPoints[0].x) * phaseProgress,
                y = pathPoints[3].y
            )
        }
    }
    
    return Pair(pathPoints, indicatorPosition)
}

// 预览函数，用于测试不同时间参数组合
@androidx.compose.ui.tooling.preview.Preview
@Composable
private fun ActionPathIndicatorPreview() {
    androidx.compose.material3.MaterialTheme {
        Column(modifier = Modifier.fillMaxSize()) {
            // 测试1: 标准时间配置
            ActionPathIndicator(
                concentricMs = 1000,    // 向心1秒
                topPauseMs = 500,       // 顶峰0.5秒
                eccentricMs = 2000,     // 离心2秒
                bottomPauseMs = 500,    // 底部0.5秒
                isActive = false        // 预览模式不激活动画
            )
            
            // 测试2: 顶峰收缩时间为0
            ActionPathIndicator(
                concentricMs = 1000,
                topPauseMs = 0,         // 顶峰0秒，应该合并顶部点
                eccentricMs = 2000,
                bottomPauseMs = 500,
                isActive = false
            )
            
            // 测试3: 向心时间长于离心时间
            ActionPathIndicator(
                concentricMs = 3000,    // 向心3秒（较长）
                topPauseMs = 500,
                eccentricMs = 1000,     // 离心1秒（较短）
                bottomPauseMs = 500,
                isActive = false
            )
            
            // 测试4: 离心时间长于向心时间
            ActionPathIndicator(
                concentricMs = 500,     // 向心0.5秒（较短）
                topPauseMs = 500,
                eccentricMs = 3000,     // 离心3秒（较长）
                bottomPauseMs = 500,
                isActive = false
            )
        }
    }
}