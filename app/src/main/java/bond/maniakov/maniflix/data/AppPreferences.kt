package bond.maniakov.maniflix.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class AccentPreset(val label: String, val colorHex: Long) {
    CRIMSON("Đỏ", 0xFFFA2D48),
    AMBER("Cam", 0xFFFF6448),
    SKY("Xanh dương", 0xFF0A84FF),
    VIOLET("Tím", 0xFF5E5CE6),
    EMERALD("Xanh lá", 0xFF30D158)
}

enum class SurfaceStyle(val title: String) {
    ADAPTIVE("Tự động"),
    TRANSLUCENT("Trong suốt"),
    MINIMAL("Đơn giản")
}

enum class ThemeMode(val title: String) {
    SYSTEM("Tự động"),
    LIGHT("Sáng"),
    DARK("Tối"),
    OLED("Đen OLED"),
    CUSTOM("Tuỳ chỉnh")
}

data class ThemePalette(
    val accentHex: Long,
    val accent2Hex: Long,
    val bgHex: Long,
    val surfaceHex: Long
)

data class ThemePresetItem(
    val id: String,
    val name: String,
    val dark: ThemePalette,
    val light: ThemePalette
) {
    fun palette(isLight: Boolean): ThemePalette = if (isLight) light else dark
}

val THEME_PRESETS: List<ThemePresetItem> = listOf(
    ThemePresetItem(
        id = "noir_obsidian",
        name = "Editorial Noir",
        dark = ThemePalette(
            accentHex = 0xFFE5482E,
            accent2Hex = 0xFFF25A40,
            bgHex = 0xFF0A0A0C,
            surfaceHex = 0xFF121216
        ),
        light = ThemePalette(
            accentHex = 0xFFD9381E,
            accent2Hex = 0xFFB91C1C,
            bgHex = 0xFFF5F2EB,
            surfaceHex = 0xFFFFFFFF
        )
    ),
    ThemePresetItem(
        id = "noir_crimson",
        name = "Noir Crimson",
        dark = ThemePalette(
            accentHex = 0xFFF43F5E,
            accent2Hex = 0xFFFB7185,
            bgHex = 0xFF0B080B,
            surfaceHex = 0xFF151015
        ),
        light = ThemePalette(
            accentHex = 0xFFE11D48,
            accent2Hex = 0xFFBE123C,
            bgHex = 0xFFFDF2F4,
            surfaceHex = 0xFFFFFFFF
        )
    ),
    ThemePresetItem(
        id = "noir_oled",
        name = "Cinema OLED",
        dark = ThemePalette(
            accentHex = 0xFFF97316,
            accent2Hex = 0xFFFB923C,
            bgHex = 0xFF000000,
            surfaceHex = 0xFF0A0A0C
        ),
        light = ThemePalette(
            accentHex = 0xFFEA580C,
            accent2Hex = 0xFFC2410C,
            bgHex = 0xFFFAFAF9,
            surfaceHex = 0xFFFFFFFF
        )
    ),
    ThemePresetItem(
        id = "noir_matcha",
        name = "Matcha Noir",
        dark = ThemePalette(
            accentHex = 0xFF34D399,
            accent2Hex = 0xFF10B981,
            bgHex = 0xFF090E0B,
            surfaceHex = 0xFF111A14
        ),
        light = ThemePalette(
            accentHex = 0xFF059669,
            accent2Hex = 0xFF047857,
            bgHex = 0xFFF0F7F2,
            surfaceHex = 0xFFFFFFFF
        )
    ),
    ThemePresetItem(
        id = "noir_indigo",
        name = "Midnight Noir",
        dark = ThemePalette(
            accentHex = 0xFF6366F1,
            accent2Hex = 0xFF818CF8,
            bgHex = 0xFF090B12,
            surfaceHex = 0xFF111522
        ),
        light = ThemePalette(
            accentHex = 0xFF4F46E5,
            accent2Hex = 0xFF4338CA,
            bgHex = 0xFFF3F5FC,
            surfaceHex = 0xFFFFFFFF
        )
    ),
    ThemePresetItem(
        id = "noir_backrooms",
        name = "Backrooms (Level 0)",
        dark = ThemePalette(
            accentHex = 0xFFD4B84A,
            accent2Hex = 0xFFA1862A,
            bgHex = 0xFF15130B,
            surfaceHex = 0xFF1F1C11
        ),
        light = ThemePalette(
            accentHex = 0xFF9E7614,
            accent2Hex = 0xFF7A5A0D,
            bgHex = 0xFFE6DCAD,
            surfaceHex = 0xFFEFE7C2
        )
    )
)

