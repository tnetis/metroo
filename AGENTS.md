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
- Módulo único: `:app`. `appthemehelper` (ATE) fue eliminado; las utilidades de tema viven en `code.name.monkey.retromusic.theme` (ver §6).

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

- `BuildConfig.NIGHTLY_MOTION`: `false` por defecto, `true` solo en nightly. Es la puerta para todo comportamiento exclusivo nightly en código compartido.

## 4. Cambios exclusivos de nightly (no romper al tocar `main`)

1. **Motion iOS-inspired** (`util/AppMotion.kt`, solo si `NIGHTLY_MOTION` y toggle desactivado):
   curvas `PathInterpolator` (0.4,0,0.2,1) y (0.2,0,0,1), duraciones ×1.17, color 1000→450 ms, micro-spring en play/shuffle/repeat.
   `res/anim/motion_fade_in/out.xml` viven en `main/res` (si vivieran solo en nightly, `R.anim` no compilaría en debug/release), pero **solo se usan** en la rama nightly de `fadeNavOptions`.
   `SmoothCoverPagerTransformer` solo se aplica en nightly a temas Full/Classic/Gradient.
2. **Toggle global "Disable animations"** (Ajustes → Look and feel, clave `disable_animations`):
   funciona en todas las variantes vía `AppMotion` (duraciones a 0, navegación sin animación, transformer de portada retirado). Cobertura parcial conocida: ver §8.
3. **Iconos** (`src/nightly/res/drawable/`): `ic_play_arrow` con desplazamiento óptico +1, `ic_person_flat` simplificado (sin ojos/boca), `ic_skip_next/previous/share` con `autoMirrored`. Son overrides de recurso: editar el original en `main` **no** cambia nightly y viceversa.
4. **Tema Material 3**: en nightly, `DynamicColors` en `App.onCreate`, temas `Theme.RetroMusic.MD3` forzados en `AbsThemeActivity.updateTheme()`, sin acento ATE por wallpaper ni fuente custom. El acento heredado se resolvió en `Context.accentColor()` (en nightly lee `?attr/colorPrimary`) y `Theme.RetroMusic.MD3.Black` vive en `values/` + `values-night/`.
5. **Sin `layout-land` en nightly**: los layouts land actuales (14) viven en una única copia `app/src/land/res/layout-land`, añadida a los sourceSets `debug` y `release` por `res.srcDirs` en `app/build.gradle`; **nightly no las incluye** (cae a portrait en horizontal).
6. **`minSdkVersion 26`** vía `src/nightly/AndroidManifest.xml` (un `buildType` no admite `minSdk`; no convertir a flavor sin actualizar workflows y CI).
7. **Panel multimedia del sistema**: los CustomAction de la MediaSession van en orden [shuffle, close] (el sistema pinta el primero a la izquierda y el último a la derecha). Repetir ya no se expone ahí (sigue en la app); cerrar = `MusicService.quit()` vía `CLOSE_PLAYER` en `MediaSessionCallback`.
8. **Controles y layouts compartidos (fases 2–4)**: los 8 temas más `LockScreenControlsFragment` (9 fragmentos) extienden `fragments/base/StandardPlayerControlsFragment.kt`, que resuelve las vistas por IDs comunes (`progressSlider`/`seekBar`, `playPauseButton`, `shuffleButton`, `repeatButton`, `nextButton`, `previousButton`, `songCurrentProgress`, `songTotalTime`, `title`, `text`, `songInfo`, `volumeFragmentContainer`) y concentra `setUpTitleViews`, `setUpPlayPause`, `updatePlayPauseDrawableState`, `updateSong` y los callbacks de servicio. Cada tema solo aporta color, iconos, show/hide y extras (Full/Gradient: favorito/menú). `shuffleButton`/`repeatButton` son opcionales en `AbsPlayerControlsFragment` (Gradient los tiene en el bottom sheet). NO volver a meter ViewBinding en estos fragmentos.
   - `res/layout/view_player_progress.xml`: fila de progreso compartida (`songCurrentProgress`, `progressSlider`, `songTotalTime`) incluida en los 9 layouts de controles (adaptive, blur, card, classic, full, gradient_controls, lock_screen, md3, normal). Los layouts de player que necesitan constraints externas usan `android:id="@+id/progressContainer"`.
   - `res/layout/media_button.xml`: include de la fila de 5 botones usado por card.
   - `fragment_gradient_player.xml` monta `GradientPlaybackControlsFragment` en un `FragmentContainerView` (id `playbackControlsFragment`); `GradientPlayerFragment` conserva solo bottom sheet/cola/portada/labels. `fragment_classic_player.xml` hace lo propio con `ClassicPlaybackControlsFragment`.
   - `values/styles_player.xml` → `Widget.Retro.PlayerControlButton` (width/height wrap, background `?attr/roundSelector`, padding 16dp, scaleType fitCenter) aplicado a los botones repeat/prev/next/shuffle de los layouts de controles.

