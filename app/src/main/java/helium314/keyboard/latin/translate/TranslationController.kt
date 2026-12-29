// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.translate

import android.content.Context
import android.util.Log
import android.widget.Toast
import helium314.keyboard.latin.R
import helium314.keyboard.latin.RichInputConnection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Bridges the HeliBoard input connection with the Bergamot translator.
 *
 * Reads the currently selected text, translates it, and commits the translation back
 * replacing the selection. Nothing about the keyboard's visual style is changed.
 */
class TranslationController(
    private val context: Context,
    private val connection: RichInputConnection,
    private val translator: Translator
) {
    private var sourceLang = "auto"
    private var targetLang = "en"

    fun setLanguages(source: String, target: String) {
        sourceLang = source
        targetLang = target
    }

    fun loadModelsAsync() {
        translator.loadModelsAsync()
    }

    /**
     * Translate the currently selected text (if any) and replace it with the translation.
     * Runs on the main thread. Shows a short toast with the outcome.
     */
    fun translateSelectedText() {
        if (!translator.isAvailable) {
            Toast.makeText(
                context,
                context.getString(R.string.bergamot_not_available),
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        if (!connection.hasSelection()) {
            Toast.makeText(
                context,
                context.getString(R.string.bergamot_select_text),
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val selectedText = connection.getSelectedText(0)?.toString()
        if (selectedText.isNullOrBlank()) return

        GlobalScope.launch {
            val result = translator.translate(selectedText, sourceLang, targetLang)
            withContext(Dispatchers.Main) {
                when (result) {
                    is TranslationResult.Success -> {
                        connection.commitText(result.translatedText, 1)
                        Toast.makeText(
                            context,
                            context.getString(R.string.bergamot_translated),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    is TranslationResult.Error -> {
                        Log.e("TranslationController", "Translation error", result.exception)
                        Toast.makeText(
                            context,
                            context.getString(R.string.bergamot_error),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    TranslationResult.NotAvailable -> {
                        Toast.makeText(
                            context,
                            context.getString(R.string.bergamot_not_available),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }
    }
}
