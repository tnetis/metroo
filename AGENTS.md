# AGENTS.md — Metroo (fork de Metro)

Guía operativa para seguir desarrollando este repo sin redescubrir lo ya aprendido.
Fichero hermano de la explicación al usuario: aquí va solo lo necesario para trabajar bien.

## 1. Identidad del proyecto

- Reproductor de música Android (Kotlin/Java), fork limpio de `MuntashirAkon/Metro`.
- Upstream base: v6.1.0, commit `32e0a2435` (rama `dev` upstream).
- Este repo: `tnetis/metroo`, rama por defecto `main`.
  - `origin` → `https://github.com/tnetis/metroo.git`
  - `upstream` → `https://github.com/MuntashirAkon/Metro.git` (solo consulta; no pushear ahí)
- `applicationId`: `io.github.muntashirakon.Music` · `namespace`: `code.name.monkey.retromusic`
- `versionCode 10603`, `versionName 6.1.0` (en `app/build.gradle`; los changelogs fastlane van por versionCode: `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt`).
- Módulos: `:app` y `:appthemehelper` (librería de temas ATE, sigue enlazada — ver §6).

## 2. Toolchain (no tocar sin actualizar todo el conjunto)

| Pieza | Versión fijada |
|---|---|
| Gradle | 7.6 (`gradle/wrapper`) |
| Android Gradle Plugin | 7.4.0 |
| Kotlin | 1.8.10 (+ KSP `1.8.10-1.0.9`) |
| JDK en CI | 17 (zulu) |
| compileSdk / targetSdk | 33 |
| minSdk | 21 (nightly: 26 vía manifiesto, ver §4) |

- `org.gradle.unsafe.configuration-cache=false` **a propósito**: los plugins de esta era (safeargs 2.5.3, gradle-versions 0.46.0, gradle-enterprise 3.10.3) no son compatibles y rompen el build. No reactivar sin probar en CI.
- La verificación real es **Actions** (aquí no hay SDK de Android instalado; no instalarlo sin permiso explícito). Comandos CI:
  - `app:assembleDebug`, `app:assembleRelease`, `app:assembleNightly`, `lint`

## 3. Variantes de build

| Variante | applicationId | Notas |
|---|---|---|
| `debug` | `…Music.debug` | Base para `nightly`. Incluye `src/debug/res` (fuentes `sans`, estilos debug). |
| `release` | `…Music` | `minifyEnabled` + `shrinkResources`, **firmado con clave debug solo para testing interno en CI**. Para tiendas hace falta keystore de subida propio + AAB; nunca publicar el artefacto actual tal cual. |
| `nightly` | `…Music.nightly` | Experimental: ver §4. `initWith debug` (sin minificar → rinde peor; candidato conocido a pasar a `initWith release`). |

- `matchingFallbacks = ['debug']` en `nightly` es **obligatorio**: sin él, `:app` no resuelve la variante de `:appthemehelper` (`BuildTypeAttr 'nightly'` no existe en la librería).
- `BuildConfig.NIGHTLY_MOTION`: `false` por defecto, `true` solo en nightly. Es la puerta para todo comportamiento exclusivo nightly en código compartido.

## 4. Cambios exclusivos de nightly (no romper al tocar `main`)

1. **Motion iOS-inspired** (`util/AppMotion.kt`, solo si `NIGHTLY_MOTION` y toggle desactivado):
   curvas `PathInterpolator` (0.4,0,0.2,1) y (0.2,0,0,1), duraciones ×1.17, color 1000→450 ms, micro-spring en play/shuffle/repeat.
   `res/anim/motion_fade_in/out.xml` viven en `main/res` (si vivieran solo en nightly, `R.anim` no compilaría en debug/release), pero **solo se usan** en la rama nightly de `fadeNavOptions`.
   `SmoothCoverPagerTransformer` solo se aplica en nightly a temas Full/Classic/Fit/Gradient.
