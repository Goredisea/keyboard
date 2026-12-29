# Integración de Bergamot Translator en HeliBoard

## ¿Qué se ha añadido?

Traducción offline (100 % local, sin permiso de internet) para español <-> inglés,
integrada como una tecla **Translate** en la barra de herramientas del teclado.

### Archivos nuevos

| Ruta | Contenido |
|------|-----------|
| `app/src/main/assets/bergamot/models/en-es/` | Modelo Bergamot inglés → español (`model.bin`, `vocab.spm`, `lex.bin`) |
| `app/src/main/assets/bergamot/models/es-en/` | Modelo Bergamot español → inglés (`model.bin`, `vocab.spm`, `lex.bin`) |
| `app/src/main/res/drawable/ic_translate.xml` | Icono vector de la tecla de traducción |
| `app/src/main/java/.../translate/Translator.kt` | Interfaz `Translator` + `TranslationResult` |
| `app/src/main/java/.../translate/BergamotTranslator.kt` | Implementación con bindings JNI a `libbergamot.so` |
| `app/src/main/java/.../translate/TranslationController.kt` | Lee texto seleccionado, traduce y lo reemplaza vía `commitText` |
| `app/src/main/jni/bergamot_wrapper.cpp` | Wrapper JNI (glue Kotlin ↔ C++) |
| `app/src/main/jni/Android.mk` | Script de compilación NDK |
| `app/src/main/jniLibs/<abi>/.gitkeep` | Carpetas para `libbergamot.so` (armeabi-v7a, arm64-v8a, x86, x86_64) |

### Archivos modificados

- `res/values/strings.xml` — strings `translate` y los toasts de Bergamot
- `ToolbarUtils.kt` — nueva entrada `TRANSLATE` en `ToolbarKey` + soporte de callback
- `KeyboardIconsSet.kt` — icono `ic_translate` en los 3 estilos (holo, material, rounded)
- `SuggestionStripView.kt` — nuevo método `onTranslateToolbarKey()` en el `Listener`
- `LatinIME.java` — instancia `TranslationController`, expone `getRichInputConnection()` e implementa `onTranslateToolbarKey()`

## ¿Cómo funciona?

1. El usuario añade la tecla **Translate** desde la personalización de la barra de herramientas (no está activada por defecto, así que no cambia el UX por defecto).
2. Selecciona texto en cualquier campo de edición y pulsa la tecla **Translate**.
3. El texto seleccionado se envía a Bergamot (es→en o en→es) y la traducción reemplaza la selección.
4. Se muestra un toast con el resultado.

## ¿Qué falta para que funcione al 100 %?

Las librerías nativas de Bergamot (`libbergamot.so`) **no están incluidas** porque requieren compilarse con el Android NDK y este entorno no tiene NDK. Para activar la traducción real:

1. **Obtener el código fuente de Bergamot** (C++):
   ```
   git clone https://github.com/bergamot-org/bergamot.git jni/bergamot
   ```
   (o colocar las fuentes bajo `jni/bergamot/` y ajustar `LOCAL_SRC_FILES` / `LOCAL_C_INCLUDES` en `jni/Android.mk`)

2. **Compilar con el NDK de Android**:
   ```bash
   cd app/src/main/jni
   $ANDROID_NDK/ndk-build
   ```

3. **Copiar los .so generados** a `app/src/main/jniLibs/<abi>/libbergamot.so` para cada ABI:
   - `armeabi-v7a`
   - `arm64-v8a`
   - `x86`
   - `x86_64`

4. **Volver a compilar el proyecto** con Gradle. Las llamadas JNI en `BergamotTranslator.kt` (`bergamotInit`, `bergamotTranslate`, `bergamotIsLoaded`) se enlazarán automáticamente con `libbergamot.so`.

Mientras las librerías nativas no estén presentes, la app compila y funciona normalmente, pero la tecla **Translate** muestra el toast *"Translator not available"*. Esto no afecta ningún otro comportamiento ni estilo del teclado.

## Modelos incluidos

Los modelos de Bergamot (formato original Firefox/Mozilla) para español ↔ inglés están ya embebidos en `src/main/assets/bergamot/models/`:
- `en-es/2.1`: inglés → español
- `es-en/2.0`: español → inglés

Cada pareja incluye `model.bin` (pesos intgemm), `vocab.spm` (SentencePiece) y `lex.bin` (lexicón).
