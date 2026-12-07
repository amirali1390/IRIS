package com.iris.assistant.util

import android.content.Context
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager

object FlashlightHelper {
    @Volatile private var lastKnownState = false

    @Throws(CameraAccessException::class, IllegalStateException::class)
    fun set(context: Context, enabled: Boolean): Boolean {
        val manager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val cameraId = manager.cameraIdList.firstOrNull { id ->
            manager.getCameraCharacteristics(id)
                .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: throw IllegalStateException("این دستگاه فلش قابل‌کنترل ندارد.")

        manager.setTorchMode(cameraId, enabled)
        lastKnownState = enabled
        return enabled
    }

    @Throws(CameraAccessException::class, IllegalStateException::class)
    fun toggle(context: Context): Boolean {
        val manager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val cameraId = manager.cameraIdList.firstOrNull { id ->
            manager.getCameraCharacteristics(id)
                .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: throw IllegalStateException("این دستگاه فلش قابل‌کنترل ندارد.")
        val current = try {
            manager.getTorchMode(cameraId)
        } catch (_: Exception) {
            lastKnownState
        }
        return set(context, !current)
    }
}