enum class SoundProfileMode(val title: String) {
    STANDARD("Mặc định"),
    DIALOGUE("Rõ lời thoại"),
    BASS_BOOST("Tăng âm trầm")
}

enum class IntroSkipBehavior(val title: String) {
    BUTTON("Hiện nút bỏ qua"),
    AUTO("Tự động bỏ qua"),
    OFF("Tắt")
}

enum class ExternalPlayerOption(val title: String, val packageName: String?) {
    INTERNAL("Trình phát tích hợp", null),
    VLC("VLC", "org.videolan.vlc"),
    MPV("MPV", "is.xyz.mpv"),
    MX_PLAYER("MX Player", "com.mxtech.videoplayer.ad")
}

object AppPreferences {
    const val BASE_URL = "https://phim.maniakov.bond"
    private const val PREFS_NAME = "maniflix_preferences"

    private const val KEY_ACCENT = "pref.accentPreset"
    private const val KEY_SURFACE = "pref.surfaceStyle"
    private const val KEY_OLED = "pref.oledBlack"
    private const val KEY_THEME_MODE = "pref.themeMode"
    private const val KEY_CUSTOM_ACCENT = "pref.customAccentHex"
    private const val KEY_CUSTOM_ACCENT2 = "pref.customAccent2Hex"
    private const val KEY_CUSTOM_BG = "pref.customBgHex"
    private const val KEY_CUSTOM_SURFACE = "pref.customSurfaceHex"
    private const val KEY_ACTIVE_PRESET = "pref.activePresetId"
    private const val KEY_PLAYER_CUSTOM_ZOOM = "pref.playerCustomZoom"
    private const val KEY_PLAYER_CUSTOM_SCALE_X = "pref.playerCustomScaleX"
    private const val KEY_PLAYER_CUSTOM_SCALE_Y = "pref.playerCustomScaleY"
    private const val KEY_PLAYER_CUSTOM_ASPECT_RATIO = "pref.playerCustomAspectRatio"
    private const val KEY_AMBIENT = "pref.ambientArtwork"
    private const val KEY_GRID_COLS = "pref.gridColumnsPhone"
    private const val KEY_HAPTICS = "pref.hapticsEnabled"
    private const val KEY_SOUND_PROFILE = "pref.soundProfile"
    private const val KEY_COMFORT_GAIN = "pref.comfortGain"
    private const val KEY_VOLUME_BOOST_PCT = "pref.volumeBoostPct"
    private const val KEY_SUBTITLE_SCALE = "pref.subtitleScale"
    private const val KEY_SUBTITLE_COLOR_HEX = "pref.subtitleColorHex"
    private const val KEY_SUBTITLE_STYLE = "pref.subtitleStyle"
    private const val KEY_SUBTITLE_BOLD = "pref.subtitleBold"
    private const val KEY_SUBTITLE_POSITION = "pref.subtitlePosition"
    private const val KEY_SUBTITLE_FONT_KEY = "pref.subtitleFontKey"
    private const val KEY_AUTO_PIP = "pref.autoPiP"
    private const val KEY_AUTO_ROTATE = "pref.autoRotateLandscape"
    private const val KEY_AUTO_CUT_ADS = "pref.autoCutAds"
    private const val KEY_INTRO_SKIP = "pref.introSkipBehavior"
    private const val KEY_AUTO_NEXT = "pref.autoNextEpisode"
    private const val KEY_DOUBLE_TAP = "pref.doubleTapSeekSeconds"
    private const val KEY_LONG_PRESS_SPEED = "pref.longPressSpeed"
    private const val KEY_EXTERNAL_PLAYER = "pref.externalPlayer"
    private const val KEY_UI_LANGUAGE = "pref.uiLanguage"
    private const val KEY_DEFAULT_SUBTITLE = "pref.defaultSubtitleLang"
    private const val KEY_LANG_SETUP_DONE = "pref.hasCompletedLanguageSetup"
    private const val KEY_DISMISSED_NOTICE_ID = "pref.dismissedNoticeId"

    private var prefs: SharedPreferences? = null