## 5. Decisiones ya tomadas en este fork (no reabrir sin motivo)

- **Orden por defecto canciones = fecha de modificación:** `PreferenceUtil.songSortOrder` usa `SongSortOrder.SONG_DATE_MODIFIED`; el menú de orden sigue permitiendo elegir otro (y se guarda por usuario).
- **Carga de librería perezosa y sin recargas innecesarias:** `LibraryViewModel` ya no carga todo en `init`; cada pestaña pide su sección con `load*IfNeeded()` (firma de preferencias + flag cargado) y la refresca al cambiar MediaStore (`AbsSlidingMusicPanelActivity` registra el VM como listener). `SongAdapter.swapDataSet` omite datasets iguales y usa `notifyItemChanged` si solo cambian campos.
- **Cambio de pista:** `MusicPlayerRemote` reutiliza la cola si se pulsa otra canción de la misma lista sin shuffle; `MusicService` construye la cola de `MediaSession` fuera del hilo principal y omite `prepareNext`/metadata duplicados mientras abre pista; `PlayerAlbumCoverFragment` solo carga letras si están visibles; `getSongInfo` se cachea y ejecuta en IO; `BaseAppWidget` omite IPC si el estado no cambió.
- **Solo inglés:** `resourceConfigurations += ['en']`, `locales_config.xml` = solo `en`, selector de idioma recortado a Sistema/English. Las carpetas `values-*` siguen en el repo pero no entran al APK.
- **Dependencias podadas** (con su lección — ver §9): fuera `gridlayout` AndroidX, `mediarouter`, `material-cab`, Retrofit/OkHttp. Gson queda directo (`gson:2.10.1`, lo usa `PreferenceUtil`). `androidx.media:media:1.6.0` es **directa** (antes llegaba vía mediarouter y la rompe todo el servicio). `slidableactivity` y safeargs **siguen** (LockScreen y clases `*Args`).
- **`loading.xml`**: se eliminó `app:layout_gravity` inválido del raíz (quedaba enmascarado por gridlayout).
- **Multidex legacy fuera** (`minSdk 21` ya es nativo).
- **Capturas en WebP** (q85, −82 %): `screenshots/` y `fastlane/.../phoneScreenshots/` son `.webp`, README actualizado. Play Store vía fastlane supply exige JPEG/PNG: si se publica ahí, reconvertir esa carpeta.
- **Accesibilidad**: `contentDescription` en 118 botones solo-icono (31 layouts) reutilizando strings existentes. Al añadir botones nuevos, incluir siempre `android:contentDescription="@string/…"`.
- **CI modernizada**: actions v4 (`checkout`, `setup-java`, `gradle/actions/setup-gradle`, `upload-artifact`), dispara en `main/master/dev` + PR + dispatch. SDK 33 instalado explícitamente en el runner.
- **Rendimiento (aprobado e implementado):** sin extracción de paleta en adaptadores de lista; caché compartida de portada+paleta en widgets (`WidgetArtworkCache`) con debounce por estado; historial/playcount Room en el servicio con transacción (`recordSongPlay`); `DiskCacheStrategy` de canciones se queda en `NONE` por decisión del usuario.
- **Nombre visible = `metroo`:** `app_name` en `values/donottranslate.xml` (y `metroo Debug` en `src/debug`); las apariciones visibles de "Retro Music" se reemplazaron por "metroo" solo en `values/strings.xml` y `values-en-rUS/strings.xml` (únicos locales que entran al APK con `resourceConfigurations=['en']`). Identificadores internos (paquetes `code.name.monkey.retromusic`, estilos `Theme.RetroMusic`, claves de recurso como `retro_music_player`) se mantienen a propósito.
- **Ventana "What's New"/changelog eliminada:** sin `WhatsNewFragment`, `fragment_whats_new.xml`, `assets/retro-changelog.html`, `lastVersion`/`LAST_CHANGELOG_VERSION`, entrada en Acerca de ni `NavigationUtil.gotoWhatNews`. No reañadir popup automático en `MainActivity`. Sus strings quedaron sin uso y se eliminaron junto al resto de strings no referenciadas tras borrar los locales no ingleses (ya no hay `ExtraTranslation`).
- **`appthemehelper` eliminado:** utilidades necesarias internalizadas en `code.name.monkey.retromusic.theme` (`VersionUtils`, `ColorUtil`, `MaterialValueHelper`, `ATHUtil`, `TintHelper`, `ToolbarContentTintHelper`, `AccentColors`). `ThemeStore` sustituido por `AccentStore` (mismo fichero/keys de SharedPreferences `[[kabouzeid_app-theme-helper]]` para conservar el acento del usuario). `ATHActivity/ATHToolbarActivity` sustituidos por `AppToolbarActivity` (tinte de toolbar + recreate al cambiar tema). Preferencias migradas a AndroidX (`PreferenceCategory`, `CheckBoxPreference`, `ListPreference`, `DialogPreference`, `Preference`); `ATEColorPreference`→`preferences/ColorPreference`, `ATESeekBarPreference`→`preferences/UnitSeekBarPreference` (attr `app:prefUnit`); `ATESwitch`→`MaterialSwitch` en `list_item_view_switch*`. Colores ATE usados copiados a `values/theme_colors.xml`; `m3_accent_color` vive en `values-v31/` y `values-night-v31/` (API 31). Las utilidades legacy vendorizadas (`TintHelper`, `ToolbarContentTintHelper`) llevan `@SuppressLint` justificado (`RestrictedApi`, `SoonBlockedPrivateApi`).
- **Temas de reproductor consolidados a 8:** Adaptive, Blur, Card, Classic, Full, Gradient, MD3, Normal. Eliminados BlurCard, Circle, Color, Fit, Flat, Material, Peek, Plain, Simple, Tiny (clases, layouts, previews). Classic también usa `ClassicPlaybackControlsFragment` + include de progreso; `fragment_classic_controls` ya no existe.
- **Solo 2 locales en el repo:** `values/` (default EN) y `values-en-rUS`; eliminadas las otras 40 carpetas `values-<lang>`. Al borrar strings, hacerlo en **ambos** ficheros; ya no hay `ExtraTranslation` de otros idiomas. `strings.xml` recortado a claves referenciadas.
- **Historial/playcount unificados en Room:** eliminados `providers/HistoryStore.java`, `providers/SongPlayCountStore.java`, `service/SongPlayCountHelper.kt` y `helper/StopWatch.kt`. `TopPlayedRepository` lee `HistoryDao`/`PlayCountDao` (Room) y resuelve canciones contra MediaStore limpiando ids huérfanos; al ser interfaz síncrona usa `runBlocking(Dispatchers.IO)` (hay llamadas desde main). `recordSongPlay` en el servicio hace historial+playcount en una transacción y recorta el historial a 100 (`trimHistory`). `PlayCountDao.deleteSong` corregido para borrar de `PlayCountEntity` (antes borraba de `SongEntity` por error). Room se puebla ya en cada cambio de pista, así que no hace falta migrar los `.db` legacy (se pierde solo historial antiguo previo a Room).

