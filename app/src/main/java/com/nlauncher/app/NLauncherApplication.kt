package com.nlauncher.app

import android.app.Application
import com.nlauncher.app.data.AppRepository
import com.nlauncher.app.data.AtAGlanceRepository
import com.nlauncher.app.data.ContactSearchRepository
import com.nlauncher.app.data.LauncherPrefsRepository
import com.nlauncher.app.data.WidgetHostController
import com.nlauncher.app.service.NotificationBadgeRepository

class NLauncherApplication : Application() {
    lateinit var prefsRepository: LauncherPrefsRepository
        private set
    lateinit var appRepository: AppRepository
        private set
    lateinit var notificationBadgeRepository: NotificationBadgeRepository
        private set
    lateinit var atAGlanceRepository: AtAGlanceRepository
        private set
    lateinit var widgetHostController: WidgetHostController
        private set
    lateinit var contactSearchRepository: ContactSearchRepository
        private set

    override fun onCreate() {
        super.onCreate()
        prefsRepository = LauncherPrefsRepository(this)
        notificationBadgeRepository = NotificationBadgeRepository()
        appRepository = AppRepository(this)
        atAGlanceRepository = AtAGlanceRepository(this)
        widgetHostController = WidgetHostController(this)
        contactSearchRepository = ContactSearchRepository(this)
    }
}