    private var _accentPreset by mutableStateOf(AccentPreset.CRIMSON)
    var accentPreset: AccentPreset
        get() = _accentPreset
        set(value) {
            _accentPreset = value
            _customAccentHex = value.colorHex
            _customAccent2Hex = value.colorHex
            prefs?.edit()
                ?.putString(KEY_ACCENT, value.name)
                ?.putLong(KEY_CUSTOM_ACCENT, value.colorHex)
                ?.putLong(KEY_CUSTOM_ACCENT2, value.colorHex)
                ?.apply()
        }

    private var _surfaceStyle by mutableStateOf(SurfaceStyle.ADAPTIVE)
    var surfaceStyle: SurfaceStyle
        get() = _surfaceStyle
        set(value) {
            _surfaceStyle = value
            prefs?.edit()?.putString(KEY_SURFACE, value.name)?.apply()
        }

    private var _themeMode by mutableStateOf(ThemeMode.DARK)
    var themeMode: ThemeMode
        get() = _themeMode
        set(value) {
            _themeMode = value
            prefs?.edit()
                ?.putString(KEY_THEME_MODE, value.name)
                ?.putBoolean(KEY_OLED, value == ThemeMode.OLED)
                ?.apply()
        }

    private var _customAccentHex by mutableLongStateOf(0xFFE5482E)
    var customAccentHex: Long
        get() = _customAccentHex
        set(value) {
            val opaque = value or 0xFF000000L
            _customAccentHex = opaque
            prefs?.edit()?.putLong(KEY_CUSTOM_ACCENT, opaque)?.apply()
        }

    private var _customAccent2Hex by mutableLongStateOf(0xFFF25A40)
    var customAccent2Hex: Long
        get() = _customAccent2Hex
        set(value) {
            val opaque = value or 0xFF000000L
            _customAccent2Hex = opaque
            prefs?.edit()?.putLong(KEY_CUSTOM_ACCENT2, opaque)?.apply()
        }

    private var _customBgHex by mutableLongStateOf(0xFF0A0A0C)
    var customBgHex: Long
        get() = _customBgHex
        set(value) {
            val opaque = value or 0xFF000000L
            _customBgHex = opaque
            prefs?.edit()?.putLong(KEY_CUSTOM_BG, opaque)?.apply()
        }

    private var _customSurfaceHex by mutableLongStateOf(0xFF121216)
    var customSurfaceHex: Long
        get() = _customSurfaceHex
        set(value) {
            val opaque = value or 0xFF000000L
            _customSurfaceHex = opaque
            prefs?.edit()?.putLong(KEY_CUSTOM_SURFACE, opaque)?.apply()
        }

    private var _activePresetId by mutableStateOf("noir_obsidian")
    var activePresetId: String
        get() = _activePresetId
        set(value) {
            _activePresetId = value
            prefs?.edit()?.putString(KEY_ACTIVE_PRESET, value)?.apply()
        }

    private var _playerCustomZoom by mutableFloatStateOf(1.0f)
    var playerCustomZoom: Float
        get() = _playerCustomZoom
        set(value) {
            val clamped = value.coerceIn(0.5f, 2.0f)
            _playerCustomZoom = clamped
            prefs?.edit()?.putFloat(KEY_PLAYER_CUSTOM_ZOOM, clamped)?.apply()
        }

    private var _playerCustomScaleX by mutableFloatStateOf(1.0f)
    var playerCustomScaleX: Float
        get() = _playerCustomScaleX
        set(value) {
            val clamped = value.coerceIn(0.5f, 2.0f)
            _playerCustomScaleX = clamped
            prefs?.edit()?.putFloat(KEY_PLAYER_CUSTOM_SCALE_X, clamped)?.apply()
        }

    private var _playerCustomScaleY by mutableFloatStateOf(1.0f)
    var playerCustomScaleY: Float
        get() = _playerCustomScaleY
        set(value) {
            val clamped = value.coerceIn(0.5f, 2.0f)
            _playerCustomScaleY = clamped
            prefs?.edit()?.putFloat(KEY_PLAYER_CUSTOM_SCALE_Y, clamped)?.apply()
        }

    private var _playerCustomAspectRatio by mutableFloatStateOf(0f)
    var playerCustomAspectRatio: Float
        get() = _playerCustomAspectRatio
        set(value) {
            val normalized = if (value <= 0.05f) 0f else value.coerceIn(1.0f, 2.6f)
            _playerCustomAspectRatio = normalized
            prefs?.edit()?.putFloat(KEY_PLAYER_CUSTOM_ASPECT_RATIO, normalized)?.apply()
        }

