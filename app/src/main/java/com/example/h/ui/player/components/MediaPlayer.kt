package com.example.h.ui.player.components

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage

@Composable
fun WorkoutMedia(
    mediaUrl: String?,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    if (mediaUrl == null) {
        // 显示默认占位图
        Box(
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant)
        )
        return
    }

    // 判断媒体类型
    when {
        mediaUrl.endsWith(".mp4", ignoreCase = true) -> {
            VideoPlayer(
                videoUri = mediaUrl,
                isPlaying = isPlaying,
                modifier = modifier
            )
        }
        mediaUrl.endsWith(".gif", ignoreCase = true) -> {
            GifImage(
                imageUrl = mediaUrl,
                modifier = modifier
            )
        }
        else -> {
            StaticImage(
                imageUrl = mediaUrl,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun VideoPlayer(
    videoUri: String,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    
    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(Uri.parse(videoUri)))
            repeatMode = Player.REPEAT_MODE_ALL
            prepare()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            exoPlayer.release()
        }
    }

    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            exoPlayer.play()
        } else {
            exoPlayer.pause()
        }
    }

    AndroidView(
        factory = { context ->
            PlayerView(context).apply {
                player = exoPlayer
                useController = false // 隐藏播放控制器
            }
        },
        modifier = modifier
    )
}

@Composable
private fun GifImage(
    imageUrl: String,
    modifier: Modifier = Modifier
) {
    AsyncImage(
        model = imageUrl,
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier
    )
}

@Composable
private fun StaticImage(
    imageUrl: String,
    modifier: Modifier = Modifier
) {
    AsyncImage(
        model = imageUrl,
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier
    )
} 