2. **Toggle global "Disable animations"** (Ajustes → Look and feel, clave `disable_animations`):
   funciona en todas las variantes vía `AppMotion` (duraciones a 0, navegación sin animación, transformer de portada retirado). Cobertura parcial conocida: ver §8.
3. **Iconos** (`src/nightly/res/drawable/`): `ic_play_arrow` con desplazamiento óptico +1, `ic_person_flat` simplificado (sin ojos/boca), `ic_skip_next/previous/share` con `autoMirrored`. Son overrides de recurso: editar el original en `main` **no** cambia nightly y viceversa.
4. **Tema Material 3**: en nightly, `DynamicColors` en `App.onCreate`, temas `Theme.RetroMusic.MD3` forzados en `AbsThemeActivity.updateTheme()`, sin acento ATE por wallpaper ni fuente custom. Ojo a la deuda de §8 (acento heredado en `accentColor()` y estilo MD3_Black).
5. **Sin `layout-land`**: las 20 variantes están duplicadas en `src/debug/res/layout-land` y `src/release/res/layout-land`; **nightly no las incluye** (cae a portrait en horizontal). Si editas un layout land, edita **ambas** copias o se desincronizan.
6. **`minSdkVersion 26`** vía `src/nightly/AndroidManifest.xml` (un `buildType` no admite `minSdk`; no convertir a flavor sin actualizar workflows y CI).
7. **Panel multimedia del sistema**: los CustomAction de la MediaSession van en orden [shuffle, close] (el sistema pinta el primero a la izquierda y el último a la derecha). Repetir ya no se expone ahí (sigue en la app); cerrar = `MusicService.quit()` vía `CLOSE_PLAYER` en `MediaSessionCallback`.

## 5. Decisiones ya tomadas en este fork (no reabrir sin motivo)

- **Solo inglés:** `resourceConfigurations += ['en']`, `locales_config.xml` = solo `en`, selector de idioma recortado a Sistema/English. Las carpetas `values-*` siguen en el repo pero no entran al APK.
- **Dependencias podadas** (con su lección — ver §9): fuera `gridlayout` AndroidX, `mediarouter`, `material-cab`, Retrofit/OkHttp. Gson queda directo (`gson:2.10.1`, lo usa `PreferenceUtil`). `androidx.media:media:1.6.0` es **directa** (antes llegaba vía mediarouter y la rompe todo el servicio). `slidableactivity` y safeargs **siguen** (LockScreen y clases `*Args`).
- **`loading.xml`**: se eliminó `app:layout_gravity` inválido del raíz (quedaba enmascarado por gridlayout).
- **Multidex legacy fuera** (`minSdk 21` ya es nativo).
- **Capturas en WebP** (q85, −82 %): `screenshots/` y `fastlane/.../phoneScreenshots/` son `.webp`, README actualizado. Play Store vía fastlane supply exige JPEG/PNG: si se publica ahí, reconvertir esa carpeta.
- **Accesibilidad**: `contentDescription` en 118 botones solo-icono (31 layouts) reutilizando strings existentes. Al añadir botones nuevos, incluir siempre `android:contentDescription="@string/…"`.
- **CI modernizada**: actions v4 (`checkout`, `setup-java`, `gradle/actions/setup-gradle`, `upload-artifact`), dispara en `main/master/dev` + PR + dispatch. SDK 33 instalado explícitamente en el runner.

## 6. Arquitectura (mapa rápido)