    val oledBlackEnabled: Boolean
        get() = themeMode == ThemeMode.OLED

    private var _ambientArtworkEnabled by mutableStateOf(true)
    var ambientArtworkEnabled: Boolean
        get() = _ambientArtworkEnabled
        set(value) {
            _ambientArtworkEnabled = value
            prefs?.edit()?.putBoolean(KEY_AMBIENT, value)?.apply()
        }

    private var _gridColumnsPhone by mutableIntStateOf(3)
    var gridColumnsPhone: Int
        get() = _gridColumnsPhone
        set(value) {
            val normalized = if (value == 2) 2 else 3
            _gridColumnsPhone = normalized
            prefs?.edit()?.putInt(KEY_GRID_COLS, normalized)?.apply()
        }

    private var _hapticsEnabled by mutableStateOf(true)
    var hapticsEnabled: Boolean
        get() = _hapticsEnabled
        set(value) {
            _hapticsEnabled = value
            prefs?.edit()?.putBoolean(KEY_HAPTICS, value)?.apply()
        }

    private var _soundProfile by mutableStateOf(SoundProfileMode.STANDARD)
    var soundProfile: SoundProfileMode
        get() = _soundProfile
        set(value) {
            _soundProfile = value
            prefs?.edit()?.putString(KEY_SOUND_PROFILE, value.name)?.apply()
        }

    private var _comfortGain by mutableFloatStateOf(1f)
    var comfortGain: Float
        get() = _comfortGain
        set(value) {
            val clamped = value.coerceIn(0.5f, 1.5f)
            _comfortGain = clamped
            prefs?.edit()?.putFloat(KEY_COMFORT_GAIN, clamped)?.apply()
        }

    private var _volumeBoostPct by mutableIntStateOf(100)
    var volumeBoostPct: Int
        get() = _volumeBoostPct
        set(value) {
            val clamped = value.coerceIn(100, 300)
            val snapped = (100 + (((clamped - 100) + 12) / 25) * 25).coerceIn(100, 300)
            _volumeBoostPct = snapped
            prefs?.edit()?.putInt(KEY_VOLUME_BOOST_PCT, snapped)?.apply()
        }

    private var _subtitleScale by mutableIntStateOf(100)
    var subtitleScale: Int
        get() = _subtitleScale
        set(value) {
            val clamped = value.coerceIn(60, 200)
            _subtitleScale = clamped
            prefs?.edit()?.putInt(KEY_SUBTITLE_SCALE, clamped)?.apply()
        }

    private var _subtitleColorHex by mutableStateOf("#FFFFFF")
    var subtitleColorHex: String
        get() = _subtitleColorHex
        set(value) {
            val normalized = normalizeSubtitleColor(value)
            _subtitleColorHex = normalized
            prefs?.edit()?.putString(KEY_SUBTITLE_COLOR_HEX, normalized)?.apply()
        }

    private var _subtitleStyle by mutableStateOf("outline")
    var subtitleStyle: String
        get() = _subtitleStyle
        set(value) {
            val normalized = normalizeSubtitleStyle(value)
            _subtitleStyle = normalized
            prefs?.edit()?.putString(KEY_SUBTITLE_STYLE, normalized)?.apply()
        }

    private var _subtitleBold by mutableStateOf(true)
    var subtitleBold: Boolean
        get() = _subtitleBold
        set(value) {
            _subtitleBold = value
            prefs?.edit()?.putBoolean(KEY_SUBTITLE_BOLD, value)?.apply()
        }

    private var _subtitlePosition by mutableStateOf("mid")
    var subtitlePosition: String
        get() = _subtitlePosition
        set(value) {
            val normalized = normalizeSubtitlePosition(value)
            _subtitlePosition = normalized
            prefs?.edit()?.putString(KEY_SUBTITLE_POSITION, normalized)?.apply()
        }

    private var _subtitleFontKey by mutableStateOf("")
    var subtitleFontKey: String
        get() = _subtitleFontKey
        set(value) {
            val trimmed = value.trim()
            _subtitleFontKey = trimmed
            prefs?.edit()?.putString(KEY_SUBTITLE_FONT_KEY, trimmed)?.apply()
        }

