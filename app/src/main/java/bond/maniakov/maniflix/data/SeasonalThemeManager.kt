package bond.maniakov.maniflix.data

import android.content.ComponentName
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import bond.maniakov.maniflix.MainActivity
import bond.maniakov.maniflix.model.MovieItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.TimeUnit

object SeasonalThemeManager {
    private const val PREFS_NAME = "maniflix_seasonal_theme"
    private const val KEY_SEASONAL_ENABLED = "seasonal.themeEnabled"
    private const val KEY_AUTO_ICON_ENABLED = "seasonal.autoIconEnabled"
    private const val MIN_RESUME_REFRESH_INTERVAL_MS = 15_000L

    enum class LauncherAlias(val packKey: String, val aliasSuffix: String) {
        DEFAULT("default", ".MainActivityDefault"),
        NEW_YEAR("newyear", ".MainActivityNewYear"),
        TET("tet", ".MainActivityTet"),
        VALENTINE("valentine", ".MainActivityValentine"),
        HUNG_KINGS("hungkings", ".MainActivityHungKings"),
        REUNIFICATION("reunification", ".MainActivityReunification"),
        NATIONAL_DAY("nationalday", ".MainActivityNationalDay"),
        MID_AUTUMN("midautumn", ".MainActivityMidAutumn"),
        HALLOWEEN("halloween", ".MainActivityHalloween"),
        CHRISTMAS("christmas", ".MainActivityChristmas")
    }

    private data class ParsedSeasonalPayload(
        val activeSeason: String,
        val effectiveIconPack: String,
        val customIconUrl: String,
        val iconUrl: String,
        val greeting: String,
        val movies: List<MovieItem>
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    private var appContext: Context? = null
    private var prefs: SharedPreferences? = null
    private var refreshJob: Job? = null
    private var lastFetchAtMs: Long = 0L

    private var _seasonalThemeEnabled by mutableStateOf(true)
    var seasonalThemeEnabled: Boolean
        get() = _seasonalThemeEnabled
        set(value) {
            if (_seasonalThemeEnabled == value) return
            _seasonalThemeEnabled = value
            prefs?.edit()?.putBoolean(KEY_SEASONAL_ENABLED, value)?.apply()
            updateHeaderIconUrl()
            syncLauncherAlias()
            if (value) {
                refresh(force = true)
            }
        }

    private var _autoSeasonalIconEnabled by mutableStateOf(true)
    var autoSeasonalIconEnabled: Boolean
        get() = _autoSeasonalIconEnabled
        set(value) {
            if (_autoSeasonalIconEnabled == value) return
            _autoSeasonalIconEnabled = value
            prefs?.edit()?.putBoolean(KEY_AUTO_ICON_ENABLED, value)?.apply()
            syncLauncherAlias()
        }

    var activeSeason by mutableStateOf("none")
        private set

    var effectiveIconPack by mutableStateOf("default")
        private set

    var customIconUrl by mutableStateOf("")
        private set

    var iconUrl by mutableStateOf("")
        private set

    var headerIconUrl by mutableStateOf("")
        private set

    var greeting by mutableStateOf("")
        private set

    var movies by mutableStateOf<List<MovieItem>>(emptyList())
        private set

    fun init(context: Context) {
        val appCtx = context.applicationContext
        appContext = appCtx
        val sp = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = sp
        _seasonalThemeEnabled = sp.getBoolean(KEY_SEASONAL_ENABLED, true)
        _autoSeasonalIconEnabled = sp.getBoolean(KEY_AUTO_ICON_ENABLED, true)
        updateHeaderIconUrl()
        if (!_seasonalThemeEnabled || !_autoSeasonalIconEnabled) {
            syncLauncherAlias()
        }
    }

    fun refresh(force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && refreshJob?.isActive == true) return
        if (!force && lastFetchAtMs > 0L && (now - lastFetchAtMs) < MIN_RESUME_REFRESH_INTERVAL_MS) {
            return
        }
        refreshJob?.cancel()
        refreshJob = scope.launch {
            val payload = withContext(Dispatchers.IO) { fetchSeasonalPayload() } ?: return@launch
            lastFetchAtMs = System.currentTimeMillis()
            activeSeason = payload.activeSeason
            effectiveIconPack = payload.effectiveIconPack
            customIconUrl = payload.customIconUrl
            iconUrl = payload.iconUrl
            greeting = payload.greeting
            movies = payload.movies
            updateHeaderIconUrl()
            syncLauncherAlias()
        }
    }