- `App.kt`: Koin (`MainModule.kt`), `ThemeStore` por defecto, `WallpaperAccentManager`, shortcuts dinámicos, crash screen.
- Actividades: `AbsThemeActivity` (tema MD3/ATE + locale) → `AbsMusicServiceActivity` (servicio) → `AbsSlidingMusicPanelActivity` (panel/bottom-sheet) → `MainActivity`.
- `MusicService`: cola, `PlaybackManager` → `MultiPlayer` / `CrossFadePlayer` (crossfade de audio con `AudioFader`, respeta la escala de animación del sistema), `MediaSessionCompat` + `MediaSessionCallback`.
- Notificación: `PlayingNotificationImpl24` (MediaStyle, **default**) vs `PlayingNotificationClassic` (RemoteViews, preferencia `classicNotification=false`). Índices de acciones en Impl24: 0=favorito, 2=play/pause — no reordenar sin tocar `mActions`.
- Datos: Room `playlist.db` v24 (`RetroDatabase`, migración 23→24 en `RoomMigrations.kt`), DAOs Room con `@Upsert` (requiere Room ≥2.5), repos en capas `Repository → RoomRepository/SongRepository/…`.
- Portadas: `glide/RetroGlideExtension` — canciones con `DiskCacheStrategy.NONE`, `getSongModel()` = Uri de MediaStore o `AudioFileCover` si `isIgnoreMediaStoreArtwork`. Paleta vía `RetroMusicColoredTarget` (async) — en listas se paga por bind (deuda §8).
- Temas de reproducción: 16 pantallas en `fragments/player/*` sobre `AbsPlayerControlsFragment`; la portada común vive en `PlayerAlbumCoverFragment` (+ `AlbumCoverPagerAdapter`).
- Sin tests en el repo (ni `test` ni `androidTest`): la red de seguridad es compilar en Actions por capas (resources → Kotlin → lint → R8).

## 7. CI y publicación a GitHub

- Workflows: `.github/workflows/android.yml` (jobs `build` debug, `check` lint, `release`) y `.github/workflows/nightly.yml` (`schedule` diario 02:00 UTC + dispatch; artefacto `metro-nightly-<yyyymmdd>.zip`).
- Artefactos: `metro-debug-apk`, `metro-release-apk`, `metro-nightly-*` (caducan a 90 días). Descarga desde la página del run → *Artifacts* (repo privado: requiere sesión).
- **Los pushes con PAT fino no siempre disparan workflows**: tras pushear, si no aparece run, lanzar `workflow_dispatch` vía API para ambos workflows.
- Concurrencia por workflow+ref con `cancel-in-progress`: un dispatch nuevo cancela el run anterior de la misma rama — no lanzar dos veces "por si acaso".
- El repo se creó **privado**; hacerlo público requiere hacerlo a mano en Settings → Danger Zone (el PAT da 403 en `PATCH visibility`). Comprobar visibilidad antes de asumirla.
- **Token en el chat** (el PAT usado para crear el repo/pushear quedó en el historial): rotarlo tras acabar; nunca commitearlo ni pegarlo en ficheros del repo. Para pushear va en la URL `https://tnetis:<TOKEN>@github.com/tnetis/metroo.git` solo en el comando (no persistir en `.git/config`); el formato `x-access-token:` falló una vez, `tnetis:` funcionó.

## 8. Deuda conocida (problemas reales ya diagnosticados)

1. **Crash potencial MD3_Black en API 26–30 / día:** `Theme.RetroMusic.MD3.Black` solo existe en `values-v31`/`values-night-v31`; nightly lo aplica con modo `BLACK`. Fix: definirlo en `values/` + variante en `values-night/`.
2. **Acento ATE residual en nightly:** `Context.accentColor()` y ~15 llamantes directos siguen en `ThemeStore.accentColor()` (morado heredado) contra el fondo dinámico M3. Fix: rama nightly en `accentColor()` → `?attr/colorPrimary`, y migrar llamantes directos.
3. **Toggle de animaciones incompleto:** `itemAnimator` (Default/Draggable) en listas sigue animando; animadores sin pasar por `AppMotion`: reveal circular (300 ms), progreso TinyPlayer (1500 ms), offset de letras, splash AVD. Fix: `itemAnimator=null` si toggle activo + rutear esos sitios.
4. **Nightly en horizontal:** layouts portrait pueden recortar controles (player sin scroll). Fix: rescatar `layout-land` mínimo (player/lockscreen/drive) en `src/nightly/res` o scroll en portrait.
5. **Rendimiento nightly:** deriva de `debug` (sin minificar) y portadas sin caché de disco → tirones en scroll y al cambiar de canción (confirmado en dispositivo). Fix: `initWith release` y/o `DiskCacheStrategy.RESOURCE` para canciones.
6. **Motion inconsistente:** sitios no convertidos conservan duración original frente a los ×1,17 de nightly.
7. **`AppMotion` lee `Settings.Global` en cada llamada** (IPC repetido). Fix: cachear con `ContentObserver` o leer al crear la activity.
8. **Migración de idioma:** con `es` guardado de versiones previas, el selector queda en blanco (fallback a EN correcto). Fix: sanear `languageCode` no-autor/no-en → `auto` en `updateLocale()`.
9. **Iconos nightly parciales:** el desplazamiento óptico no está en `ic_play_arrow_white_*` (notificación) y `ic_person_flat` sin facciones se ve raro en grande.
10. **Lint:** base sana = 0 errores / ~525 warnings (`abortOnError` activo). `MissingTranslation`, `ImpliedQuantity`, `Instantiatable`, `MissingQuantity` están degradados a warning en `app/build.gradle` — no quitar esa línea sin revisar.