## 6. Arquitectura (mapa rápido)

- `App.kt`: Koin (`MainModule.kt`), `AccentStore` por defecto, `WallpaperAccentManager`, shortcuts dinámicos, crash screen.
- Actividades: `AppToolbarActivity` (tinte de toolbar + recreate al cambiar tema) → `AbsThemeActivity` (tema + locale) → `AbsMusicServiceActivity` (servicio) → `AbsSlidingMusicPanelActivity` (panel/bottom-sheet) → `MainActivity`.
- `MusicService`: cola, `PlaybackManager` → `MultiPlayer` / `CrossFadePlayer` (crossfade de audio con `AudioFader`, respeta la escala de animación del sistema), `MediaSessionCompat` + `MediaSessionCallback`.
- Notificación: `PlayingNotificationImpl24` (MediaStyle, **default**) vs `PlayingNotificationClassic` (RemoteViews, preferencia `classicNotification=false`). Índices de acciones en Impl24: 0=favorito, 2=play/pause — no reordenar sin tocar `mActions`.
- Datos: Room `playlist.db` v24 (`RetroDatabase`, migración 23→24 en `RoomMigrations.kt`), DAOs Room con `@Upsert` (requiere Room ≥2.5), repos en capas `Repository → RoomRepository/SongRepository/…`.
- Portadas: `glide/RetroGlideExtension` — canciones con `DiskCacheStrategy.NONE` (decisión explícita del usuario: no cambiar a RESOURCE), `getSongModel()` = Uri de MediaStore o `AudioFileCover` si `isIgnoreMediaStoreArtwork`. La extracción de paleta (`asBitmapPalette`/`RetroMusicColoredTarget`) quedó **fuera de las listas** (Song/Album/HorizontalAlbum/Artist/Genre usan carga simple); solo se calcula en reproductor/detalle/notificación.
- Reproducción y estadísticas: `MusicService` escribe historial+playcount de Room en una transacción (`Repository.recordSongPlay(song, pauseHistory)`, `RealRoomRepository` con `database.withTransaction`); `AbsMusicServiceActivity` ya no escribe (se duplicaba por activity).
- Widgets: `appwidgets/WidgetArtworkCache` decodifica portada+paleta UNA vez por canción (384 px, clave `song.id:dateModified`) y la comparten Big/Card/Circle/Classic/MD3/Small; `BaseAppWidget.notifyChange` omite rebuilds si `song.id:dateModified:isPlaying` no cambió (los cambios de favorito siempre pasan).
- Temas de reproducción: 8 pantallas en `fragments/player/*` (Adaptive, Blur, Card, Classic, Full, Gradient, MD3, Normal). Los controles son subclases finas de `StandardPlayerControlsFragment`; Gradient y Classic los montan en un `FragmentContainerView`. La portada común vive en `PlayerAlbumCoverFragment` (+ `AlbumCoverPagerAdapter`).
- Sin tests en el repo (ni `test` ni `androidTest`): la red de seguridad es compilar en Actions por capas (resources → Kotlin → lint → R8).