    fun seasonTitle(seasonKey: String = activeSeason, uiLang: String = AppPreferences.uiLanguage): String {
        val isEn = uiLang == "en"
        return when (seasonKey.lowercase(Locale.ROOT)) {
            "newyear" -> if (isEn) "Happy New Year" else "Chúc Mừng Năm Mới"
            "tet" -> if (isEn) "Lunar New Year" else "Tết Nguyên Đán"
            "valentine" -> if (isEn) "Valentine's Day" else "Lễ Tình Nhân 14/02"
            "hungkings" -> if (isEn) "Hung Kings' Commemoration" else "Giỗ Tổ Hùng Vương"
            "reunification" -> if (isEn) "Reunification & Labor Day" else "Đại Lễ 30/04 – 01/05"
            "nationalday" -> if (isEn) "Vietnam National Day" else "Quốc Khánh 02/09"
            "midautumn" -> if (isEn) "Mid-Autumn Festival" else "Tết Trung Thu"
            "halloween" -> if (isEn) "Halloween Night" else "Lễ Hội Halloween"
            "christmas" -> if (isEn) "Merry Christmas" else "Giáng Sinh An Lành"
            else -> "ManiFlix"
        }
    }

    fun resolvedGreeting(uiLang: String = AppPreferences.uiLanguage): String {
        val serverGreeting = greeting.trim()
        if (serverGreeting.isNotEmpty()) return serverGreeting
        val isEn = uiLang == "en"
        return when (activeSeason.lowercase(Locale.ROOT)) {
            "newyear" -> if (isEn) "Ring in the New Year with curated picks" else "Khởi đầu năm mới rực rỡ cùng tuyển tập phim đặc sắc"
            "tet" -> if (isEn) "Wishing you a joyful Lunar New Year" else "An khang thịnh vượng — Xem phim hay ngày Tết đoàn viên"
            "valentine" -> if (isEn) "Romantic favorites for Valentine's Day" else "Tuyển tập phim lãng mạn dành riêng cho mùa yêu"
            "hungkings" -> if (isEn) "Honoring Vietnam's cultural heritage" else "Uống nước nhớ nguồn — Kính nhớ công ơn các Vua Hùng"
            "reunification" -> if (isEn) "Celebrating 30/04 & 01/05 with great cinema" else "Mừng đại lễ thống nhất cùng loạt phim tuyển chọn"
            "nationalday" -> if (isEn) "Celebrating Vietnam National Day 02/09" else "Chào mừng Quốc Khánh 02/09 — Tuyển tập phim đặc biệt"
            "midautumn" -> if (isEn) "Warm lantern nights & family classics" else "Trăng rằm đoàn viên — Phim hay cho cả gia đình"
            "halloween" -> if (isEn) "Spooky thrills & midnight mysteries" else "Đêm hội ma quái — Loạt phim kinh dị & bí ẩn tuyển chọn"
            "christmas" -> if (isEn) "Cozy holiday movies for the festive season" else "Mùa Giáng Sinh ấm áp bên những bộ phim đáng nhớ"
            else -> ""
        }
    }

    fun accentColorHex(seasonKey: String = activeSeason): Long {
        return when (seasonKey.lowercase(Locale.ROOT)) {
            "newyear" -> 0xFF38BDF8L
            "tet" -> 0xFFF59E0BL
            "valentine" -> 0xFFF43F5EL
            "hungkings" -> 0xFFD97706L
            "reunification" -> 0xFFEF4444L
            "nationalday" -> 0xFFEF4444L
            "midautumn" -> 0xFFFBBF24L
            "halloween" -> 0xFFF97316L
            "christmas" -> 0xFF10B981L
            else -> 0xFFE5482EL
        }
    }

