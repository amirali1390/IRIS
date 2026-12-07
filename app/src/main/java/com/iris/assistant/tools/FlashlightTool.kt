package com.iris.assistant.tools

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.iris.assistant.agent.Tool
import com.iris.assistant.agent.ToolParameter
import com.iris.assistant.agent.ToolResult
import com.iris.assistant.util.FlashlightHelper

class FlashlightTool(private val context: Context) : Tool {
    override val name = "control_flashlight"
    override val description = "Turn the device flashlight on or off"
    override val parameters = listOf(ToolParameter("state", "on or off"))
    override val requiredPermissions = listOf(Manifest.permission.CAMERA)

    override suspend fun execute(params: Map<String, String>): ToolResult {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            return ToolResult.NeedsPermission(Manifest.permission.CAMERA, "برای کنترل چراغ‌قوه به دسترسی دوربین نیاز دارم.")
        }
        val state = params["state"]?.trim()?.lowercase()
            ?: return ToolResult.InvalidInput("وضعیت چراغ‌قوه مشخص نیست؛ روشن یا خاموش؟")
        val enabled = when (state) {
            "on", "روشن", "روشن کن" -> true
            "off", "خاموش", "خاموش کن" -> false
            else -> return ToolResult.InvalidInput("وضعیت نامعتبر است؛ فقط on یا off قابل قبول است.")
        }
        return try {
            FlashlightHelper.set(context, enabled)
            ToolResult.Success(if (enabled) "چراغ‌قوه روشن شد" else "چراغ‌قوه خاموش شد")
        } catch (e: Exception) {
            ToolResult.Failure("کنترل چراغ‌قوه ناموفق بود: ${e.message ?: "خطای ناشناخته"}")
        }
    }
}
