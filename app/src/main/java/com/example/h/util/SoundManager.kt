package com.example.h.util

import android.content.Context
import android.media.MediaPlayer
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.h.R

class SoundManager(private val context: Context) {
    private var mediaPlayer: MediaPlayer? = null
    private val vibrator: Vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
        vibratorManager.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }

    fun playTickSound() {
        playSound(R.raw.tick)
    }

    fun playStartSound() {
        playSound(R.raw.start)
    }

    fun playEndSound() {
        playSound(R.raw.over)
    }

    fun playOverSound() {
        try {
            android.util.Log.d("SoundManager", "Playing over sound")
            
            mediaPlayer?.release()
            mediaPlayer = MediaPlayer.create(context, R.raw.over).apply {
                setOnCompletionListener { 
                    android.util.Log.d("SoundManager", "Over sound completed")
                    release() 
                }
                start()
            }
        } catch (e: Exception) {
            android.util.Log.e("SoundManager", "Error playing over sound", e)
            e.printStackTrace()
        }
    }

    fun playCompleteSound() {
        playOverSound()
    }

    private fun playSound(resourceId: Int) {
        try {
            mediaPlayer?.release()
            mediaPlayer = MediaPlayer.create(context, resourceId).apply {
                setOnCompletionListener { release() }
                start()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun vibrate(duration: Long = 100) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(duration, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(duration)
        }
    }

    fun release() {
        mediaPlayer?.release()
        mediaPlayer = null
    }
} 