    private fun updateHeaderIconUrl() {
        if (!seasonalThemeEnabled || activeSeason.equals("none", ignoreCase = true) || activeSeason.isBlank()) {
            headerIconUrl = ""
            return
        }
        val raw = customIconUrl.ifBlank { iconUrl }.trim()
        headerIconUrl = when {
            raw.isEmpty() -> ""
            raw.startsWith("http://", ignoreCase = true) || raw.startsWith("https://", ignoreCase = true) -> raw
            raw.startsWith("/") -> "${AppPreferences.BASE_URL}$raw"
            else -> "${AppPreferences.BASE_URL}/$raw"
        }
    }

    private fun resolveTargetAlias(): LauncherAlias {
        if (!seasonalThemeEnabled || !autoSeasonalIconEnabled) {
            return LauncherAlias.DEFAULT
        }
        val candidate = effectiveIconPack
            .takeIf { it.isNotBlank() && !it.equals("auto", ignoreCase = true) }
            ?: activeSeason
        val normalized = candidate.trim().lowercase(Locale.ROOT)
        if (normalized.isEmpty() || normalized == "none" || normalized == "default") {
            return LauncherAlias.DEFAULT
        }
        return LauncherAlias.entries.firstOrNull { it.packKey == normalized } ?: LauncherAlias.DEFAULT
    }

    private fun syncLauncherAlias() {
        val ctx = appContext ?: return
        val target = resolveTargetAlias()
        val pm = ctx.packageManager
        val appPackage = ctx.packageName
        val manifestPackage = MainActivity::class.java.`package`?.name ?: "bond.maniakov.maniflix"

        runCatching {
            val targetComponent = ComponentName(appPackage, "$manifestPackage${target.aliasSuffix}")
            val targetCurrentlyEnabled = isAliasEffectivelyEnabled(pm, appPackage, manifestPackage, target)
            val enabledOthers = LauncherAlias.entries.filter { alias ->
                alias != target && isAliasEffectivelyEnabled(pm, appPackage, manifestPackage, alias)
            }

            if (targetCurrentlyEnabled && enabledOthers.isEmpty()) {
                return
            }

            // Enable target alias BEFORE disabling currently active aliases so the launcher
            // always sees an active MAIN/LAUNCHER entry.
            if (!targetCurrentlyEnabled) {
                pm.setComponentEnabledSetting(
                    targetComponent,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP
                )
            }

            for (other in enabledOthers) {
                val otherComponent = ComponentName(appPackage, "$manifestPackage${other.aliasSuffix}")
                pm.setComponentEnabledSetting(
                    otherComponent,
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP
                )
            }
        }
    }

    private fun isAliasEffectivelyEnabled(
        pm: PackageManager,
        appPackage: String,
        manifestPackage: String,
        alias: LauncherAlias
    ): Boolean {
        val state = pm.getComponentEnabledSetting(
            ComponentName(appPackage, "$manifestPackage${alias.aliasSuffix}")
        )
        return state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
            (state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && alias == LauncherAlias.DEFAULT)
    }

    private fun fetchSeasonalPayload(): ParsedSeasonalPayload? {
        return runCatching {
            val req = Request.Builder()
                .url("${AppPreferences.BASE_URL}/api/theme/seasonal?limit=36")
                .header("Accept", "application/json")
                .header("Cache-Control", "no-cache")
                .header("User-Agent", "ManiFlix-Android/3.6.13")
                .get()
                .build()

            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) return@runCatching null
                val obj = JSONObject(body)
                if (!obj.optBoolean("ok", true)) return@runCatching null

                val rawSeason = obj.optString("activeSeason", "none").trim().lowercase(Locale.ROOT)
                val season = rawSeason.ifBlank { "none" }
                val rawPack = obj.optString("effectiveIconPack", "").trim().lowercase(Locale.ROOT)
                val pack = rawPack.ifBlank { if (season == "none") "default" else season }
                val customUrl = obj.optString("customIconUrl", "").trim()
                val relIconUrl = obj.optString("iconUrl", "").trim()
                val rawGreeting = obj.optString("greeting", "").trim()
                    .ifBlank { obj.optString("message", "").trim() }
                val movieList = ManiFlixApi.parseMovieList(obj.optJSONArray("movies"))

                ParsedSeasonalPayload(
                    activeSeason = season,
                    effectiveIconPack = pack,
                    customIconUrl = customUrl,
                    iconUrl = relIconUrl,
                    greeting = rawGreeting,
                    movies = movieList
                )
            }
        }.getOrNull()
    }
}
