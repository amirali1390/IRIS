package com.iris.assistant.util

import android.content.Context
import android.media.AudioManager
import android.view.KeyEvent

object MediaControlHelper {
    fun playPause(context: Context) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (am.isMusicActive) {
            dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_PAUSE)
        } else {
            dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY)
        }
    }

    fun next(context: Context) = dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT)
    fun previous(context: Context) = dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS)

    private fun dispatchMediaKey(context: Context, keyCode: Int) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
    }
}