    private var _autoPiP by mutableStateOf(true)
    var autoPiP: Boolean
        get() = _autoPiP
        set(value) {
            _autoPiP = value
            prefs?.edit()?.putBoolean(KEY_AUTO_PIP, value)?.apply()
        }

    private var _autoRotateLandscape by mutableStateOf(false)
    var autoRotateLandscape: Boolean
        get() = _autoRotateLandscape
        set(value) {
            _autoRotateLandscape = value
            prefs?.edit()?.putBoolean(KEY_AUTO_ROTATE, value)?.apply()
        }

    private var _autoCutAds by mutableStateOf(true)
    var autoCutAds: Boolean
        get() = _autoCutAds
        set(value) {
            _autoCutAds = value
            prefs?.edit()?.putBoolean(KEY_AUTO_CUT_ADS, value)?.apply()
        }

    private var _introSkipBehavior by mutableStateOf(IntroSkipBehavior.BUTTON)
    var introSkipBehavior: IntroSkipBehavior
        get() = _introSkipBehavior
        set(value) {
            _introSkipBehavior = value
            prefs?.edit()?.putString(KEY_INTRO_SKIP, value.name)?.apply()
        }

    private var _autoNextEpisode by mutableStateOf(true)
    var autoNextEpisode: Boolean
        get() = _autoNextEpisode
        set(value) {
            _autoNextEpisode = value
            prefs?.edit()?.putBoolean(KEY_AUTO_NEXT, value)?.apply()
        }

    private var _doubleTapSeekSeconds by mutableIntStateOf(10)
    var doubleTapSeekSeconds: Int
        get() = _doubleTapSeekSeconds
        set(value) {
            val normalized = if (value in listOf(5, 10, 15, 30)) value else 10
            _doubleTapSeekSeconds = normalized
            prefs?.edit()?.putInt(KEY_DOUBLE_TAP, normalized)?.apply()
        }

    private var _longPressSpeed by mutableFloatStateOf(2.0f)
    var longPressSpeed: Float
        get() = _longPressSpeed
        set(value) {
            val normalized = if (value >= 1.25f) value else 2.0f
            _longPressSpeed = normalized
            prefs?.edit()?.putFloat(KEY_LONG_PRESS_SPEED, normalized)?.apply()
        }

    private var _externalPlayer by mutableStateOf(ExternalPlayerOption.INTERNAL)
    var externalPlayer: ExternalPlayerOption
        get() = _externalPlayer
        set(value) {
            _externalPlayer = value
            prefs?.edit()?.putString(KEY_EXTERNAL_PLAYER, value.name)?.apply()
        }

    private var _uiLanguage by mutableStateOf("vi")
    var uiLanguage: String
        get() = _uiLanguage
        set(value) {
            val norm = if (value == "en") "en" else "vi"
            _uiLanguage = norm
            prefs?.edit()?.putString(KEY_UI_LANGUAGE, norm)?.apply()
        }

    private var _defaultSubtitleLang by mutableStateOf("vi")
    var defaultSubtitleLang: String
        get() = _defaultSubtitleLang
        set(value) {
            val norm = if (value == "en" || value == "off") value else "vi"
            _defaultSubtitleLang = norm
            prefs?.edit()?.putString(KEY_DEFAULT_SUBTITLE, norm)?.apply()
        }

    private var _hasCompletedLanguageSetup by mutableStateOf(true)
    var hasCompletedLanguageSetup: Boolean
        get() = _hasCompletedLanguageSetup
        set(value) {
            _hasCompletedLanguageSetup = value
            prefs?.edit()?.putBoolean(KEY_LANG_SETUP_DONE, value)?.apply()
        }

    private var _dismissedNoticeId by mutableStateOf("")
    var dismissedNoticeId: String
        get() = _dismissedNoticeId
        set(value) {
            _dismissedNoticeId = value
            prefs?.edit()?.putString(KEY_DISMISSED_NOTICE_ID, value)?.apply()
        }

    fun tr(vi: String, en: String): String = if (uiLanguage == "en") en else vi

