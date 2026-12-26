package com.garnew.app.data.ai

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.garnew.app.domain.model.LocalAiConfig
import com.garnew.app.domain.model.LocalModelPreset
import com.llamatik.library.platform.GenStream
import com.llamatik.library.platform.LlamaBridge
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Curated, live-verified 100% open-weights GGUF catalog hosted directly on HuggingFace.
 * Users can download any preset with 1 tap OR import any custom `.gguf` via Android SAF (BYOM).
 */
object LocalModelCatalog {
    val PRESETS: List<LocalModelPreset> = listOf(
        LocalModelPreset(
            id = "qwen3_4b_q4km",
            displayName = "Qwen3 4B (Q4_K_M)",
            fileName = "Qwen3-4B-Q4_K_M.gguf",
            downloadUrl = "https://huggingface.co/Qwen/Qwen3-4B-GGUF/resolve/main/Qwen3-4B-Q4_K_M.gguf",
            approxSizeGb = 2.50,
            recommendedRamGb = 8,
            tierTag = "FLAGSHIP",
            isRecommended = true
        ),
        LocalModelPreset(
            id = "bielik_4_5b_v3_q4km",
            displayName = "Bielik 4.5B v3 (Q4_K_M)",
            fileName = "Bielik-4.5B-v3.0-Instruct-Q4_K_M.gguf",
            downloadUrl = "https://huggingface.co/second-state/Bielik-4.5B-v3.0-Instruct-GGUF/resolve/main/Bielik-4.5B-v3.0-Instruct-Q4_K_M.gguf",
            approxSizeGb = 2.88,
            recommendedRamGb = 8,
            tierTag = "POLISH",
            isRecommended = false
        ),
        LocalModelPreset(
            id = "qwen3_8b_q4km",
            displayName = "Qwen3 8B (Q4_K_M)",
            fileName = "Qwen3-8B-Q4_K_M.gguf",
            downloadUrl = "https://huggingface.co/Qwen/Qwen3-8B-GGUF/resolve/main/Qwen3-8B-Q4_K_M.gguf",
            approxSizeGb = 5.03,
            recommendedRamGb = 12,
            tierTag = "ULTRA",
            isRecommended = false
        ),
        LocalModelPreset(
            id = "qwen3_1_7b_q4km",
            displayName = "Qwen3 1.7B (Q4_K_M)",
            fileName = "Qwen3-1.7B-Q4_K_M.gguf",
            downloadUrl = "https://huggingface.co/unsloth/Qwen3-1.7B-GGUF/resolve/main/Qwen3-1.7B-Q4_K_M.gguf",
            approxSizeGb = 1.11,
            recommendedRamGb = 6,
            tierTag = "LIGHT",
            isRecommended = false
        )
    )
}

data class InstalledLocalModel(
    val fileName: String,
    val displayName: String,
    val absolutePath: String,
    val sizeBytes: Long,
    val presetId: String? = null
) {
    val sizeMb: Int get() = (sizeBytes / (1024L * 1024L)).toInt()
}