## 9. Flujo de trabajo en esta PC (.git no escribible aquí)

El FS Android montarado en `/root/projects/metroo` **no soporta escribir objetos git** (`git add` falla: `unable to write file .git/objects/…`; el clon directo también falló al renombrar packs). Flujo que funciona:

1. Editar en `/root/projects/metroo` (árbol canónico visible para el usuario).
2. Sincronizar a la copia de push en `/tmp/opencode/metroo-push`:
   `tar -cf - -C /root/projects/metroo --exclude=.git . | tar -xf - -C /tmp/opencode/metroo-push`
   (tras sincronizar, borrar en la copia cualquier fichero que se haya **eliminado** en origen: tar no borra).
3. En `/tmp/opencode/metroo-push`: `git add -A` → revisar que el diff sea solo lo buscado (cuidado con falsos positivos CRLF) → commit → push con token en la URL.
4. **No borrar** los ficheros `.l2s.tmp_*` de `/tmp/.../.git/objects/pack/`: son los datos reales enlazados como symlinks en este entorno; borrarlos corrompe el pack (ya pasó una vez).
5. Herramientas ligeras instaladas vía `apk` (autorizadas): `libwebp-tools` (`cwebp`/`dwebp` 1.5.0) y `libjpeg-turbo-utils`. Nada de SDK/Gradle local: cualquier duda de compilación se resuelve en Actions.
6. Validación local barata antes de pushear: XML bien formado con `python3 -c "import xml.etree.ElementTree as ET; ET.parse(f)"` en los res tocados, y `grep` de referencias al renombrar/borrar símbolos.

## 10. Reglas al tocar dependencias/recursos (lecciones pagadas)

- Antes de podar una dependencia, buscar **todos** sus puntos de uso: imports, tags en layouts, atributos `app:` en XML (pueden enmascarar atributos inválidos, caso `loading.xml`), clases transitivas que el código usa sin importar la dependencia directa (`androidx.media` vía mediarouter), paquetes con nombre distinto al artefacto (`slidr` ≠ `slidableactivity`) y código generado (`*Args` de safeargs vía `navArgs<T>()`).
- Si un recurso `R.*` se referencia desde código compartido, debe existir en **todas** las variantes (o compilará solo nightly y romperá debug/release): lo específico de variante puede vivir en `src/<variante>/res`, lo referenciado desde `main/java` debe estar en `main/res`.
- Cambios solo-nightly: puerta `BuildConfig.NIGHTLY_MOTION` para código, overrides en `src/nightly/res` para recursos/drawables, y nunca cambiar el comportamiento de debug/release por accidente.
- Al añadir strings: solo en `values/strings.xml` (inglés; el resto de locales están excluidos del APK, no hace falta tocar Crowdin).
- Commits pequeños y con el porqué en el cuerpo (ver historial: cada fix de CI documenta su causa). No commitear artefactos, `local.properties`, keystores ni tokens.