    fun init(context: Context) {
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = sp

        _accentPreset = parseEnum(sp.getString(KEY_ACCENT, null), AccentPreset.CRIMSON)
        _surfaceStyle = parseEnum(sp.getString(KEY_SURFACE, null), SurfaceStyle.ADAPTIVE)
        val defaultObsidian = THEME_PRESETS.first()
        val rawPreset = sp.getString(KEY_ACTIVE_PRESET, null)?.trim().orEmpty()
        val savedThemeRaw = sp.getString(KEY_THEME_MODE, null)
        _themeMode = if (savedThemeRaw != null) {
            parseEnum(savedThemeRaw, ThemeMode.DARK)
        } else if (sp.getBoolean(KEY_OLED, false)) {
            ThemeMode.OLED
        } else {
            ThemeMode.DARK
        }

        val migratedLegacy = migrateLegacyPreset(rawPreset)
        if (rawPreset.isEmpty()) {
            applyPreset(defaultObsidian, isLight = _themeMode == ThemeMode.LIGHT)
        } else if (migratedLegacy != null) {
            val (preset, forceLight) = migratedLegacy
            val useLight = forceLight || _themeMode == ThemeMode.LIGHT
            applyPreset(preset, isLight = useLight)
        } else {
            val matched = findPreset(rawPreset)
            val fallbackPalette = (matched ?: defaultObsidian).palette(_themeMode == ThemeMode.LIGHT)
            _activePresetId = matched?.id ?: rawPreset
            _customAccentHex = if (sp.contains(KEY_CUSTOM_ACCENT)) {
                sp.getLong(KEY_CUSTOM_ACCENT, fallbackPalette.accentHex) or 0xFF000000L
            } else {
                fallbackPalette.accentHex
            }
            _customAccent2Hex = if (sp.contains(KEY_CUSTOM_ACCENT2)) {
                sp.getLong(KEY_CUSTOM_ACCENT2, fallbackPalette.accent2Hex) or 0xFF000000L
            } else {
                fallbackPalette.accent2Hex
            }
            _customBgHex = if (sp.contains(KEY_CUSTOM_BG)) {
                sp.getLong(KEY_CUSTOM_BG, fallbackPalette.bgHex) or 0xFF000000L
            } else {
                fallbackPalette.bgHex
            }
            _customSurfaceHex = if (sp.contains(KEY_CUSTOM_SURFACE)) {
                sp.getLong(KEY_CUSTOM_SURFACE, fallbackPalette.surfaceHex) or 0xFF000000L
            } else {
                fallbackPalette.surfaceHex
            }
        }

        _playerCustomZoom = sp.getFloat(KEY_PLAYER_CUSTOM_ZOOM, 1.0f).coerceIn(0.5f, 2.0f)
        _playerCustomScaleX = sp.getFloat(KEY_PLAYER_CUSTOM_SCALE_X, 1.0f).coerceIn(0.5f, 2.0f)
        _playerCustomScaleY = sp.getFloat(KEY_PLAYER_CUSTOM_SCALE_Y, 1.0f).coerceIn(0.5f, 2.0f)
        val rawCustomRatio = sp.getFloat(KEY_PLAYER_CUSTOM_ASPECT_RATIO, 0f)
        _playerCustomAspectRatio = if (rawCustomRatio <= 0.05f) 0f else rawCustomRatio.coerceIn(1.0f, 2.6f)
        _ambientArtworkEnabled = sp.getBoolean(KEY_AMBIENT, true)
        val cols = sp.getInt(KEY_GRID_COLS, 3)
        _gridColumnsPhone = if (cols == 2 || cols == 3) cols else 3
        _hapticsEnabled = sp.getBoolean(KEY_HAPTICS, true)

        _soundProfile = parseEnum(sp.getString(KEY_SOUND_PROFILE, null), SoundProfileMode.STANDARD)
        val gain = sp.getFloat(KEY_COMFORT_GAIN, 1.0f)
        _comfortGain = if (gain > 0.1f) gain.coerceIn(0.5f, 1.5f) else 1.0f
        val rawBoost = sp.getInt(KEY_VOLUME_BOOST_PCT, 100).coerceIn(100, 300)
        _volumeBoostPct = (100 + (((rawBoost - 100) + 12) / 25) * 25).coerceIn(100, 300)
        _subtitleScale = sp.getInt(KEY_SUBTITLE_SCALE, 100).coerceIn(60, 200)
        _subtitleColorHex = normalizeSubtitleColor(sp.getString(KEY_SUBTITLE_COLOR_HEX, "#FFFFFF"))
        _subtitleStyle = normalizeSubtitleStyle(sp.getString(KEY_SUBTITLE_STYLE, "outline"))
        _subtitleBold = sp.getBoolean(KEY_SUBTITLE_BOLD, true)
        _subtitlePosition = normalizeSubtitlePosition(sp.getString(KEY_SUBTITLE_POSITION, "mid"))
        _subtitleFontKey = sp.getString(KEY_SUBTITLE_FONT_KEY, "")?.trim().orEmpty()

        _autoPiP = sp.getBoolean(KEY_AUTO_PIP, true)
        _autoRotateLandscape = sp.getBoolean(KEY_AUTO_ROTATE, false)
        _autoCutAds = sp.getBoolean(KEY_AUTO_CUT_ADS, true)
        _introSkipBehavior = parseEnum(sp.getString(KEY_INTRO_SKIP, null), IntroSkipBehavior.BUTTON)
        _autoNextEpisode = sp.getBoolean(KEY_AUTO_NEXT, true)
        val seek = sp.getInt(KEY_DOUBLE_TAP, 10)
        _doubleTapSeekSeconds = if (seek in listOf(5, 10, 15, 30)) seek else 10
        val speed = sp.getFloat(KEY_LONG_PRESS_SPEED, 2.0f)
        _longPressSpeed = if (speed >= 1.25f) speed else 2.0f
        _externalPlayer = parseEnum(sp.getString(KEY_EXTERNAL_PLAYER, null), ExternalPlayerOption.INTERNAL)
        val savedLang = sp.getString(KEY_UI_LANGUAGE, "vi")
        _uiLanguage = if (savedLang == "en") "en" else "vi"
        val savedSub = sp.getString(KEY_DEFAULT_SUBTITLE, "vi")
        _defaultSubtitleLang = if (savedSub == "en" || savedSub == "off") savedSub else "vi"
        _hasCompletedLanguageSetup = sp.getBoolean(KEY_LANG_SETUP_DONE, false)
        _dismissedNoticeId = sp.getString(KEY_DISMISSED_NOTICE_ID, "").orEmpty()
    }

