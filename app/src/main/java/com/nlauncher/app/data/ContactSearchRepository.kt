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
    val apps: List<ConnectedApp> = emptyList(),
)

enum class ConnectedAppType(
    val label: String,
    val packageName: String,
    val mimeTypes: Map<ConnectedAppAction, String>,
) {
    WHATSAPP(
        "WhatsApp",
        "com.whatsapp",
        mapOf(
            ConnectedAppAction.CHAT to "vnd.android.cursor.item/vnd.com.whatsapp.profile",
            ConnectedAppAction.CALL to "vnd.android.cursor.item/vnd.com.whatsapp.voip.call",
            ConnectedAppAction.VIDEO to "vnd.android.cursor.item/vnd.com.whatsapp.video.call",
        ),
    ),
    TELEGRAM(
        "Telegram",
        "org.telegram.messenger",
        mapOf(
            ConnectedAppAction.CHAT to "vnd.android.cursor.item/vnd.org.telegram.messenger.android.profile",
            ConnectedAppAction.CALL to "vnd.android.cursor.item/vnd.org.telegram.messenger.android.call",
        ),
    ),
    MEET(
        "Meet",
        "com.google.android.apps.tachyon",
        mapOf(ConnectedAppAction.VIDEO to "vnd.android.cursor.item/vnd.com.google.android.apps.tachyon.phone"),
    ),
}

// A contact's account in another app; rows maps each supported action to its ContactsContract data row id.
data class ConnectedApp(val type: ConnectedAppType, val rows: Map<ConnectedAppAction, Long>) {
    val actions: List<ConnectedAppAction>
        get() = when {
            rows.isNotEmpty() -> ConnectedAppAction.entries.filter { it in rows }
            else -> listOf(type.mimeTypes.keys.first())
        }

    // Falls back to the app's closest supported action when the preferred one is unavailable.
    fun resolve(preferred: ConnectedAppAction): ConnectedAppAction =
        if (rows.isEmpty() || preferred in rows) preferred else actions.first()
}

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
        val likeArg = "%$q%"
        queryContacts(
            selection = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY} LIKE ? OR ${ContactsContract.CommonDataKinds.Phone.NUMBER} LIKE ?",
            args = arrayOf(likeArg, likeArg),
            sortOrder = "${ContactsContract.CommonDataKinds.Phone.TIMES_CONTACTED} DESC, ${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY} ASC",
            limit = limit,
        )
    }

    // Starred contacts first, then the most frequently contacted ones.
    suspend fun frequentContacts(limit: Int = 5): List<ContactMatch> = withContext(Dispatchers.IO) {
        if (!hasContactsPermission()) return@withContext emptyList()
        queryContacts(
            selection = "${ContactsContract.CommonDataKinds.Phone.STARRED} = 1 OR ${ContactsContract.CommonDataKinds.Phone.TIMES_CONTACTED} > 0",
            args = null,
            sortOrder = "${ContactsContract.CommonDataKinds.Phone.STARRED} DESC, ${ContactsContract.CommonDataKinds.Phone.TIMES_CONTACTED} DESC, ${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY} ASC",
            limit = limit,
        )
    }

    private fun queryContacts(selection: String, args: Array<String>?, sortOrder: String, limit: Int): List<ContactMatch> {
        val results = mutableListOf<ContactMatch>()
        val seenNumbers = mutableSetOf<String>()
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
        )

        runCatching {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                selection,
                args,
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
        val appsByContact = loadConnectedApps(results.map { it.id })
        val installed = ConnectedAppType.values().filter { isPackageInstalled(it.packageName) }
        return results.map { contact ->
            val apps = appsByContact[contact.id].orEmpty().toMutableList()
            // Fallback for installed apps whose contact data rows aren't synced with this contact
            installed.filter { t -> apps.none { it.type == t } }.forEach { apps.add(ConnectedApp(it, emptyMap())) }
            contact.copy(apps = apps.sortedBy { it.type.ordinal })
        }
    }

    private fun isPackageInstalled(pkg: String): Boolean =
        runCatching { context.packageManager.getPackageInfo(pkg, 0); true }.getOrDefault(false)

    private fun loadConnectedApps(contactIds: List<Long>): Map<Long, List<ConnectedApp>> {
        if (contactIds.isEmpty()) return emptyMap()
        val mimeToKey = ConnectedAppType.values().flatMap { t ->
            t.mimeTypes.map { (action, mime) -> mime to (t to action) }
        }.toMap()
        val mimePlaceholders = mimeToKey.keys.joinToString(",") { "?" }
        val idPlaceholders = contactIds.joinToString(",") { "?" }
        val selection = "${ContactsContract.Data.MIMETYPE} IN ($mimePlaceholders) AND " +
            "${ContactsContract.Data.CONTACT_ID} IN ($idPlaceholders)"
        val args = (mimeToKey.keys + contactIds.map { it.toString() }).toTypedArray()
        val rows = mutableMapOf<Pair<Long, ConnectedAppType>, MutableMap<ConnectedAppAction, Long>>()
        runCatching {
            context.contentResolver.query(
                ContactsContract.Data.CONTENT_URI,
                arrayOf(
                    ContactsContract.Data._ID,
                    ContactsContract.Data.CONTACT_ID,
                    ContactsContract.Data.MIMETYPE,
                ),
                selection,
                args,
                null,
            )?.use { c ->
                while (c.moveToNext()) {
                    val (type, action) = mimeToKey[c.getString(2)] ?: continue
                    rows.getOrPut(c.getLong(1) to type) { mutableMapOf() }.putIfAbsent(action, c.getLong(0))
                }
            }
        }
        return rows.entries
            .groupBy({ it.key.first }, { ConnectedApp(it.key.second, it.value) })
            .mapValues { (_, apps) -> apps.sortedBy { it.type.ordinal } }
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

        fun openConnectedApp(context: Context, app: ConnectedApp, preferred: ConnectedAppAction, phone: String) {
            val action = app.resolve(preferred)
            val rowId = app.rows[action]
            if (rowId == null) {
                openWithoutContactRow(context, app.type, phone)
                return
            }
            runCatching {
                val uri = Uri.withAppendedPath(ContactsContract.Data.CONTENT_URI, rowId.toString())
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, app.type.mimeTypes.getValue(action))
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
        }

        private fun openWithoutContactRow(context: Context, type: ConnectedAppType, phone: String) {
            when (type) {
                ConnectedAppType.WHATSAPP -> openWhatsAppChat(context, phone)
                ConnectedAppType.TELEGRAM -> runCatching {
                    val digits = phone.filter { it.isDigit() }
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse("tg://resolve?phone=$digits"))
                            .setPackage(type.packageName)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
                ConnectedAppType.MEET -> runCatching {
                    context.packageManager.getLaunchIntentForPackage(type.packageName)
                        ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        ?.let { context.startActivity(it) }
                }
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
