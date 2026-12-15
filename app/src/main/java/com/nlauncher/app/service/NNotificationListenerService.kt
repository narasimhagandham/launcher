package com.nlauncher.app.service

import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.nlauncher.app.NLauncherApplication

class NNotificationListenerService : NotificationListenerService() {
    private val repo: NotificationBadgeRepository?
        get() = (applicationContext as? NLauncherApplication)?.notificationBadgeRepository

    override fun onListenerConnected() {
        super.onListenerConnected()
        val r = repo ?: return
        r.setListenerConnected(true)
        r.onCancelKey = { key ->
            runCatching { cancelNotification(key) }
        }
        r.onClearPackage = { pkg ->
            runCatching {
                activeNotifications
                    ?.filter { it.packageName == pkg }
                    ?.forEach { cancelNotification(it.key) }
            }
        }
        refreshActive()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        repo?.setListenerConnected(false)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        refreshActive()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        refreshActive()
    }

    private fun refreshActive() {
        val r = repo ?: return
        val active = runCatching { activeNotifications?.toList().orEmpty() }.getOrDefault(emptyList())
        r.updateAll(active.map { it.toRawRecord() })
    }

    companion object {
        fun isNotificationAccessGranted(context: Context): Boolean {
            val enabledListeners = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners",
            ) ?: return false
            val component = ComponentName(context, NNotificationListenerService::class.java)
            return enabledListeners.split(':').any { entry ->
                ComponentName.unflattenFromString(entry) == component
            }
        }
    }
}
