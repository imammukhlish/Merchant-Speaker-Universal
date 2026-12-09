package com.merchantspeaker.universal.data

import android.content.Context
import android.content.SharedPreferences
import com.merchantspeaker.universal.core.MerchantProfile
import com.merchantspeaker.universal.core.SpeechTemplateFormatter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

enum class ChimeMode(val label: String) {
    COIN_CHIME("Efek Koin Emas (Sparkle)"),
    BELL_SHORT("Nada Bell Ringkas"),
    NONE("Tanpa Nada (Langsung Ucapan)")
}

enum class VoiceGender(val label: String, val subtitle: String) {
    FEMALE("Bahasa Indonesia - Wanita (Sari)", "Suara jernih & ramah"),
    MALE("Bahasa Indonesia - Pria (Budi)", "Suara tegas & mantap")
}

data class SoundboxSettings(
    val isEnabled: Boolean = true,
    val enabledMerchantIds: Set<String> = setOf("gopay"),
    val customMerchants: List<MerchantProfile> = emptyList(),
    val speechTemplate: String = SpeechTemplateFormatter.DEFAULT_TEMPLATE,
    val strictKeywordFilter: Boolean = true,
    val voiceGender: VoiceGender = VoiceGender.FEMALE,
    val chimeMode: ChimeMode = ChimeMode.COIN_CHIME,
    val minVolumePercent: Int = 85,
    val speechRate: Float = 1.0f,
    val speechPitch: Float = 1.0f,
    val forceVolumeOnSilent: Boolean = true,
    val repeatTwice: Boolean = false
)

object SettingsRepository {
    private const val PREFS_NAME = "universal_soundbox_prefs"
    private const val KEY_ENABLED = "is_enabled"
    private const val KEY_ENABLED_MERCHANTS = "enabled_merchant_ids_json"
    private const val KEY_CUSTOM_MERCHANTS = "custom_merchants_json"
    private const val KEY_TEMPLATE = "speech_template"
    private const val KEY_STRICT_FILTER = "strict_keyword_filter"
    private const val KEY_VOICE_GENDER = "voice_gender"
    private const val KEY_CHIME_MODE = "chime_mode"
    private const val KEY_MIN_VOLUME = "min_volume_percent"
    private const val KEY_SPEECH_RATE = "speech_rate"
    private const val KEY_SPEECH_PITCH = "speech_pitch"
    private const val KEY_FORCE_SILENT = "force_volume_on_silent"
    private const val KEY_REPEAT_TWICE = "repeat_twice"
    private const val KEY_DEDUP_KEYS = "dedup_keys_json"
    private const val KEY_LAST_HEARTBEAT_MS = "last_heartbeat_ms"

    @Volatile
    private var prefs: SharedPreferences? = null

