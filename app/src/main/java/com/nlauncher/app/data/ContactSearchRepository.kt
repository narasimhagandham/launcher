package com.nlauncher.app.data

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.provider.Telephony
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ContactMatch(
    val id: Long,
    val name: String,
    val phoneNumber: String,
)

data class MessageMatch(
    val id: Long,
    val threadId: Long,
    val address: String,
    val senderName: String?,
    val body: String,
    val timestamp: Long,
)

class ContactSearchRepository(private val context: Context) {

    fun hasContactsPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED

    fun hasSmsPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) ==
            PackageManager.PERMISSION_GRANTED

    suspend fun searchContacts(query: String, limit: Int = 6): List<ContactMatch> = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.length < 2 || !hasContactsPermission()) return@withContext emptyList()

        val results = mutableListOf<ContactMatch>()
        val seenNumbers = mutableSetOf<String>()
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
        )
        val selection = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY} LIKE ? OR ${ContactsContract.CommonDataKinds.Phone.NUMBER} LIKE ?"
        val likeArg = "%$q%"
        val sortOrder = "${ContactsContract.CommonDataKinds.Phone.TIMES_CONTACTED} DESC, ${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY} ASC"

        runCatching {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                selection,
                arrayOf(likeArg, likeArg),
                sortOrder,
            )?.use { cursor ->
                while (cursor.moveToNext() && results.size < limit) {
                    val id = cursor.getLong(0)
                    val name = cursor.getString(1)?.trim().orEmpty()
                    val number = cursor.getString(2)?.trim().orEmpty()
                    val norm = normalizePhone(number)
                    if (name.isNotBlank() && number.isNotBlank() && seenNumbers.add(norm)) {
                        results.add(ContactMatch(id = id, name = name, phoneNumber = number))
                    }
                }
            }
        }
        results
    }

    suspend fun searchMessages(query: String, limit: Int = 5): List<MessageMatch> = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.length < 2 || !hasSmsPermission()) return@withContext emptyList()

        val results = mutableListOf<MessageMatch>()
        val projection = arrayOf(
            Telephony.Sms._ID,
            Telephony.Sms.THREAD_ID,
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.DATE,
        )
        val selection = "${Telephony.Sms.BODY} LIKE ? OR ${Telephony.Sms.ADDRESS} LIKE ?"
        val likeArg = "%$q%"
        val sortOrder = "${Telephony.Sms.DATE} DESC"

        runCatching {
            context.contentResolver.query(
                Telephony.Sms.CONTENT_URI,
                projection,
                selection,
                arrayOf(likeArg, likeArg),
                sortOrder,
            )?.use { cursor ->
                while (cursor.moveToNext() && results.size < limit) {
                    val id = cursor.getLong(0)
                    val threadId = cursor.getLong(1)
                    val address = cursor.getString(2)?.trim().orEmpty()
                    val body = cursor.getString(3)?.trim().orEmpty()
                    val date = cursor.getLong(4)
                    if (body.isNotBlank() && address.isNotBlank()) {
                        val sender = resolveContactName(address)
                        results.add(
                            MessageMatch(
                                id = id,
                                threadId = threadId,
                                address = address,
                                senderName = sender,
                                body = body,
                                timestamp = date,
                            ),
                        )
                    }
                }
            }
        }
        results
    }

    private fun resolveContactName(phoneNumber: String): String? {
        if (!hasContactsPermission()) return null
        val uri = Uri.withAppendedPath(
            ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
            Uri.encode(phoneNumber),
        )
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()
    }

    companion object {
        fun normalizePhone(raw: String): String =
            raw.filter { it.isDigit() || it == '+' }

        fun isPhoneNumberQuery(query: String): Boolean {
            val t = query.trim()
            val digits = t.count { it.isDigit() }
            return digits >= 3 && t.all { it.isDigit() || it in "+-() ." }
        }

        fun hasCallPermission(context: Context): Boolean =
            ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) ==
                PackageManager.PERMISSION_GRANTED

        // Places the call directly when CALL_PHONE is granted, otherwise falls back to the dialer.
        fun dialNumber(context: Context, number: String) {
            val action = if (hasCallPermission(context)) Intent.ACTION_CALL else Intent.ACTION_DIAL
            runCatching {
                val intent = Intent(action, Uri.parse("tel:${Uri.encode(number)}")).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
        }

        fun sendSms(context: Context, address: String) {
            runCatching {
                val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(address)}")).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
        }

        fun openWhatsAppChat(context: Context, rawPhone: String) {
            val digits = rawPhone.filter { it.isDigit() }
            val normalized = when {
                digits.length == 10 -> "91$digits"
                else -> digits
            }
            val url = "https://wa.me/$normalized"
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                setPackage("com.whatsapp")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val started = runCatching { context.startActivity(intent); true }.getOrDefault(false)
            if (!started) {
                runCatching {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
            }
        }
    }
}