    fun findPreset(id: String?): ThemePresetItem? {
        val normalized = normalizePresetId(id) ?: return null
        return THEME_PRESETS.firstOrNull { it.id == normalized }
    }

    fun normalizePresetId(rawId: String?): String? {
        val pid = rawId?.trim()?.lowercase().orEmpty()
        if (pid.isEmpty()) return null
        return when (pid) {
            "crimson_violet", "apple-dark", "pure_light", "dark", "light", "system" -> "noir_obsidian"
            "netflix_oled", "oled" -> "noir_oled"
            "midnight_indigo" -> "noir_indigo"
            "emerald_aurora" -> "noir_matcha"
            "cyber_rose" -> "noir_crimson"
            else -> pid
        }
    }

    private fun migrateLegacyPreset(rawId: String): Pair<ThemePresetItem, Boolean>? {
        val pid = rawId.trim().lowercase()
        val (targetId, forceLight) = when (pid) {
            "crimson_violet", "apple-dark", "dark" -> "noir_obsidian" to false
            "pure_light", "light" -> "noir_obsidian" to true
            "netflix_oled", "oled" -> "noir_oled" to false
            "midnight_indigo" -> "noir_indigo" to false
            "emerald_aurora" -> "noir_matcha" to false
            "cyber_rose" -> "noir_crimson" to false
            else -> return null
        }
        val preset = THEME_PRESETS.firstOrNull { it.id == targetId } ?: return null
        return preset to forceLight
    }

    fun applyPreset(preset: ThemePresetItem, isLight: Boolean = (themeMode == ThemeMode.LIGHT)) {
        val palette = preset.palette(isLight)
        themeMode = when {
            isLight -> ThemeMode.LIGHT
            preset.id == "noir_oled" -> ThemeMode.OLED
            else -> ThemeMode.DARK
        }
        customAccentHex = palette.accentHex
        customAccent2Hex = palette.accent2Hex
        customBgHex = palette.bgHex
        customSurfaceHex = palette.surfaceHex
        activePresetId = preset.id
        AccentPreset.entries.firstOrNull { it.colorHex == (palette.accentHex or 0xFF000000L) }?.let { match ->
            _accentPreset = match
            prefs?.edit()?.putString(KEY_ACCENT, match.name)?.apply()
        }
    }