    private val _settings = MutableStateFlow(SoundboxSettings())
    val settings: StateFlow<SoundboxSettings> = _settings.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        synchronized(this) {
            if (prefs != null) return
            val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs = sp
            _settings.value = loadFromPrefs(sp)
        }
    }

    private fun loadFromPrefs(sp: SharedPreferences): SoundboxSettings {
        val voiceName = sp.getString(KEY_VOICE_GENDER, VoiceGender.FEMALE.name)
        val chimeName = sp.getString(KEY_CHIME_MODE, ChimeMode.COIN_CHIME.name)
        val enabledIds = parseStringSet(sp.getString(KEY_ENABLED_MERCHANTS, null)) ?: setOf("gopay")
        val customList = parseCustomMerchants(sp.getString(KEY_CUSTOM_MERCHANTS, null))

        return SoundboxSettings(
            isEnabled = sp.getBoolean(KEY_ENABLED, true),
            enabledMerchantIds = enabledIds,
            customMerchants = customList,
            speechTemplate = sp.getString(KEY_TEMPLATE, SpeechTemplateFormatter.DEFAULT_TEMPLATE)
                ?: SpeechTemplateFormatter.DEFAULT_TEMPLATE,
            strictKeywordFilter = sp.getBoolean(KEY_STRICT_FILTER, true),
            voiceGender = runCatching { VoiceGender.valueOf(voiceName ?: "") }
                .getOrDefault(VoiceGender.FEMALE),
            chimeMode = runCatching { ChimeMode.valueOf(chimeName ?: "") }
                .getOrDefault(ChimeMode.COIN_CHIME),
            minVolumePercent = sp.getInt(KEY_MIN_VOLUME, 85).coerceIn(30, 100),
            speechRate = sp.getFloat(KEY_SPEECH_RATE, 1.0f).coerceIn(0.75f, 1.50f),
            speechPitch = sp.getFloat(KEY_SPEECH_PITCH, 1.0f).coerceIn(0.75f, 1.35f),
            forceVolumeOnSilent = sp.getBoolean(KEY_FORCE_SILENT, true),
            repeatTwice = sp.getBoolean(KEY_REPEAT_TWICE, false)
        )
    }

    fun update(transform: (SoundboxSettings) -> SoundboxSettings) {
        val next = transform(_settings.value).let { s ->
            s.copy(
                minVolumePercent = s.minVolumePercent.coerceIn(30, 100),
                speechRate = s.speechRate.coerceIn(0.75f, 1.50f),
                speechPitch = s.speechPitch.coerceIn(0.75f, 1.35f)
            )
        }
        _settings.value = next
        prefs?.edit()?.apply {
            putBoolean(KEY_ENABLED, next.isEnabled)
            putString(KEY_ENABLED_MERCHANTS, serializeStringSet(next.enabledMerchantIds))
            putString(KEY_CUSTOM_MERCHANTS, serializeCustomMerchants(next.customMerchants))
            putString(KEY_TEMPLATE, next.speechTemplate)
            putBoolean(KEY_STRICT_FILTER, next.strictKeywordFilter)
            putString(KEY_VOICE_GENDER, next.voiceGender.name)
            putString(KEY_CHIME_MODE, next.chimeMode.name)
            putInt(KEY_MIN_VOLUME, next.minVolumePercent)
            putFloat(KEY_SPEECH_RATE, next.speechRate)
            putFloat(KEY_SPEECH_PITCH, next.speechPitch)
            putBoolean(KEY_FORCE_SILENT, next.forceVolumeOnSilent)
            putBoolean(KEY_REPEAT_TWICE, next.repeatTwice)
            apply()
        }
    }

    fun toggleMerchant(merchantId: String, enabled: Boolean) {
        update { current ->
            val nextSet = if (enabled) {
                current.enabledMerchantIds + merchantId
            } else {
                current.enabledMerchantIds - merchantId
            }
            current.copy(enabledMerchantIds = nextSet)
        }
    }

    fun enableMerchants(ids: Set<String>) {
        update { current ->
            current.copy(enabledMerchantIds = current.enabledMerchantIds + ids)
        }
    }

    fun addCustomMerchant(displayName: String, packageName: String) {
        val cleanName = displayName.trim()
        val cleanPkg = packageName.trim()
        if (cleanName.isEmpty() || cleanPkg.isEmpty()) return

        val id = "custom_${cleanPkg.lowercase().replace(Regex("[^a-z0-9_]"), "_")}"
        val profile = MerchantProfile(
            id = id,
            displayName = cleanName,
            spokenName = cleanName,
            packageNames = listOf(cleanPkg),
            brandColorHex = 0xFF6366F1,
            isCustom = true
        )
        update { current ->
            val filtered = current.customMerchants.filterNot { it.id == id }
            current.copy(
                customMerchants = filtered + profile,
                enabledMerchantIds = current.enabledMerchantIds + id
            )
        }
    }

    fun removeCustomMerchant(merchantId: String) {
        update { current ->
            current.copy(
                customMerchants = current.customMerchants.filterNot { it.id == merchantId },
                enabledMerchantIds = current.enabledMerchantIds - merchantId
            )
        }
    }

    fun getLastHeartbeatMs(): Long = prefs?.getLong(KEY_LAST_HEARTBEAT_MS, 0L) ?: 0L

    fun updateLastHeartbeatMs(timestampMs: Long) {
        prefs?.edit()?.putLong(KEY_LAST_HEARTBEAT_MS, timestampMs)?.apply()
    }

    fun loadDedupKeys(): List<String> {
        val raw = prefs?.getString(KEY_DEDUP_KEYS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) add(arr.getString(i))
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveDedupKeys(keys: List<String>) {
        val arr = JSONArray()
        keys.forEach { arr.put(it) }
        prefs?.edit()?.putString(KEY_DEDUP_KEYS, arr.toString())?.apply()
    }

    private fun parseStringSet(raw: String?): Set<String>? {
        if (raw == null) return null
        return try {
            val arr = JSONArray(raw)
            buildSet(arr.length()) {
                for (i in 0 until arr.length()) add(arr.getString(i))
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun serializeStringSet(values: Set<String>): String {
        val arr = JSONArray()
        values.forEach { arr.put(it) }
        return arr.toString()
    }

    private fun parseCustomMerchants(raw: String?): List<MerchantProfile> {
        if (raw == null) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val pkgArr = obj.getJSONArray("packages")
                    val pkgs = buildList(pkgArr.length()) {
                        for (j in 0 until pkgArr.length()) add(pkgArr.getString(j))
                    }
                    add(
                        MerchantProfile(
                            id = obj.getString("id"),
                            displayName = obj.getString("displayName"),
                            spokenName = obj.getString("spokenName"),
                            packageNames = pkgs,
                            brandColorHex = obj.optLong("color", 0xFF6366F1),
                            isCustom = true
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun serializeCustomMerchants(list: List<MerchantProfile>): String {
        val arr = JSONArray()
        list.forEach { m ->
            val pkgs = JSONArray().apply { m.packageNames.forEach { put(it) } }
            val obj = JSONObject().apply {
                put("id", m.id)
                put("displayName", m.displayName)
                put("spokenName", m.spokenName)
                put("packages", pkgs)
                put("color", m.brandColorHex)
            }
            arr.put(obj)
        }
        return arr.toString()
    }
}
