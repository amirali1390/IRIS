package com.iris.assistant.tools

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.ContextCompat
import com.iris.assistant.agent.Tool
import com.iris.assistant.agent.ToolParameter
import com.iris.assistant.agent.ToolResult
import com.iris.assistant.util.ContactHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class CallTool(private val context: Context) : Tool {
    override val name = "make_call"
    override val description = "Open the dialer for a contact after user confirmation"
    override val parameters = listOf(ToolParameter("contact", "Contact name to call"))
    override val isSensitive = true
    override val requiredPermissions = listOf(Manifest.permission.READ_CONTACTS)

    override suspend fun execute(params: Map<String, String>): ToolResult {
        val contact = params["contact"] ?: return ToolResult.InvalidInput("contact name missing")

        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            return ToolResult.NeedsPermission(Manifest.permission.READ_CONTACTS, "برای پیدا کردن شماره‌ی $contact به دسترسی مخاطبین نیاز دارم.")
        }
        val number = withContext(Dispatchers.IO) { ContactHelper.findPhoneByName(context, contact) }
            ?: return ToolResult.Failure("مخاطب یکتایی با نام «$contact» پیدا نکردم؛ ممکنه چند مخاطب مشابه یا چند شماره داشته باشی.")

        return ToolResult.NeedsConfirmation(
            prompt = "می‌خوای با $contact تماس بگیرم؟",
            onConfirm = {
                try {
                    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    context.startActivity(intent)
                    ToolResult.Success("شماره‌گیر برای تماس با $contact باز شد؛ برای شروع تماس دکمه تماس را بزن.")
                } catch (e: Exception) {
                    ToolResult.Failure("تماس ناموفق بود: ${e.message}")
                }
            }
        )
    }
}