## 7. CI y publicación a GitHub

- Workflows: `.github/workflows/android.yml` (jobs `build` debug, `check` lint, `release`) y `.github/workflows/nightly.yml` (`schedule` diario 02:00 UTC + dispatch; artefacto `metro-nightly-<yyyymmdd>.zip`).
- Artefactos: `metro-debug-apk`, `metro-release-apk`, `metro-nightly-*` (caducan a 90 días). Descarga desde la página del run → *Artifacts* (repo privado: requiere sesión).
- **Los pushes con PAT fino no siempre disparan workflows**: tras pushear, si no aparece run, lanzar `workflow_dispatch` vía API para ambos workflows.
- Concurrencia por workflow+ref con `cancel-in-progress`: un dispatch nuevo cancela el run anterior de la misma rama — no lanzar dos veces "por si acaso".
- El repo se creó **privado**; hacerlo público requiere hacerlo a mano en Settings → Danger Zone (el PAT da 403 en `PATCH visibility`). Comprobar visibilidad antes de asumirla.
- **Token en el chat** (el PAT usado para crear el repo/pushear quedó en el historial): rotarlo tras acabar; nunca commitearlo ni pegarlo en ficheros del repo. Para pushear va en la URL `https://tnetis:<TOKEN>@github.com/tnetis/metroo.git` solo en el comando (no persistir en `.git/config`); el formato `x-access-token:` falló una vez, `tnetis:` funcionó.

## 8. Deuda conocida (actualizada)

Corregidos y verificados en CI: crash potencial MD3_Black (estilos en `values/`+`values-night/`), acento ATE residual en nightly (`accentColor()`), nightly optimizado (`initWith release`), motion consistente vía `AppMotion`, lint con baseline (`app/lint-baseline.xml`, solo fallan issues nuevos), duplicación de `layout-land` (`src/land/res`), bug `SongAdapter.text2` (ahora muestra álbum), portadas de artista/notificación acotadas al tamaño de vista (sin `SIZE_ORIGINAL`).

Pendiente:
1. **Toggle de animaciones incompleto:** `itemAnimator` (Default/Draggable) en RecyclerView de listas sigue animando con el toggle activo; quedan animadores sin rutar por `AppMotion` (p. ej. splash AVD). Fix: `itemAnimator = null` si `PreferenceUtil.disableAnimations` y revisar el resto.
2. **Nightly en horizontal:** sin `layout-land`, el player portrait puede recortar controles en horizontal. Fix: rescatar layouts land mínimos en `src/nightly/res` o hacer scrollable el player portrait.
3. **`AppMotion` lee `Settings.Global.ANIMATOR_DURATION_SCALE` en cada llamada** (IPC repetido). Fix: cachear con `ContentObserver` o leer una vez por activity.
4. **Migración de idioma:** con `es` guardado de versiones previas el selector queda en blanco (fallback a EN correcto). Fix: sanear `languageCode` no-`auto`/no-`en` → `auto` en `updateLocale()`.
5. **Iconos nightly parciales:** el desplazamiento óptico no está en `ic_play_arrow_white_*` (notificación) y `ic_person_flat` sin facciones se ve raro en grande.
6. **Layouts de reproductor:** ya son 8 temas; cada uno conserva su layout propio (se pueden reducir más a plantillas compartidas). Iconos `ic_*_white_*` de notificación siguen referenciados.
7. **Rendimiento restante:** temas blur (`BlurTransformation` en CPU).
8. **Lint:** baseline de ~500 issues; `MissingTranslation`, `ImpliedQuantity`, `Instantiatable`, `MissingQuantity` siguen degradados a warning en `app/build.gradle` — no tocar sin revisar. Si se cambia el baseline a propósito, el primer run de lint falla con "Aborting build since new baseline file was created": descargar el artefacto `lint-baseline` y commitearlo.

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
- Al añadir strings: solo en `values/strings.xml` y `values-en-rUS/strings.xml` (únicos locales del repo; mantener ambos sincronizados; el resto de locales se eliminó).
- Commits pequeños y con el porqué en el cuerpo (ver historial: cada fix de CI documenta su causa). No commitear artefactos, `local.properties`, keystores ni tokens.
