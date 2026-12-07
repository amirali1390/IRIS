package com.iris.assistant.util

import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import java.util.concurrent.atomic.AtomicBoolean

object TranslatorHelper {
    suspend fun translateFaToEn(text: String): String {
        return translate(text, TranslateLanguage.PERSIAN, TranslateLanguage.ENGLISH)
    }

    suspend fun translateEnToFa(text: String): String {
        return translate(text, TranslateLanguage.ENGLISH, TranslateLanguage.PERSIAN)
    }

    private suspend fun translate(text: String, from: String, to: String): String {
        val options = TranslatorOptions.Builder()
            .setSourceLanguage(from)
            .setTargetLanguage(to)
            .build()
        val translator = Translation.getClient(options)
        val closed = AtomicBoolean(false)
        fun closeOnce() {
            if (closed.compareAndSet(false, true)) translator.close()
        }
        return try {
            suspendCancellableCoroutine { cont ->
                cont.invokeOnCancellation { closeOnce() }
                try {
                    translator.downloadModelIfNeeded()
                        .addOnSuccessListener {
                            if (cont.isActive) {
                                try {
                                    translator.translate(text)
                                        .addOnSuccessListener { if (cont.isActive) cont.resume(it) }
                                        .addOnFailureListener { if (cont.isActive) cont.resume("خطا در ترجمه") }
                                } catch (_: Exception) {
                                    if (cont.isActive) cont.resume("خطا در ترجمه")
                                }
                            }
                        }
                        .addOnFailureListener { if (cont.isActive) cont.resume("خطا در دانلود مدل") }
                } catch (_: Exception) {
                    if (cont.isActive) cont.resume("خطا در شروع ترجمه")
                }
            }
        } finally {
            closeOnce()
        }
    }
}
