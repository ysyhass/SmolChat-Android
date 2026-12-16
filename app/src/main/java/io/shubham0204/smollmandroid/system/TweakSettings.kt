package io.shubham0204.smollmandroid.system

import android.content.Context
import android.content.SharedPreferences
import io.shubham0204.smollm.SmolLM

/** Persisted switches for root and performance tweaks. Every value has a safe default. */
object TweakSettings {
    private const val PREFS = "root_tweaks"
    private const val K_PROTECT = "protect_self"
    private const val K_KEEP = "keep_alive"
    private const val K_MMAP = "use_mmap"
    private const val K_MLOCK = "use_mlock"
    private const val K_CPU = "cpu_only"
    private const val K_THREADS = "threads"
    private const val K_GPU = "use_gpu"
    private const val K_GPU_LAYERS = "gpu_layers"
    private const val K_OVERRIDE = "override_chats"
    private const val K_ORIG_OOM = "orig_oom_adj"
    private const val NO_VALUE = Int.MIN_VALUE

    private lateinit var prefs: SharedPreferences

    /** Call once from SmolChatApplication.onCreate(). */
    fun init(context: Context) {
        if (!::prefs.isInitialized) {
            prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        }
    }

    var protectSelf: Boolean
        get() = prefs.getBoolean(K_PROTECT, false)
        set(v) = prefs.edit().putBoolean(K_PROTECT, v).apply()

    var keepAlive: Boolean
        get() = prefs.getBoolean(K_KEEP, false)
        set(v) = prefs.edit().putBoolean(K_KEEP, v).apply()

    /** When off, the per-chat settings are used unchanged. When on, the values below apply everywhere. */
    var overrideChats: Boolean
        get() = prefs.getBoolean(K_OVERRIDE, false)
        set(v) = prefs.edit().putBoolean(K_OVERRIDE, v).apply()

    var useMmap: Boolean
        get() = prefs.getBoolean(K_MMAP, true)
        set(v) = prefs.edit().putBoolean(K_MMAP, v).apply()

    var useMlock: Boolean
        get() = prefs.getBoolean(K_MLOCK, false)
        set(v) = prefs.edit().putBoolean(K_MLOCK, v).apply()

    var cpuOnly: Boolean
        get() = prefs.getBoolean(K_CPU, true)
        set(v) = prefs.edit().putBoolean(K_CPU, v).apply()

    var threads: Int
        get() = prefs.getInt(K_THREADS, 4)
        set(v) = prefs.edit().putInt(K_THREADS, v).apply()

    /** GPU acceleration through the Vulkan backend. Needs a build made with VULKAN_SDK set. */
    var useGpu: Boolean
        get() = prefs.getBoolean(K_GPU, false)
        set(v) = prefs.edit().putBoolean(K_GPU, v).apply()

    /** Layers to offload to the GPU. -1 offloads all layers. */
    var gpuLayers: Int
        get() = prefs.getInt(K_GPU_LAYERS, -1)
        set(v) = prefs.edit().putInt(K_GPU_LAYERS, v).apply()

    /** The oom_score_adj value we replaced, so revert can restore it. Null when nothing was changed. */
    var originalOomAdj: Int?
        get() = prefs.getInt(K_ORIG_OOM, NO_VALUE).takeIf { it != NO_VALUE }
        set(v) = if (v == null) prefs.edit().remove(K_ORIG_OOM).apply()
                 else prefs.edit().putInt(K_ORIG_OOM, v).apply()

    /** Applies the switches on top of the parameters a chat or the server already uses. */
    fun toInferenceParams(base: SmolLM.InferenceParams): SmolLM.InferenceParams {
        if (!overrideChats) return base
        return base.copy(
            numThreads = threads,
            useMmap = useMmap,
            useMlock = useMlock,
            enableCpuInference = !useGpu && cpuOnly,
            nGpuLayers = if (useGpu) gpuLayers else 0,
        )
    }

    fun resetAll() {
        prefs.edit().clear().apply()
    }
}
