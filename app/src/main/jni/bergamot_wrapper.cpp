// SPDX-License-Identifier: GPL-3.0-only
// JNI wrapper for Bergamot translator (Mozilla's neural machine translation).
//
// This file is the glue between Kotlin (BergamotTranslator.kt) and the Bergamot C++
// library. It must be compiled with the Android NDK into libbergamot.so for the ABIs
// used by HeliBoard: armeabi-v7a, arm64-v8a, x86, x86_64.
//
// To build:
//   1. Obtain the Bergamot C++ source (https://github.com/bergamot-org/bergamot) and
//      place its headers/sources under jni/bergamot/ (or adjust LOCAL_C_INCLUDES below).
//   2. Run `ndk-build` from the app/ directory (or use the project's ndkBuild task).
//
// The resulting .so files must be copied to src/main/jniLibs/<abi>/libbergamot.so.

#include <jni.h>
#include <string>
#include <unordered_map>
#include <mutex>

// ---------------------------------------------------------------------------
// Bergamot C++ API integration point
// ---------------------------------------------------------------------------
// Replace the following stubs with real calls to the Bergamot library once its
// sources are available in this tree.
//
// Example (pseudo-code, API depends on the Bergamot version you build):
//
//   #include "bergamot/bergamot.h"
//   using bergamot::Translator;
//   static std::unordered_map<std::string, std::unique_ptr<Translator>> g_translators;
//

namespace {

struct BergamotSession {
    // TODO: replace with real Bergamot translator handle(s)
    void* handle = nullptr;
};

std::mutex g_mutex;
std::unordered_map<std::string, BergamotSession> g_sessions;

std::string sessionKey(const std::string& model, const std::string& vocab,
                       const std::string& lex) {
    return model + "|" + vocab + "|" + lex;
}

} // namespace

// ---------------------------------------------------------------------------
// JNI exports
// ---------------------------------------------------------------------------

extern "C" JNIEXPORT jboolean JNICALL
Java_helium314_keyboard_latin_translate_BergamotTranslator_bergamotInit(
        JNIEnv* env, jobject /* thiz */,
        jstring modelPath, jstring vocabPath, jstring lexPath) {
    const char* model = env->GetStringUTFChars(modelPath, nullptr);
    const char* vocab = env->GetStringUTFChars(vocabPath, nullptr);
    const char* lex = env->GetStringUTFChars(lexPath, nullptr);

    std::lock_guard<std::mutex> lock(g_mutex);
    std::string key = sessionKey(model, vocab, lex);

    auto it = g_sessions.find(key);
    if (it != g_sessions.end()) {
        // Already loaded for this model set.
        env->ReleaseStringUTFChars(modelPath, model);
        env->ReleaseStringUTFChars(vocabPath, vocab);
        env->ReleaseStringUTFChars(lexPath, lex);
        return JNI_TRUE;
    }

    // TODO: real Bergamot initialization, e.g.:
    //   auto translator = std::make_unique<bergamot::Translator>(model, vocab, lex);
    //   if (!translator->isValid()) return JNI_FALSE;
    //   g_sessions[key] = BergamotSession{ translator.release() };
    BergamotSession session;
    session.handle = nullptr; // placeholder
    g_sessions[key] = session;

    env->ReleaseStringUTFChars(modelPath, model);
    env->ReleaseStringUTFChars(vocabPath, vocab);
    env->ReleaseStringUTFChars(lexPath, lex);
    return JNI_TRUE;
}

extern "C" JNIEXPORT jstring JNICALL
Java_helium314_keyboard_latin_translate_BergamotTranslator_bergamotTranslate(
        JNIEnv* env, jobject /* thiz */,
        jstring text, jstring sourceLang, jstring targetLang) {
    const char* srcText = env->GetStringUTFChars(text, nullptr);
    const char* src = env->GetStringUTFChars(sourceLang, nullptr);
    const char* tgt = env->GetStringUTFChars(targetLang, nullptr);

    // TODO: real translation call, e.g.:
    //   std::string result = translator->translate(srcText, src, tgt);
    // For now return a placeholder so the Kotlin side can detect "not implemented".
    std::string result; // empty => TranslationResult.NotAvailable

    env->ReleaseStringUTFChars(text, srcText);
    env->ReleaseStringUTFChars(sourceLang, src);
    env->ReleaseStringUTFChars(targetLang, tgt);

    if (result.empty()) {
        return nullptr;
    }
    return env->NewStringUTF(result.c_str());
}

extern "C" JNIEXPORT jboolean JNICALL
Java_helium314_keyboard_latin_translate_BergamotTranslator_bergamotIsLoaded(
        JNIEnv* env, jobject /* thiz */) {
    std::lock_guard<std::mutex> lock(g_mutex);
    return !g_sessions.empty() ? JNI_TRUE : JNI_FALSE;
}