    fun setDarkLightMode(isLight: Boolean) {
        val matched = findPreset(activePresetId)
        if (matched != null) {
            applyPreset(matched, isLight = isLight)
            return
        }
        val fallback = THEME_PRESETS.first().palette(isLight)
        val bgIsCurrentlyLight = colorLuminance(customBgHex) > 0.52f
        themeMode = if (isLight) ThemeMode.LIGHT else ThemeMode.DARK
        if (bgIsCurrentlyLight != isLight) {
            customBgHex = fallback.bgHex
            customSurfaceHex = fallback.surfaceHex
        }
    }

    fun colorLuminance(argb: Long): Float {
        val r = ((argb shr 16) and 0xFF) / 255f
        val g = ((argb shr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        return 0.2126f * r + 0.7152f * g + 0.0722f * b
    }

    val SUBTITLE_COLOR_PRESETS: List<Pair<String, String>> = listOf(
        "#FFFFFF" to "Trắng",
        "#F8FAFC" to "Trắng sáng",
        "#FEF08A" to "Vàng nhạt",
        "#FFE066" to "Vàng",
        "#FBBF24" to "Hổ phách",
        "#FB923C" to "Cam",
        "#F87171" to "Đỏ san hô",
        "#FDA4AF" to "Hồng phấn",
        "#F472B6" to "Hồng",
        "#E879F9" to "Tím hồng",
        "#C084FC" to "Tím nhạt",
        "#A78BFA" to "Oải hương",
        "#7DD3FC" to "Xanh trời",
        "#60A5FA" to "Xanh dương",
        "#34D399" to "Xanh ngọc",
        "#A3E635" to "Xanh chanh",
        "#CBD5E1" to "Bạc",
        "#94A3B8" to "Xám xanh"
    )

    private val HEX_COLOR_REGEX = Regex("^#[0-9A-F]{6}$")

    fun resetSubtitleStyle() {
        subtitleScale = 100
        subtitleColorHex = "#FFFFFF"
        subtitleStyle = "outline"
        subtitleBold = true
        subtitlePosition = "mid"
        subtitleFontKey = ""
    }

    fun normalizeSubtitleColor(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        val withHash = if (trimmed.startsWith("#")) trimmed else "#$trimmed"
        val upper = withHash.uppercase()
        return if (HEX_COLOR_REGEX.matches(upper)) upper else "#FFFFFF"
    }

    private fun normalizeSubtitleStyle(raw: String?): String {
        val lower = raw?.trim()?.lowercase().orEmpty()
        return if (lower in setOf("outline", "shadow", "box55", "box85")) lower else "outline"
    }

    private fun normalizeSubtitlePosition(raw: String?): String {
        val lower = raw?.trim()?.lowercase().orEmpty()
        return if (lower in setOf("low", "mid", "high")) lower else "mid"
    }

    fun resetCustomAspect() {
        playerCustomZoom = 1.0f
        playerCustomScaleX = 1.0f
        playerCustomScaleY = 1.0f
        playerCustomAspectRatio = 0f
    }

    fun formatColorHex(argb: Long): String {
        val rgb = (argb and 0x00FFFFFFL).toInt()
        return String.format("#%06X", rgb)
    }

    fun parseColorHex(hex: String?, fallback: Long): Long {
        val cleaned = hex?.trim()?.removePrefix("#").orEmpty()
        if (cleaned.length != 6) return fallback
        val parsed = cleaned.toLongOrNull(16) ?: return fallback
        return 0xFF000000L or parsed
    }

    fun resetToDefaults() {
        surfaceStyle = SurfaceStyle.ADAPTIVE
        _accentPreset = AccentPreset.CRIMSON
        prefs?.edit()?.putString(KEY_ACCENT, AccentPreset.CRIMSON.name)?.apply()
        applyPreset(THEME_PRESETS.first(), isLight = false)
        resetCustomAspect()
        ambientArtworkEnabled = true
        gridColumnsPhone = 3
        hapticsEnabled = true
        soundProfile = SoundProfileMode.STANDARD
        comfortGain = 1f
        volumeBoostPct = 100
        resetSubtitleStyle()
        autoPiP = true
        autoRotateLandscape = false
        autoCutAds = true
        introSkipBehavior = IntroSkipBehavior.BUTTON
        autoNextEpisode = true
        doubleTapSeekSeconds = 10
        longPressSpeed = 2.0f
        externalPlayer = ExternalPlayerOption.INTERNAL
    }

    private inline fun <reified T : Enum<T>> parseEnum(raw: String?, fallback: T): T {
        if (raw.isNullOrBlank()) return fallback
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(fallback)
    }
}
