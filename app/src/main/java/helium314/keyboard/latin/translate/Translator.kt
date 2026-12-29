// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.translate

/**
 * Result of a translation request.
 */
sealed class TranslationResult {
    data class Success(val translatedText: String) : TranslationResult()
    data class Error(val exception: Throwable) : TranslationResult()
    object NotAvailable : TranslationResult()
}

/**
 * Abstract translator. Implementations may use any offline/online engine.
 * Bergamot Translator is the intended offline, privacy-friendly engine for HeliBoard.
 */
interface Translator {
    /** Whether the translator has models loaded and is ready to translate. */
    val isAvailable: Boolean

    /** Language codes supported by this translator (e.g. "en", "es", "fr"). */
    val supportedLanguages: List<String>

    /**
     * Translate [text] from [sourceLang] to [targetLang].
     * Returns [TranslationResult.Success] with the translated text on success.
     */
    suspend fun translate(text: String, sourceLang: String, targetLang: String): TranslationResult
}
