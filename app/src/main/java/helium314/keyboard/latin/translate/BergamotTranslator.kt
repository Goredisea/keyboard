// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.translate

import android.content.Context
import android.content.res.AssetManager
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private const val TAG = "BergamotTranslator"

private const val NATIVE_LIB = "bergamot"

/**
 * Offline translator backed by Bergamot (Mozilla's neural machine translation).
 *
 * Bergamot runs entirely on-device, which matches HeliBoard's "no internet permission,
 * 100% offline" philosophy.
 *
 * Models for Spanish <-> English are bundled in [src/main/assets/bergamot/models/].
 * The native library (libbergamot.so) must be compiled with the Android NDK and placed
 * in src/main/jniLibs/<abi>/. See jni/Android.mk and jni/bergamot_wrapper.cpp.
 */
class BergamotTranslator private constructor(
    private val context: Context,
    private val modelsDir: File
) : Translator {

    private var nativeInitialized = false
    private var nativeLibLoaded = false

    constructor(context: Context) : this(
        context,
        File(context.cacheDir, "bergamot_models")
    )

    /**
     * Native bindings – implemented in jni/bergamot_wrapper.cpp and compiled to
     * libbergamot.so for armeabi-v7a, arm64-v8a, x86 and x86_64.
     */
    external fun bergamotInit(modelPath: String, vocabPath: String, lexPath: String): Boolean
    external fun bergamotTranslate(
        text: String,
        sourceLang: String,
        targetLang: String
    ): String?
    external fun bergamotIsLoaded(): Boolean

    companion object {
        init {
            try {
                System.loadLibrary(NATIVE_LIB)
            } catch (_: UnsatisfiedLinkError) {
                // Native library not bundled yet – translation will report NotAvailable.
                Log.w(TAG, "libbergamot.so not found. Bundle it in jniLibs/<abi> to enable translation.")
            }
        }
    }

    override val isAvailable: Boolean
        get() = nativeLibLoaded && nativeInitialized

    override val supportedLanguages: List<String>
        get() = if (isAvailable) listOf("en", "es") else emptyList()

    /**
     * Extract Bergamot models from assets into [modelsDir] and initialize the native library.
     * Call this once from [android.app.Application.onCreate] or [LatinIME.onCreate].
     */
    suspend fun loadModels(): Boolean = withContext(Dispatchers.Default) {
        if (!nativeLibLoaded) {
            Log.w(TAG, "Bergamot native library not loaded – translation unavailable.")
            false
        } else {
            try {
                extractModelsFromAssets()
                val modelPath = modelsDir.resolve("model.bin").absolutePath
                val vocabPath = modelsDir.resolve("vocab.spm").absolutePath
                val lexPath = modelsDir.resolve("lex.bin").absolutePath
                nativeInitialized = bergamotInit(modelPath, vocabPath, lexPath)
                Log.i(TAG, "Bergamot native initialized: $nativeInitialized")
                nativeInitialized
            } catch (e: Exception) {
                Log.w(TAG, "Failed to load Bergamot models", e)
                false
            }
        }
    }

    /** Fire-and-forget model loading for callers that cannot use suspend functions (e.g. Java). */
    fun loadModelsAsync() {
        GlobalScope.launch(Dispatchers.Default) {
            loadModels()
        }
    }

    private fun extractModelsFromAssets() {
        val assets: AssetManager = context.assets
        val dirs = listOf("en-es", "es-en")
        dirs.forEach { pair ->
            val pairDir = File(modelsDir, pair)
            pairDir.mkdirs()
            listOf("model.bin", "vocab.spm", "lex.bin").forEach { name ->
                val out = File(pairDir, name)
                if (out.exists()) return@forEach
                assets.open("bergamot/models/$pair/$name").use { input ->
                    input.copyTo(FileOutputStream(out))
                }
            }
        }
    }

    override suspend fun translate(
        text: String,
        sourceLang: String,
        targetLang: String
    ): TranslationResult {
        if (!isAvailable || text.isBlank()) {
            return TranslationResult.NotAvailable
        }
        return withContext(Dispatchers.Default) {
            try {
                val translated = bergamotTranslate(text, sourceLang, targetLang)
                if (translated == null || translated.isEmpty()) {
                    TranslationResult.NotAvailable
                } else {
                    TranslationResult.Success(translated)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Translation failed", e)
                TranslationResult.Error(e)
            }
        }
    }
}
