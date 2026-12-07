package com.iris.assistant.util

import android.content.Context
import android.provider.ContactsContract

object ContactHelper {
    /** Returns a number only when the name resolves unambiguously. */
    fun findPhoneByName(context: Context, name: String): String? {
        val queryName = normalize(name)
        if (queryName.isBlank()) return null

        val matches = mutableListOf<Pair<String, String>>()
        val cursor = context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            ),
            null,
            null,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " COLLATE NOCASE ASC"
        ) ?: return null

        cursor.use {
            val nameIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numberIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            if (nameIndex < 0 || numberIndex < 0) return null
            while (it.moveToNext()) {
                val displayName = it.getString(nameIndex).orEmpty()
                val number = it.getString(numberIndex).orEmpty()
                if (number.isNotBlank() && normalize(displayName).contains(queryName)) {
                    matches += displayName to number
                }
            }
        }

        val exact = matches.filter { normalize(it.first) == queryName }
        val candidates = if (exact.isNotEmpty()) exact else matches
        val distinctNumbers = candidates.map { it.second }.distinct()
        return distinctNumbers.singleOrNull()
    }

    private fun normalize(value: String): String = value
        .trim()
        .lowercase()
        .replace('ي', 'ی')
        .replace('ك', 'ک')
        .replace(Regex("\s+"), " ")
}
