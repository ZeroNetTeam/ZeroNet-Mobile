package com.zeronet.mobile.data

import android.content.Context
import android.content.SharedPreferences
import com.zeronet.mobile.core.ZrayNative
import com.zeronet.mobile.model.ChainSelections
import com.zeronet.mobile.model.EngineCatalog
import com.zeronet.mobile.model.EngineFirewallConfig
import com.zeronet.mobile.model.EngineFirewallValidator
import com.zeronet.mobile.model.EngineSettings
import com.zeronet.mobile.model.EngineState
import com.zeronet.mobile.model.FirewallEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Bridge to the Rust `zero-engines` JNI functions on [ZrayNative].
 * Every call falls back gracefully when the native library is unavailable
 * (for example, inside Robolectric JVM unit tests).
 */
interface EngineNativeBridge {
    fun catalogJson(): String?
    fun validateEngine(settings: EngineSettings, engineId: String): List<String>
    fun statusJson(settings: EngineSettings): String?
    fun planAutoAttempts(settings: EngineSettings, networkKey: String): List<String>
    fun compileEngineConfig(settings: EngineSettings, engineId: String): String?
}

object ZrayEngineNativeBridge : EngineNativeBridge {
    private inline fun <T> callNative(fallback: () -> T, block: () -> T): T = try {
        block()
    } catch (_: UnsatisfiedLinkError) {
        fallback()
    } catch (_: LinkageError) {
        fallback()
    }

    override fun catalogJson(): String? = callNative({ null }) { ZrayNative.enginesCatalogJson() }

    override fun validateEngine(settings: EngineSettings, engineId: String): List<String> = callNative(
        fallback = { fallbackValidate(settings, engineId) },
        block = {
            val raw = ZrayNative.validateEngineConfig(settings.toEngineBundleJson().toString(), engineId)
            parseStringArray(raw)
        },
    )

    override fun statusJson(settings: EngineSettings): String? = callNative({ null }) {
        ZrayNative.engineStatusJson(settings.toEngineBundleJson().toString())
    }

    override fun planAutoAttempts(settings: EngineSettings, networkKey: String): List<String> = callNative(
        fallback = {
            settings.autoOrder.filter { it in settings.autoIncluded && it != EngineCatalog.AUTO_ID }
        },
        block = {
            val raw = ZrayNative.planAutoAttempts(settings.toEngineBundleJson().toString(), networkKey)
            parseStringArray(raw)
        },
    )

    override fun compileEngineConfig(settings: EngineSettings, engineId: String): String? = callNative({ null }) {
        ZrayNative.compileEngineConfig(settings.toEngineBundleJson().toString(), engineId)
    }

    private fun parseStringArray(raw: String): List<String> = runCatching {
        val arr = JSONArray(raw)
        List(arr.length()) { arr.optString(it) }.filter { it.isNotBlank() }
    }.getOrDefault(emptyList())

    private fun fallbackValidate(settings: EngineSettings, engineId: String): List<String> {
        val errors = mutableListOf<String>()
        val desc = EngineCatalog.find(engineId) ?: return listOf("Unknown engine id: $engineId")
        desc.firewallEngine?.let { fw ->
            val cfg = settings.manualFirewall.forEngine(fw)
            cfg.byCarrier.forEach { (carrier, ov) ->
                if (fw.sni && EngineFirewallValidator.sniError(ov.sni) != null) {
                    errors += "Invalid SNI for ${carrier.label}"
                }
                if (fw.endpoint) {
                    val isResolver = fw == FirewallEngine.DNSTT
                    val target = if (isResolver) ov.resolver else ov.host
                    val portStr = ov.port?.toString().orEmpty()
                    if (EngineFirewallValidator.endpointError(target, portStr, isResolver) != null) {
                        errors += "Invalid endpoint for ${carrier.label}"
                    }
                }
            }
        }
        return errors
    }
}

/**
 * SharedPreferences-backed engine configuration store with coalesced async persistence
 * and reactive [StateFlow] streams for both settings and runtime engine state.
 */
class EngineStore private constructor(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(load(prefs))
    val settings: StateFlow<EngineSettings> = _settings.asStateFlow()

    private val _runtime = MutableStateFlow(EngineState())
    val runtime: StateFlow<EngineState> = _runtime.asStateFlow()

    val current: EngineSettings get() = _settings.value

    @Synchronized
    fun update(transform: (EngineSettings) -> EngineSettings) {
        val next = transform(_settings.value).normalized()
        if (next == _settings.value) return
        _settings.value = next
        save(prefs, next)
    }

    /**
     * Selects [choiceId] (`auto` or any visible engine ID).
     * Returns false when [connected] is true so callers can display the switch-guard toast.
     */
    fun pickEngine(choiceId: String, connected: Boolean): Boolean {
        if (connected) return false
        update { s ->
            if (choiceId == EngineCatalog.AUTO_ID) {
                s.copy(selectedId = EngineCatalog.AUTO_ID, autoEnabled = true)
            } else {
                s.copy(selectedId = choiceId, autoEnabled = false)
            }
        }
        return true
    }

    fun reorderAuto(engineId: String, delta: Int) {
        update { s ->
            val list = s.autoOrder.toMutableList()
            val i = list.indexOf(engineId)
            if (i == -1) return@update s
            val j = (i + delta).coerceIn(0, list.lastIndex)
            if (i != j) {
                list.removeAt(i)
                list.add(j, engineId)
            }
            s.copy(autoOrder = list)
        }
    }

    fun toggleAutoInclude(engineId: String, included: Boolean) {
        update { s ->
            val next = if (included) s.autoIncluded + engineId else s.autoIncluded - engineId
            s.copy(autoIncluded = next)
        }
    }

    fun updateChains(transform: (ChainSelections) -> ChainSelections) {
        update { s -> s.copy(chainSelections = transform(s.chainSelections)) }
    }

    fun saveFirewall(engine: FirewallEngine, cfg: EngineFirewallConfig) {
        update { s -> s.copy(manualFirewall = s.manualFirewall.updateEngine(engine, cfg)) }
    }

    fun updateRuntime(transform: (EngineState) -> EngineState) {
        _runtime.value = transform(_runtime.value)
    }

    var nativeBridge: EngineNativeBridge = ZrayEngineNativeBridge

    fun validateEngine(engineId: String): List<String> =
        nativeBridge.validateEngine(_settings.value, engineId)

    fun planAutoAttempts(networkKey: String): List<String> =
        nativeBridge.planAutoAttempts(_settings.value, networkKey)

    fun statusSnapshotJson(): String? =
        nativeBridge.statusJson(_settings.value)

    fun compileEngineConfig(engineId: String): String? =
        nativeBridge.compileEngineConfig(_settings.value, engineId)

    companion object {
        const val PREFS_NAME = "zeronet_engines"
        private const val KEY_JSON = "engine_settings_v1"

        @Volatile private var instance: EngineStore? = null

        fun get(context: Context): EngineStore =
            instance ?: synchronized(this) {
                instance ?: EngineStore(context.applicationContext).also { instance = it }
            }

        internal fun load(prefs: SharedPreferences): EngineSettings = runCatching {
            val raw = prefs.getString(KEY_JSON, null)
            if (raw.isNullOrBlank()) EngineSettings() else EngineSettings.fromJson(JSONObject(raw))
        }.getOrDefault(EngineSettings())

        internal fun save(prefs: SharedPreferences, settings: EngineSettings) {
            prefs.edit().putString(KEY_JSON, settings.toJson().toString()).apply()
        }

        internal fun resetForTests() {
            instance = null
        }
    }
}