data class ModelDownloadState(
    val isDownloading: Boolean = false,
    val activePresetId: String? = null,
    val activeFileName: String? = null,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val errorMessage: String? = null
) {
    val progressFraction: Float
        get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

/**
 * Manages 100% local on-device GGUF models in app-private storage (`filesDir/ai_models/`)
 * and executes streaming inference via `llama.cpp` (`com.llamatik:library-android`).
 *
 * ZERO cloud API calls. Network is ONLY used when the user explicitly clicks Download on a GGUF preset.
 */
@Singleton
class LocalLlmManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val modelsDir: File
        get() = File(context.filesDir, "ai_models").apply { if (!exists()) mkdirs() }

    private val downloadClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private val bridgeMutex = Mutex()
    @Volatile
    private var loadedModelPath: String? = null
    @Volatile
    private var activeDownloadCall: Call? = null
    @Volatile
    private var activeDownloadJob: Job? = null

    private val _installedModels = MutableStateFlow<List<InstalledLocalModel>>(emptyList())
    val installedModels: StateFlow<List<InstalledLocalModel>> = _installedModels.asStateFlow()

    private val _downloadState = MutableStateFlow(ModelDownloadState())
    val downloadState: StateFlow<ModelDownloadState> = _downloadState.asStateFlow()

    private val _loadedPathFlow = MutableStateFlow<String?>(null)
    val loadedPathFlow: StateFlow<String?> = _loadedPathFlow.asStateFlow()

    init {
        refreshInstalledModels()
    }

    fun refreshInstalledModels(): List<InstalledLocalModel> {
        val dir = modelsDir
        val files = dir.listFiles { f -> f.isFile && f.name.endsWith(".gguf", ignoreCase = true) && !f.name.endsWith(".part") }
            ?.sortedByDescending { it.lastModified() }
            .orEmpty()
        val list = files.map { file ->
            val preset = LocalModelCatalog.PRESETS.firstOrNull { it.fileName.equals(file.name, ignoreCase = true) }
            InstalledLocalModel(
                fileName = file.name,
                displayName = preset?.displayName ?: file.name.removeSuffix(".gguf"),
                absolutePath = file.absolutePath,
                sizeBytes = file.length(),
                presetId = preset?.id
            )
        }
        _installedModels.value = list
        return list
    }

    fun isValidGgufHeader(file: File): Boolean {
        if (!file.exists() || file.length() < 16L) return false
        return runCatching {
            FileInputStream(file).use { fis ->
                val magic = ByteArray(4)
                val read = fis.read(magic)
                read == 4 &&
                    magic[0] == 0x47.toByte() && // 'G'
                    magic[1] == 0x47.toByte() && // 'G'
                    magic[2] == 0x55.toByte() && // 'U'
                    magic[3] == 0x46.toByte()    // 'F'
            }
        }.getOrDefault(false)
    }

    suspend fun downloadPreset(preset: LocalModelPreset): Result<InstalledLocalModel> = withContext(Dispatchers.IO) {
        if (_downloadState.value.isDownloading) {
            return@withContext Result.failure(IllegalStateException("Download already in progress"))
        }
        val targetFile = File(modelsDir, preset.fileName)
        val partFile = File(modelsDir, "${preset.fileName}.part")
        activeDownloadJob = currentCoroutineContext()[Job]

        val estimatedTotalBytes = (preset.approxSizeGb * 1024.0 * 1024.0 * 1024.0).toLong()
        _downloadState.value = ModelDownloadState(
            isDownloading = true,
            activePresetId = preset.id,
            activeFileName = preset.fileName,
            downloadedBytes = 0L,
            totalBytes = estimatedTotalBytes
        )

        try {
            val request = Request.Builder()
                .url(preset.downloadUrl)
                .header("User-Agent", "Garnew-Android-LocalAI/1.5")
                .build()
            val call = downloadClient.newCall(request)
            activeDownloadCall = call

            call.execute().use { response ->
                if (!response.isSuccessful) {
                    error("HTTP ${response.code} downloading ${preset.displayName}")
                }
                val body = response.body ?: error("Empty response body")
                val contentLength = body.contentLength().takeIf { it > 0L }
                    ?: estimatedTotalBytes

                var downloaded = 0L
                var lastEmitMs = 0L
                val buffer = ByteArray(64 * 1024)

                body.byteStream().use { input ->
                    FileOutputStream(partFile).use { output ->
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val n = input.read(buffer)
                            if (n == -1) break
                            output.write(buffer, 0, n)
                            downloaded += n
                            val now = System.currentTimeMillis()
                            if (now - lastEmitMs >= 200L) {
                                lastEmitMs = now
                                _downloadState.value = _downloadState.value.copy(
                                    downloadedBytes = downloaded,
                                    totalBytes = contentLength
                                )
                            }
                        }
                        output.flush()
                    }
                }
            }

            if (!isValidGgufHeader(partFile)) {
                partFile.delete()
                error("Downloaded file is not a valid GGUF model (invalid magic header).")
            }

            if (targetFile.exists()) targetFile.delete()
            if (!partFile.renameTo(targetFile)) {
                partFile.copyTo(targetFile, overwrite = true)
                partFile.delete()
            }

            _downloadState.value = ModelDownloadState()
            val installed = refreshInstalledModels().firstOrNull { it.fileName == preset.fileName }
                ?: InstalledLocalModel(
                    fileName = targetFile.name,
                    displayName = preset.displayName,
                    absolutePath = targetFile.absolutePath,
                    sizeBytes = targetFile.length(),
                    presetId = preset.id
                )
            Result.success(installed)
        } catch (ce: CancellationException) {
            partFile.delete()
            _downloadState.value = ModelDownloadState()
            Result.failure(ce)
        } catch (t: Throwable) {
            partFile.delete()
            _downloadState.value = ModelDownloadState(errorMessage = t.message ?: "Download failed")
            Result.failure(t)
        } finally {
            activeDownloadCall = null
            activeDownloadJob = null
        }
    }

    fun cancelDownload() {
        runCatching { activeDownloadCall?.cancel() }
        runCatching { activeDownloadJob?.cancel() }
        _downloadState.value = ModelDownloadState()
    }

    /**
     * BYOM (Bring Your Own Model): imports any `.gguf` file selected via Android SAF
     * into private `filesDir/ai_models/`, verifying its GGUF header before accepting.
     */
    suspend fun importCustomGguf(uri: Uri): Result<InstalledLocalModel> = withContext(Dispatchers.IO) {
        runCatching {
            val rawName = resolveDisplayName(uri) ?: "custom_model_${System.currentTimeMillis()}.gguf"
            val sanitizedName = rawName.replace(Regex("[^A-Za-z0-9._-]"), "_")
                .let { if (it.endsWith(".gguf", ignoreCase = true)) it else "$it.gguf" }
            val partFile = File(modelsDir, "$sanitizedName.part")
            val targetFile = File(modelsDir, sanitizedName)

            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(partFile).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val n = input.read(buffer)
                        if (n == -1) break
                        output.write(buffer, 0, n)
                    }
                    output.flush()
                }
            } ?: error("Cannot open selected GGUF file.")

            if (!isValidGgufHeader(partFile)) {
                partFile.delete()
                error("Selected file does not have a valid GGUF header.")
            }

            if (targetFile.exists()) targetFile.delete()
            if (!partFile.renameTo(targetFile)) {
                partFile.copyTo(targetFile, overwrite = true)
                partFile.delete()
            }

            refreshInstalledModels().firstOrNull { it.fileName == sanitizedName }
                ?: InstalledLocalModel(
                    fileName = targetFile.name,
                    displayName = targetFile.name.removeSuffix(".gguf"),
                    absolutePath = targetFile.absolutePath,
                    sizeBytes = targetFile.length(),
                    presetId = null
                )
        }
    }

    suspend fun deleteModel(fileName: String): Boolean = withContext(Dispatchers.IO) {
        val file = File(modelsDir, fileName)
        if (loadedModelPath == file.absolutePath) {
            unloadModel()
        }
        val deleted = if (file.exists()) file.delete() else false
        refreshInstalledModels()
        deleted
    }

    suspend fun unloadModel() {
        bridgeMutex.withLock {
            withContext(Dispatchers.IO) {
                runCatching { LlamaBridge.nativeCancelGenerate() }
                runCatching { LlamaBridge.shutdown() }
                loadedModelPath = null
                _loadedPathFlow.value = null
            }
        }
    }

    fun cancelGeneration() {
        runCatching { LlamaBridge.nativeCancelGenerate() }
    }

    /**
     * Streams tokens from the active on-device GGUF model via `llama.cpp`.
     * Automatically strips `<think>...</think>` blocks when [LocalAiConfig.enableThinkingMode] is false.
     */
    fun streamResponse(
        modelPath: String,
        systemPrompt: String,
        contextBlock: String,
        userPrompt: String,
        config: LocalAiConfig
    ): Flow<String> = callbackFlow {
        val safeConfig = config.clamped()
        val file = File(modelPath)
        if (!file.exists() || !isValidGgufHeader(file)) {
            close(IllegalStateException("GGUF model file missing or invalid: ${file.name}"))
            return@callbackFlow
        }

        bridgeMutex.withLock {
            if (loadedModelPath != modelPath) {
                if (loadedModelPath != null) {
                    runCatching { LlamaBridge.shutdown() }
                    loadedModelPath = null
                    _loadedPathFlow.value = null
                }
                val ok = runCatching { LlamaBridge.initGenerateModel(modelPath) }.getOrDefault(false)
                if (!ok) {
                    close(IllegalStateException("Failed to load GGUF model into llama.cpp (check available RAM)."))
                    return@callbackFlow
                }
                loadedModelPath = modelPath
                _loadedPathFlow.value = modelPath
            }

            runCatching {
                LlamaBridge.updateGenerateParams(
                    temperature = safeConfig.temperature,
                    maxTokens = safeConfig.maxTokens,
                    topP = 0.90f,
                    topK = 40,
                    repeatPenalty = 1.12f,
                    contextLength = safeConfig.contextLength,
                    numThreads = safeConfig.numThreads,
                    useMmap = true,
                    flashAttention = false,
                    batchSize = 256,
                    gpuLayers = 0
                )
            }

            val rawAccumulator = StringBuilder()
            val effectiveUserPrompt = if (!safeConfig.enableThinkingMode && file.name.contains("Qwen3", ignoreCase = true)) {
                "$userPrompt\n/no_think"
            } else {
                userPrompt
            }

            var lastEmitted = ""
            val callback = object : GenStream {
                override fun onDelta(text: String) {
                    rawAccumulator.append(text)
                    val cleaned = cleanModelOutput(rawAccumulator.toString(), keepThinking = safeConfig.enableThinkingMode)
                    if (cleaned != lastEmitted) {
                        lastEmitted = cleaned
                        trySend(cleaned)
                    }
                }

                override fun onComplete() {
                    val finalText = cleanModelOutput(rawAccumulator.toString(), keepThinking = safeConfig.enableThinkingMode).trim()
                    if (finalText != lastEmitted) {
                        trySend(finalText)
                    }
                    close()
                }

                override fun onError(message: String) {
                    close(IllegalStateException(message.ifBlank { "Local LLM generation error" }))
                }
            }

            runCatching {
                LlamaBridge.generateStreamWithContext(
                    systemPrompt = systemPrompt,
                    contextBlock = contextBlock,
                    userPrompt = effectiveUserPrompt,
                    callback = callback
                )
            }.onFailure { err ->
                close(err)
            }
        }

        awaitClose {
            runCatching { LlamaBridge.nativeCancelGenerate() }
        }
    }.flowOn(Dispatchers.IO)

    private fun resolveDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()
    }

    companion object {
        private val COMPLETE_THINK_REGEX = Regex("<think>[\\s\\S]*?</think>", RegexOption.IGNORE_CASE)

        /**
         * Strips Qwen3 `<think>...</think>` reasoning tags when Thinking Mode is disabled,
         * including an in-progress open `<think>` tag during live token streaming.
         */
        fun cleanModelOutput(raw: String, keepThinking: Boolean): String {
            if (keepThinking) return raw
            var out = COMPLETE_THINK_REGEX.replace(raw, "")
            val openIdx = out.indexOf("<think>", ignoreCase = true)
            if (openIdx >= 0) {
                out = out.substring(0, openIdx)
            }
            return out.trimStart()
        }
    }
}
