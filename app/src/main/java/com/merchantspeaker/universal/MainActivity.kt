package com.merchantspeaker.universal

import android.Manifest
import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.merchantspeaker.universal.audio.SpeechEngine
import com.merchantspeaker.universal.core.IndonesianTerbilang
import com.merchantspeaker.universal.core.MerchantRegistry
import com.merchantspeaker.universal.core.SpeechTemplateFormatter
import com.merchantspeaker.universal.core.UniversalNotificationParser
import com.merchantspeaker.universal.data.LogLevel
import com.merchantspeaker.universal.data.ServiceHealthMonitor
import com.merchantspeaker.universal.data.SettingsRepository
import com.merchantspeaker.universal.data.TransactionRepository
import com.merchantspeaker.universal.data.VoiceGender
import com.merchantspeaker.universal.service.ServiceUtils
import com.merchantspeaker.universal.service.SoundboxForegroundService
import com.merchantspeaker.universal.service.UniversalNotificationListener
import com.merchantspeaker.universal.service.WatchdogWorker
import com.merchantspeaker.universal.ui.MerchantUiItem
import com.merchantspeaker.universal.ui.PermissionChecklistState
import com.merchantspeaker.universal.ui.SoundboxScreen
import com.merchantspeaker.universal.ui.theme.MerchantSpeakerTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {

    private var permissionState by mutableStateOf(
        PermissionChecklistState(
            hasNotificationListener = false,
            hasPostNotifications = true,
            isIgnoringBatteryOpt = false
        )
    )
    private var installedRefreshTick by mutableStateOf(0)

    private val postNotifLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        refreshPermissionsAndServices()
        if (!granted) {
            Toast.makeText(
                this,
                "Izin notifikasi diperlukan agar layanan tetap aktif di Android 13+",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SettingsRepository.init(this)
        TransactionRepository.init(this)
        SpeechEngine.init(this)
        SpeechEngine.prewarm()
        refreshPermissionsAndServices()

        setContent {
            MerchantSpeakerTheme {
                val health by ServiceHealthMonitor.state.collectAsStateWithLifecycle()
                val settings by SettingsRepository.settings.collectAsStateWithLifecycle()
                val records by TransactionRepository.records.collectAsStateWithLifecycle()
                val todayTotal by TransactionRepository.todayTotal.collectAsStateWithLifecycle()
                val todayCount by TransactionRepository.todayCount.collectAsStateWithLifecycle()

                val merchantItems = remember(settings, installedRefreshTick) {
                    MerchantRegistry.allMerchants(settings.customMerchants).map { profile ->
                        MerchantUiItem(
                            profile = profile,
                            isInstalled = ServiceUtils.isAnyPackageInstalled(this, profile.packageNames),
                            isEnabled = profile.id in settings.enabledMerchantIds
                        )
                    }
                }

                SoundboxScreen(
                    health = health,
                    settings = settings,
                    permissions = permissionState,
                    merchantItems = merchantItems,
                    records = records,
                    todayTotal = todayTotal,
                    todayCount = todayCount,
                    onOpenListenerSettings = { openNotificationListenerSettings() },
                    onRequestPostNotifications = { requestPostNotifications() },
                    onRequestBatteryOptimization = { requestIgnoreBatteryOptimization() },
                    onOpenMiuiAutostart = { openMiuiAutostartSettings() },
                    onToggleMerchant = { id, enabled ->
                        SettingsRepository.toggleMerchant(id, enabled)
                        if (ServiceHealthMonitor.state.value.isForegroundRunning) {
                            SoundboxForegroundService.start(this)
                        }
                    },
                    onEnableInstalledMerchants = {
                        val installedIds = merchantItems.filter { it.isInstalled }.map { it.profile.id }.toSet()
                        if (installedIds.isEmpty()) {
                            Toast.makeText(this, "Tidak ada merchant bawaan terdeteksi terpasang", Toast.LENGTH_SHORT).show()
                        } else {
                            SettingsRepository.enableMerchants(installedIds)
                            Toast.makeText(this, "${installedIds.size} merchant terpasang diaktifkan", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onAddCustomMerchant = { name, pkg ->
                        SettingsRepository.addCustomMerchant(name, pkg)
                        Toast.makeText(this, "Merchant \"$name\" ditambahkan", Toast.LENGTH_SHORT).show()
                    },
                    onRemoveCustomMerchant = { id ->
                        SettingsRepository.removeCustomMerchant(id)
                    },
                    onTestSound = {
                        val currentSettings = SettingsRepository.settings.value
                        val sampleMerchant = MerchantRegistry.allMerchants(currentSettings.customMerchants)
                            .firstOrNull { it.id in currentSettings.enabledMerchantIds }
                            ?: MerchantRegistry.builtInMerchants.first()
                        val spoken = SpeechTemplateFormatter.render(
                            template = currentSettings.speechTemplate,
                            merchantSpokenName = sampleMerchant.spokenName,
                            amount = 50_000L,
                            senderOrOutlet = "Toko Kalonta",
                            timeText = SimpleDateFormat("HH:mm", Locale("id", "ID")).format(Date()),
                            appName = sampleMerchant.displayName,
                            rawBody = "Rp 50.000 di Toko Kalonta."
                        )
                        SpeechEngine.enqueue(spoken, forcePlay = true, allowRepeat = false)
                    },
                    onPreviewTemplate = { previewText ->
                        SpeechEngine.enqueue(previewText, forcePlay = true, allowRepeat = false)
                    },
                    onTestVoiceGender = { gender ->
                        val sample = if (gender == VoiceGender.FEMALE) {
                            "Halo, ini suara Sari. Pembayaran GoPay masuk, lima puluh ribu rupiah."
                        } else {
                            "Halo, ini suara Budi. Pembayaran Grab masuk, lima puluh ribu rupiah."
                        }
                        SpeechEngine.enqueue(
                            text = sample,
                            forcePlay = true,
                            allowRepeat = false,
                            overrideVoiceGender = gender
                        )
                    },
                    onSimulatePayment = { simulateIncomingPayment() },
                    onReconnect = { forceReconnectAll() },
                    onUpdateSettings = { transform -> SettingsRepository.update(transform) },
                    onReplayRecord = { record ->
                        val currentSettings = SettingsRepository.settings.value
                        val timeText = SimpleDateFormat("HH:mm", Locale("id", "ID"))
                            .format(Date(record.timestampMs))
                        val spoken = SpeechTemplateFormatter.render(
                            template = currentSettings.speechTemplate,
                            merchantSpokenName = record.merchantName,
                            amount = record.amount,
                            senderOrOutlet = record.outlet,
                            timeText = timeText,
                            appName = record.merchantName,
                            rawBody = record.body
                        )
                        SpeechEngine.enqueue(spoken, forcePlay = true, allowRepeat = false)
                    },
                    onClearRecords = { TransactionRepository.clearAll() },
                    onClearLogs = { ServiceHealthMonitor.clearLogs() }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        installedRefreshTick++
        refreshPermissionsAndServices()
    }

    private fun refreshPermissionsAndServices() {
        val hasListener = ServiceUtils.isNotificationListenerEnabled(this)
        val hasPost = ServiceUtils.hasPostNotificationsPermission(this)
        val ignoringBattery = ServiceUtils.isIgnoringBatteryOptimizations(this)

        permissionState = PermissionChecklistState(
            hasNotificationListener = hasListener,
            hasPostNotifications = hasPost,
            isIgnoringBatteryOpt = ignoringBattery
        )

        if (hasListener) {
            try {
                SoundboxForegroundService.start(this)
            } catch (e: Exception) {
                ServiceHealthMonitor.log(LogLevel.WARN, TAG, "Gagal memulai ForegroundService: ${e.message}")
            }
            if (!ServiceHealthMonitor.state.value.isListenerConnected) {
                if (ServiceUtils.requestListenerRebind(this)) {
                    ServiceHealthMonitor.incrementRebindCount()
                }
            }
            WatchdogWorker.schedule(this)
        }
    }

    private fun forceReconnectAll() {
        SpeechEngine.shutdownTts()
        SpeechEngine.prewarm()
        if (ServiceUtils.isNotificationListenerEnabled(this)) {
            SoundboxForegroundService.start(this)
            if (ServiceUtils.requestListenerRebind(this)) {
                ServiceHealthMonitor.incrementRebindCount()
            }
            ServiceHealthMonitor.log(LogLevel.INFO, TAG, "Rekoneksi manual dijalankan.")
            Toast.makeText(this, "Rekoneksi layanan & TTS dijalankan", Toast.LENGTH_SHORT).show()
        } else {
            openNotificationListenerSettings()
        }
    }

    private fun simulateIncomingPayment() {
        val currentSettings = SettingsRepository.settings.value
        val candidates = MerchantRegistry.allMerchants(currentSettings.customMerchants)
            .filter { it.id in currentSettings.enabledMerchantIds }
            .ifEmpty { listOf(MerchantRegistry.builtInMerchants.first()) }
        val merchant = candidates.random()

        val sampleAmounts = listOf(15_000L, 25_000L, 38_000L, 50_000L, 125_000L)
        val amount = sampleAmounts.random()
        val formatted = IndonesianTerbilang.formatCurrency(amount)
        val title = "Pembayaran QRIS diterima"
        val body = "$formatted di Toko Kalonta, Kb. Jeruk."

        val parsed = UniversalNotificationParser.parse(
            merchant = merchant,
            title = title,
            text = body,
            bigText = body,
            strictKeywordFilter = currentSettings.strictKeywordFilter
        ) ?: return

        val now = System.currentTimeMillis()
        val key = "sim|${merchant.id}|$now"
        val shouldProcess = UniversalNotificationListener.deduplicationStore.shouldProcess(
            notificationKey = key,
            whenTime = now,
            notificationId = (now % Int.MAX_VALUE).toInt(),
            amount = parsed.amount,
            nowMs = now
        )
        if (shouldProcess) {
            UniversalNotificationListener.handleIncomingPayment(
                parsed = parsed,
                timestampMs = now,
                notificationKey = key,
                forcePlay = true
            )
        }
    }

    private fun openNotificationListenerSettings() {
        try {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        } catch (_: Exception) {
            openAppDetailsSettings()
        }
    }

    private fun requestPostNotifications() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            postNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    @SuppressLint("BatteryLife")
    private fun requestIgnoreBatteryOptimization() {
        try {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(intent)
        } catch (_: Exception) {
            try {
                startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            } catch (_: Exception) {
                openAppDetailsSettings()
            }
        }
    }

    private fun openMiuiAutostartSettings() {
        val miuiIntents = listOf(
            Intent().setComponent(
                ComponentName(
                    "com.miui.securitycenter",
                    "com.miui.permcenter.autostart.AutoStartManagementActivity"
                )
            ),
            Intent().setComponent(
                ComponentName(
                    "com.miui.securitycenter",
                    "com.miui.powercenter.PowerSettings"
                )
            )
        )
        for (intent in miuiIntents) {
            try {
                startActivity(intent)
                return
            } catch (_: Exception) {
            }
        }
        openAppDetailsSettings()
    }

    private fun openAppDetailsSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
        }
        startActivity(intent)
    }

    companion object {
        private const val TAG = "MainActivity"
    }
}
