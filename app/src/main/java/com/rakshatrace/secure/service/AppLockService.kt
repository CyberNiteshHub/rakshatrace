package com.rakshatrace.secure.service

import android.app.*
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.Process
import androidx.core.app.NotificationCompat
import com.rakshatrace.secure.data.datastore.AppSettingsDataStore
import com.rakshatrace.secure.features.tools.AppLockActivity
import com.rakshatrace.secure.features.tools.Whitelister
import com.rakshatrace.secure.utils.RakshaLog
import kotlinx.coroutines.*

class AppLockService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var monitorJob: Job? = null
    private lateinit var usageStatsManager: UsageStatsManager
    private lateinit var dataStore: AppSettingsDataStore
    
    private var currentLockedPackages = emptySet<String>()
    private var lastIntentTime: Long = 0

    private val screenOffReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_OFF) {
                Whitelister.clear()
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        usageStatsManager = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        dataStore = AppSettingsDataStore(this)
        
        // Collect locked packages in background
        serviceScope.launch {
            dataStore.lockedPackagesFlow.collect {
                currentLockedPackages = it
            }
        }
        
        val filter = android.content.IntentFilter(Intent.ACTION_SCREEN_OFF)
        registerReceiver(screenOffReceiver, filter)
        
        startForegroundService()
        startMonitoring()
    }

    private fun startForegroundService() {
        val channelId = "app_lock_service_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "App Locker Protection",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("App Locker is Active")
            .setContentText("Protecting your applications in real-time.")
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .build()

        startForeground(1005, notification) // Changed ID to 1005 to prevent conflict
    }

    private fun startMonitoring() {
        monitorJob?.cancel()
        monitorJob = serviceScope.launch {
            var checkCount = 0
            while (isActive) {
                try {
                    // 1. Permission Guard: Every 10 iterations (~5 seconds), verify permission
                    if (checkCount % 10 == 0) {
                        if (!hasUsageStatsPermission()) {
                            RakshaLog.e("AppLockService", "Usage Stats permission revoked by user!")
                            updateNotification(isPermissionMissing = true)
                        } else {
                            updateNotification(isPermissionMissing = false)
                        }
                    }
                    checkCount++

                    // 2. Dormant state: If lock screen is already visible, don't waste CPU querying usage stats
                    if (!AppLockActivity.isActivityVisible) {
                        val foregroundApp = getForegroundApp()
                        
                        if (foregroundApp != null && foregroundApp != packageName) {
                            if (currentLockedPackages.contains(foregroundApp)) {
                                if (!Whitelister.isWhitelisted(foregroundApp)) {
                                    val currentTime = System.currentTimeMillis()
                                    if (currentTime - lastIntentTime > 500) {
                                        lastIntentTime = currentTime
                                        launchLockScreen(foregroundApp)
                                    }
                                }
                            }
                        }
                    }
                } catch (e: Exception) {
                    RakshaLog.e("AppLockService", "Error in monitoring loop: ${e.message}")
                }
                delay(500) // Optimal polling frequency
            }
        }
    }

    private fun hasUsageStatsPermission(): Boolean {
        val appOps = getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), packageName)
        } else {
            appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    private fun updateNotification(isPermissionMissing: Boolean) {
        val channelId = "app_lock_service_channel"
        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle(if (isPermissionMissing) "App Protection Paused" else "App Locker is Active")
            .setContentText(if (isPermissionMissing) "Permission Required - Tap to restore protection." else "Protecting your applications in real-time.")
            .setSmallIcon(if (isPermissionMissing) android.R.drawable.ic_dialog_alert else android.R.drawable.ic_lock_idle_lock)
            .setPriority(if (isPermissionMissing) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .build()
        
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(1005, notification) // Updated ID here too
    }

    private fun getForegroundApp(): String? {
        return try {
            val time = System.currentTimeMillis()
            // Query last 1 second instead of 2 for better accuracy
            val usageEvents = usageStatsManager.queryEvents(time - 1000, time)
            val event = UsageEvents.Event()
            var lastPackageName: String? = null
            
            while (usageEvents.hasNextEvent()) {
                usageEvents.getNextEvent(event)
                if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED || 
                    event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND) {
                    lastPackageName = event.packageName
                }
            }
            lastPackageName
        } catch (e: Exception) {
            RakshaLog.e("AppLockService", "Failed to query usage stats: ${e.message}")
            null
        }
    }

    private fun launchLockScreen(packageName: String) {
        val intent = Intent(this, AppLockActivity::class.java).apply {
            putExtra("PACKAGE_NAME", packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION)
        }
        startActivity(intent)
    }

    override fun onDestroy() {
        super.onDestroy()
        unregisterReceiver(screenOffReceiver)
        serviceScope.cancel()
    }
    
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }
}
