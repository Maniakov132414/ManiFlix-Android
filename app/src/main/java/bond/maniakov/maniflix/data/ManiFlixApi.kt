package bond.maniakov.maniflix.data

import android.content.Context
import android.util.LruCache
import bond.maniakov.maniflix.model.ActiveAnnouncementResult
import bond.maniakov.maniflix.model.AdMarker
import bond.maniakov.maniflix.model.AdminCommentRecord
import bond.maniakov.maniflix.model.AdminMarkerRecord
import bond.maniakov.maniflix.model.AdminReportRecord
import bond.maniakov.maniflix.model.AdminSystemStats
import bond.maniakov.maniflix.model.AdminUserRecord
import bond.maniakov.maniflix.model.AndroidVersionConfig
import bond.maniakov.maniflix.model.AppAnnouncement
import bond.maniakov.maniflix.model.AppVariantInfo
import bond.maniakov.maniflix.model.AuthResult
import bond.maniakov.maniflix.model.DiscoverBootstrapResult
import bond.maniakov.maniflix.model.EpisodeItem
import bond.maniakov.maniflix.model.EpisodeServer
import bond.maniakov.maniflix.model.FavoriteEntry
import bond.maniakov.maniflix.model.FranchiseSeason
import bond.maniakov.maniflix.model.HistoryEntry
import bond.maniakov.maniflix.model.MovieComment
import bond.maniakov.maniflix.model.MovieCommunityResult
import bond.maniakov.maniflix.model.MovieDetail
import bond.maniakov.maniflix.model.MovieDetailResult
import bond.maniakov.maniflix.model.MovieItem
import bond.maniakov.maniflix.model.MovieTag
import bond.maniakov.maniflix.model.TitleLocalizer
import bond.maniakov.maniflix.model.UpcomingCounts
import bond.maniakov.maniflix.model.UpcomingFeedResult
import bond.maniakov.maniflix.model.UpcomingItem
import bond.maniakov.maniflix.model.UpcomingReminderCheckResult
import bond.maniakov.maniflix.model.UpcomingReminderStatus
import bond.maniakov.maniflix.model.UserInfo
import bond.maniakov.maniflix.model.UserThemeConfig
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Cache
import okhttp3.ConnectionPool
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okio.Buffer
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

class ApiHttpException(val statusCode: Int, override val message: String) : Exception(message)

data class SpeedtestPingResult(
    val pingMs: Int,
    val jitterMs: Int
)

object ManiFlixApi {
    private const val CONNECT_TIMEOUT_SEC = 12L
    private const val READ_TIMEOUT_SEC = 18L
    private const val WRITE_TIMEOUT_SEC = 18L
    private const val DISK_CACHE_BYTES = 64L * 1024L * 1024L
    private const val USER_AGENT = "ManiFlix-Android/3.6.13"

    private const val CF_PING_URL = "https://speed.cloudflare.com/__down?bytes=0"
    private const val CF_DOWN_5MB_URL = "https://speed.cloudflare.com/__down?bytes=5000000"
    private const val CF_DOWN_1MB_URL = "https://speed.cloudflare.com/__down?bytes=1000000"
    private const val CF_UP_URL = "https://speed.cloudflare.com/__up"

    private data class CachedJsonEntry(
        val body: String,
        val expiresAtMs: Long
    )

    @Volatile
    private var cacheRootDir: File? = null
    private val apiScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sharedConnectionPool = ConnectionPool(12, 5, TimeUnit.MINUTES)
    private val jsonMemoryCache = LruCache<String, CachedJsonEntry>(160)
    private val inflightGets = ConcurrentHashMap<String, CompletableDeferred<String>>()

    fun init(context: Context) {
        if (cacheRootDir == null) {
            cacheRootDir = context.applicationContext.cacheDir
        }
    }

    private val apiClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectionPool(sharedConnectionPool)
            .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
            .connectTimeout(CONNECT_TIMEOUT_SEC, TimeUnit.SECONDS)
            .readTimeout(READ_TIMEOUT_SEC, TimeUnit.SECONDS)
            .writeTimeout(WRITE_TIMEOUT_SEC, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .apply {
                cacheRootDir?.let { dir ->
                    cache(Cache(File(dir, "maniflix_api_cache"), DISK_CACHE_BYTES))
                }
            }
            .build()
    }

    val sharedImageOkHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectionPool(sharedConnectionPool)
            .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .apply {
                cacheRootDir?.let { dir ->
                    cache(Cache(File(dir, "maniflix_image_cache"), DISK_CACHE_BYTES))
                }
            }
            .build()
    }

    private val speedtestClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectionPool(ConnectionPool(8, 2, TimeUnit.MINUTES))
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    suspend fun measureSpeedtestPingAndJitter(
        samples: Int = 4,
        includeWarmup: Boolean = true
    ): SpeedtestPingResult? = withContext(Dispatchers.IO) {
        fun probeUrl(targetUrl: String): List<Int> {
            if (includeWarmup) {
                runCatching {
                    val warmReq = Request.Builder()
                        .url(targetUrl)
                        .header("Cache-Control", "no-store")
                        .header("User-Agent", USER_AGENT)
                        .get()
                        .build()
                    speedtestClient.newCall(warmReq).execute().use { resp ->
                        resp.body?.source()?.readByteString()
                    }
                }
            }
            val list = ArrayList<Int>(samples.coerceAtLeast(1))
            repeat(samples.coerceAtLeast(1)) {
                runCatching {
                    val req = Request.Builder()
                        .url(targetUrl)
                        .header("Cache-Control", "no-store")
                        .header("User-Agent", USER_AGENT)
                        .get()
                        .build()
                    val t0 = System.nanoTime()
                    speedtestClient.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) {
                            resp.body?.source()?.readByteString()
                            val dtMs = ((System.nanoTime() - t0) / 1_000_000L).toInt().coerceAtLeast(1)
                            list.add(dtMs)
                        }
                    }
                }
            }
            return list
        }

        var pings = probeUrl(CF_PING_URL)
        if (pings.isEmpty()) {
            pings = probeUrl("${AppPreferences.BASE_URL}/api/net-probe?kb=1")
        }
        if (pings.isEmpty()) return@withContext null

        val avgPing = (pings.sum().toDouble() / pings.size).roundToInt().coerceAtLeast(1)
        val jitter = if (pings.size >= 2) {
            var diffSum = 0
            for (i in 1 until pings.size) {
                diffSum += abs(pings[i] - pings[i - 1])
            }
            diffSum / (pings.size - 1)
        } else {
            0
        }
        SpeedtestPingResult(pingMs = avgPing, jitterMs = jitter)
    }

    suspend fun measureSpeedtestDownloadMbps(
        streams: Int = 4,
        bytesPerStream: Long = 5_000_000L,
        fallbackKb: Int = 2048
    ): Double {
        val cfUrl = when (bytesPerStream) {
            5_000_000L -> CF_DOWN_5MB_URL
            1_000_000L -> CF_DOWN_1MB_URL
            else -> "https://speed.cloudflare.com/__down?bytes=$bytesPerStream"
        }
        val cfMbps = runParallelDownloadOkHttp(cfUrl, streams)
        if (cfMbps > 0.0) return cfMbps

        return runParallelDownloadOkHttp(
            "${AppPreferences.BASE_URL}/api/net-probe?kb=$fallbackKb",
            streams
        )
    }

    private suspend fun runParallelDownloadOkHttp(url: String, streams: Int): Double = coroutineScope {
        val count = streams.coerceAtLeast(1)
        val results = (0 until count).map {
            async(Dispatchers.IO) {
                runCatching {
                    val req = Request.Builder()
                        .url(url)
                        .header("Cache-Control", "no-store")
                        .header("User-Agent", USER_AGENT)
                        .get()
                        .build()
                    speedtestClient.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) return@runCatching null
                        val body = resp.body ?: return@runCatching null
                        val source = body.source()
                        val buffer = Buffer()
                        val tStart = System.nanoTime()
                        var totalBytes = 0L
                        while (true) {
                            val read = source.read(buffer, 65_536L)
                            if (read == -1L) break
                            totalBytes += read
                            buffer.clear()
                        }
                        val tEnd = System.nanoTime()
                        if (totalBytes <= 0L) null else Triple(tStart, tEnd, totalBytes)
                    }
                }.getOrNull()
            }
        }.awaitAll().filterNotNull()

        if (results.isEmpty()) return@coroutineScope 0.0
        val totalBytes = results.sumOf { it.third }
        if (totalBytes <= 0L) return@coroutineScope 0.0
        val minStart = results.minOf { it.first }
        val maxEnd = results.maxOf { it.second }
        val maxStreamNs = results.maxOf { it.second - it.first }
        val dtSec = max(0.005, max(maxEnd - minStart, maxStreamNs) / 1_000_000_000.0)
        (totalBytes * 8.0) / dtSec / 1_000_000.0
    }

    suspend fun measureSpeedtestUploadMbps(streams: Int = 2): Double {
        val cfMbps = runParallelUploadOkHttp(CF_UP_URL, payloadBytes = 1_000_000, streams = streams)
        if (cfMbps > 0.0) return cfMbps
        return runParallelUploadOkHttp(
            "${AppPreferences.BASE_URL}/api/net-up",
            payloadBytes = 512 * 1024,
            streams = streams
        )
    }

    private suspend fun runParallelUploadOkHttp(
        url: String,
        payloadBytes: Int,
        streams: Int
    ): Double = coroutineScope {
        val count = streams.coerceAtLeast(1)
        val payload = ByteArray(payloadBytes) { idx -> ((idx * 29) and 0xFF).toByte() }
        val mediaType = "application/octet-stream".toMediaType()
        val t0 = System.nanoTime()
        val uploadedList = (0 until count).map {
            async(Dispatchers.IO) {
                runCatching {
                    val req = Request.Builder()
                        .url(url)
                        .header("Cache-Control", "no-store")
                        .header("User-Agent", USER_AGENT)
                        .post(payload.toRequestBody(mediaType))
                        .build()
                    speedtestClient.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) return@runCatching 0L
                        resp.body?.source()?.readByteString()
                        payloadBytes.toLong()
                    }
                }.getOrDefault(0L)
            }
        }.awaitAll()
        val totalUploaded = uploadedList.sum()
        if (totalUploaded <= 0L) return@coroutineScope 0.0
        val dtSec = max(0.005, (System.nanoTime() - t0) / 1_000_000_000.0)
        (totalUploaded * 8.0) / dtSec / 1_000_000.0
    }

    fun isDirectApiStreamUrl(rawM3u8: String): Boolean {
        val trimmed = rawM3u8.trim()
        return trimmed.contains("/api/hls-master/") ||
            trimmed.contains("/api/ani-master/") ||
            trimmed.contains("/api/hls-src/") ||
            trimmed.contains("/api/clean-m3u8")
    }

    private fun hasQueryParam(url: String, key: String): Boolean {
        return Regex("([?&])${Regex.escape(key)}=").containsMatchIn(url)
    }

    fun cleanM3u8Url(rawM3u8: String, extraParams: Map<String, String> = emptyMap()): String {
        val trimmed = rawM3u8.trim()
        if (trimmed.isEmpty()) return ""
        val sub = URLEncoder.encode(AppPreferences.defaultSubtitleLang, "UTF-8")
        if (isDirectApiStreamUrl(trimmed)) {
            val base = if (trimmed.startsWith("/")) "${AppPreferences.BASE_URL}$trimmed" else trimmed
            val sb = StringBuilder(base)
            var sep = if (base.contains("?")) "&" else "?"
            if (!hasQueryParam(base, "sub")) {
                sb.append(sep).append("sub=").append(sub)
                sep = "&"
            }
            for ((k, v) in extraParams) {
                if (!hasQueryParam(base, k)) {
                    sb.append(sep).append(URLEncoder.encode(k, "UTF-8"))
                        .append("=").append(URLEncoder.encode(v, "UTF-8"))
                    sep = "&"
                }
            }
            return sb.toString()
        }
        val encoded = URLEncoder.encode(trimmed, "UTF-8")
        val sb = StringBuilder("${AppPreferences.BASE_URL}/api/clean-m3u8?url=$encoded&sub=$sub")
        for ((k, v) in extraParams) {
            sb.append("&").append(URLEncoder.encode(k, "UTF-8")).append("=").append(URLEncoder.encode(v, "UTF-8"))
        }
        return sb.toString()
    }

    suspend fun fetchBootstrapDiscover(
        token: String? = null,
        forceRefresh: Boolean = false
    ): DiscoverBootstrapResult {
        val cleanToken = token?.takeIf { it.isNotBlank() }
        val bootstrap = runCatching {
            val obj = requestJsonObject(
                pathAndQuery = "/api/bootstrap/discover",
                token = cleanToken,
                forceRefresh = forceRefresh
            )
            val hero = parseMovieList(obj.optJSONArray("heroMovies"))
            val series = parseMovieList(obj.optJSONArray("seriesMovies"))
            val single = parseMovieList(obj.optJSONArray("singleMovies"))
            val anime = parseMovieList(obj.optJSONArray("animeMovies"))
            if (hero.isEmpty() && series.isEmpty() && single.isEmpty() && anime.isEmpty()) {
                null
            } else {
                val user = obj.optJSONObject("user")?.let { parseUserInfo(it) }
                val history = obj.optJSONArray("history")?.let { parseHistoryList(it) }
                val favorites = obj.optJSONArray("favorites")?.let { parseFavoriteList(it) }
                DiscoverBootstrapResult(
                    heroMovies = hero,
                    seriesMovies = series,
                    singleMovies = single,
                    animeMovies = anime,
                    user = user,
                    history = history,
                    favorites = favorites,
                    fromBootstrapEndpoint = true
                )
            }
        }.getOrNull()

        if (bootstrap != null) {
            return bootstrap
        }

        // Clean fallback to 4 parallel calls if bootstrap endpoint is unavailable
        return coroutineScope {
            val latestJob = async { fetchMovies(1) }
            val seriesJob = async { runCatching { fetchCategory("phim-bo", 1) }.getOrDefault(emptyList()) }
            val singleJob = async { runCatching { fetchCategory("phim-le", 1) }.getOrDefault(emptyList()) }
            val animeJob = async { runCatching { fetchCategory("hoat-hinh", 1) }.getOrDefault(emptyList()) }

            DiscoverBootstrapResult(
                heroMovies = latestJob.await(),
                seriesMovies = seriesJob.await(),
                singleMovies = singleJob.await(),
                animeMovies = animeJob.await(),
                fromBootstrapEndpoint = false
            )
        }
    }

    suspend fun fetchRelated(slug: String): List<MovieItem> {
        val context = URLEncoder.encode(slug, "UTF-8")
        val obj = requestJsonObject("/api/recommendations?context=$context&limit=20")
        return parseMovieList(obj.optJSONArray("items"))
    }

    suspend fun fetchMovies(page: Int = 1): List<MovieItem> {
        val obj = requestJsonObject("/api/movies?page=$page")
        return parseMovieList(obj.optJSONArray("items"))
    }

    suspend fun fetchSecretGenres(query: String): List<Pair<String, String>> {
        val encoded = java.net.URLEncoder.encode(query, "UTF-8")
        val items = requestJsonObject("/api/secret/filters?kind=genre&q=$encoded").optJSONArray("items")
            ?: return emptyList()
        return (0 until items.length()).mapNotNull { index ->
            val item = items.optJSONObject(index) ?: return@mapNotNull null
            item.optString("slug") to item.optString("label")
        }
    }

    suspend fun fetchSecretMovies(page: Int, genre: String): Pair<List<MovieItem>, Int> {
        val obj = requestJsonObject("/api/secret/movies?filters=0&page=$page&genre=" + java.net.URLEncoder.encode(genre, "UTF-8"))
        val items = requireNotNull(obj.optJSONArray("items"))
        val totalPages = obj.optJSONObject("pagination")?.optInt("totalPages", 1) ?: 1
        return parseMovieList(items) to totalPages.coerceAtLeast(1)
    }

    private val LIST_CATEGORY_SLUGS = setOf(
        "phim-bo",
        "phim-le",
        "hoat-hinh",
        "tv-shows",
        "phim-chieu-rap",
        "phim-sap-chieu",
        "phim-thuyet-minh",
        "phim-long-tieng",
        "phim-vietsub",
        "phim-bo-dang-chieu",
        "phim-bo-hoan-thanh"
    )

    suspend fun fetchCategory(type: String, page: Int = 1): List<MovieItem> {
        val normalized = type.trim().lowercase()
        val encoded = encodeQuery(normalized)
        val path = when {
            normalized.startsWith("genre:") ->
                "/api/category?genre=${encodeQuery(normalized.removePrefix("genre:"))}&page=$page"
            normalized.startsWith("country:") ->
                "/api/category?country=${encodeQuery(normalized.removePrefix("country:"))}&page=$page"
            normalized.startsWith("year:") ->
                "/api/category?year=${encodeQuery(normalized.removePrefix("year:"))}&page=$page"
            normalized in LIST_CATEGORY_SLUGS ->
                "/api/category?type=$encoded&page=$page"
            else ->
                "/api/category?genre=$encoded&page=$page"
        }
        val obj = requestJsonObject(path)
        return parseMovieList(obj.optJSONArray("items"))
    }

    suspend fun searchMovies(query: String, page: Int = 1): List<MovieItem> {
        val encodedQuery = encodeQuery(query)
        val obj = requestJsonObject("/api/search?q=$encodedQuery&page=$page")
        return parseMovieList(obj.optJSONArray("items"))
    }

    suspend fun fetchMovieDetail(slug: String): MovieDetailResult {
        val encodedSlug = encodePathSegment(slug)
        val obj = requestJsonObject("/api/movie/$encodedSlug")
        val movieObj = obj.optJSONObject("movie")
        val movie = movieObj?.let { parseMovieDetail(it) }
        val episodes = parseEpisodeServers(obj.optJSONArray("episodes"))
        return MovieDetailResult(movie = movie, episodes = episodes)
    }

    suspend fun fetchUpcoming(forceRefresh: Boolean = false): UpcomingFeedResult {
        val obj = requestJsonObject("/api/upcoming", forceRefresh = forceRefresh)
        val countsObj = obj.optJSONObject("counts")
        val counts = UpcomingCounts(
            upcoming = parseFlexInt(countsObj?.opt("upcoming")),
            updating = parseFlexInt(countsObj?.opt("updating")),
            available = parseFlexInt(countsObj?.opt("available")),
            hidden = parseFlexInt(countsObj?.opt("hidden"))
        )
        return UpcomingFeedResult(
            ok = obj.optBoolean("ok", true),
            today = obj.optString("today", ""),
            updatedAt = parseFlexLong(obj.opt("updatedAt")),
            counts = counts,
            upcoming = parseUpcomingList(obj.optJSONArray("upcoming")),
            updating = parseUpcomingList(obj.optJSONArray("updating")),
            available = parseUpcomingList(obj.optJSONArray("available"))
        )
    }

    suspend fun fetchUpcomingDetail(id: String, forceRefresh: Boolean = false): UpcomingItem? {
        val obj = requestJsonObject(
            pathAndQuery = "/api/upcoming/detail?id=${encodeQuery(id)}",
            forceRefresh = forceRefresh
        )
        return obj.optJSONObject("item")?.let { parseUpcomingItem(it) }
    }

    suspend fun checkUpcomingReminders(items: List<UpcomingItem>): UpcomingReminderCheckResult {
        if (items.isEmpty()) {
            return UpcomingReminderCheckResult(ok = true)
        }
        val payloadArr = JSONArray()
        items.forEach { item ->
            payloadArr.put(
                JSONObject().apply {
                    put("id", item.id)
                    if (item.title.isNotBlank()) put("title", item.title)
                    if (item.originTitle.isNotBlank()) put("originTitle", item.originTitle)
                    if (item.releaseDate.isNotBlank()) put("releaseDate", item.releaseDate)
                }
            )
        }
        val body = JSONObject().put("items", payloadArr)
        val obj = requestJsonObject(
            pathAndQuery = "/api/upcoming/check-reminders",
            method = "POST",
            body = body
        )
        val statusesObj = obj.optJSONObject("statuses")
        val statusMap = LinkedHashMap<String, UpcomingReminderStatus>()
        if (statusesObj != null) {
            val keys = statusesObj.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                val s = statusesObj.optJSONObject(id) ?: continue
                val daysRaw = s.opt("daysUntil")
                val daysVal = if (daysRaw != null && daysRaw != JSONObject.NULL) {
                    daysRaw.toString().trim().toIntOrNull()
                } else {
                    null
                }
                statusMap[id] = UpcomingReminderStatus(
                    id = id,
                    lifecycle = s.optString("lifecycle", "upcoming"),
                    availableSlug = s.optString("availableSlug", "").trim(),
                    releaseDate = s.optString("releaseDate", "").trim(),
                    daysUntil = daysVal,
                    title = s.optString("title", "").trim(),
                    poster = s.optString("poster", "").trim()
                )
            }
        }
        return UpcomingReminderCheckResult(
            ok = obj.optBoolean("ok", true),
            today = obj.optString("today", ""),
            statuses = statusMap
        )
    }

    suspend fun fetchFranchise(slug: String, title: String = ""): List<FranchiseSeason> {
        val sb = StringBuilder("/api/franchise?slug=${encodeQuery(slug)}")
        if (title.isNotBlank()) {
            sb.append("&title=${encodeQuery(title)}")
        }
        val obj = requestJsonObject(sb.toString())
        val baseTitle = obj.optString("baseTitle", "")
        val baseTitleVi = obj.optString("baseTitleVi", "")
        val baseTitleEn = obj.optString("baseTitleEn", "")
        val baseTitleRomaji = obj.optString("baseTitleRomaji", "")
        val arr = obj.optJSONArray("seasons") ?: return emptyList()
        val result = ArrayList<FranchiseSeason>(arr.length())
        for (i in 0 until arr.length()) {
            val s = arr.optJSONObject(i) ?: continue
            val sSlug = s.optString("slug", "").trim()
            if (sSlug.isEmpty()) continue
            result.add(
                FranchiseSeason(
                    sortIndex = parseFlexInt(s.opt("sortIndex"), -1),
                    name = s.optString("name", ""),
                    nameVi = s.optString("nameVi", ""),
                    nameEn = s.optString("nameEn", ""),
                    fullTitle = s.optString("fullTitle", ""),
                    originName = s.optString("originName", ""),
                    slug = sSlug,
                    year = parseFlexInt(s.opt("year")),
                    seasonNumber = parseFlexInt(s.opt("seasonNumber")),
                    poster = s.optString("poster", ""),
                    quality = s.optString("quality", ""),
                    lang = s.optString("lang", ""),
                    isRecap = s.optBoolean("isRecap", false),
                    isLiveAction = s.optBoolean("isLiveAction", false),
                    episodeCurrent = s.optString("episodeCurrent", ""),
                    baseTitle = baseTitle,
                    baseTitleVi = baseTitleVi,
                    baseTitleEn = baseTitleEn,
                    baseTitleRomaji = baseTitleRomaji
                )
            )
        }
        return TitleLocalizer.sortFranchiseSeasons(result, baseTitle)
    }

    suspend fun fetchAdsMarkers(slug: String, ep: String, titleHint: String = ""): List<AdMarker> {
        val digitsOnly = ep.replace(Regex("[^0-9]"), "")
        val cleanEp = digitsOnly.toIntOrNull()?.toString() ?: ep.ifBlank { "1" }
        val path = StringBuilder("/api/ads/${encodePathSegment(slug)}/${encodePathSegment(cleanEp)}")
        if (titleHint.isNotBlank()) {
            path.append("?title=${encodeQuery(titleHint)}")
        }
        val obj = requestJsonObject(path.toString())
        val arr = obj.optJSONArray("markers") ?: return emptyList()
        val result = ArrayList<AdMarker>(arr.length())
        for (i in 0 until arr.length()) {
            val m = arr.optJSONObject(i) ?: continue
            val type = m.optString("type", "")
            val start = parseFlexDouble(m.opt("start"))
            val end = parseFlexDouble(m.opt("end"))
            val id = m.optString("id", "").ifBlank { "${type.ifBlank { "mark" }}-$start-$end" }
            result.add(
                AdMarker(
                    id = id,
                    type = type,
                    mode = m.optString("mode", ""),
                    start = start,
                    end = end,
                    openEnd = m.optBoolean("openEnd", false),
                    label = m.optString("label", ""),
                    source = m.optString("source", "")
                )
            )
        }
        return result
    }

    suspend fun login(username: String, password: String): AuthResult {
        val body = JSONObject().apply {
            put("username", username)
            put("password", password)
        }
        return executeAuthRequest("/api/auth/login", body)
    }

    suspend fun register(username: String, password: String, displayName: String): AuthResult {
        val body = JSONObject().apply {
            put("username", username)
            put("password", password)
            put("displayName", displayName)
        }
        return executeAuthRequest("/api/auth/register", body)
    }

    suspend fun fetchMe(token: String): UserInfo? {
        val obj = requestJsonObject("/api/auth/me", token = token)
        val user = obj.optJSONObject("user")?.let { parseUserInfo(it) } ?: return null
        if (user.themeConfig != null) return user
        val rootTheme = extractThemeConfigObject(obj)?.let { parseThemeConfig(it) }
        return if (rootTheme != null) user.copy(themeConfig = rootTheme) else user
    }

    suspend fun fetchHistory(token: String): List<HistoryEntry> {
        val obj = requestJsonObject("/api/user/history", token = token)
        return parseHistoryList(obj.optJSONArray("history"))
    }

    suspend fun saveHistory(
        token: String,
        slug: String,
        name: String,
        poster: String,
        episodeIndex: Int,
        episodeName: String,
        currentTime: Double,
        duration: Double
    ) {
        val body = JSONObject().apply {
            put("slug", slug)
            put("name", name)
            put("poster", poster)
            put("episodeIndex", episodeIndex)
            put("episodeName", episodeName)
            put("currentTime", currentTime)
            put("duration", duration)
        }
        runCatching {
            requestJsonObject("/api/user/history", method = "POST", body = body, token = token)
        }
    }

    suspend fun deleteHistory(token: String, slug: String) {
        val body = JSONObject().apply { put("slug", slug) }
        runCatching {
            requestJsonObject("/api/user/history/delete", method = "POST", body = body, token = token)
        }
    }

    suspend fun fetchFavorites(token: String): List<FavoriteEntry> {
        val obj = requestJsonObject("/api/user/favorites", token = token)
        return parseFavoriteList(obj.optJSONArray("favorites"))
    }

    suspend fun toggleFavorite(token: String, movie: MovieDetail): List<FavoriteEntry>? {
        val body = JSONObject().apply {
            put("slug", movie.slug)
            put("name", movie.name)
            put("poster", movie.posterUrl.ifBlank { movie.thumbUrl })
            put("year", movie.year)
            put("quality", movie.quality.ifBlank { "HD" })
            put("lang", movie.lang.ifBlank { "Vietsub" })
        }
        val obj = requestJsonObject("/api/user/favorites/toggle", method = "POST", body = body, token = token)
        val arr = obj.optJSONArray("favorites") ?: return null
        return parseFavoriteList(arr)
    }

    suspend fun toggleFavoriteItem(token: String, item: MovieItem): List<FavoriteEntry>? {
        val body = JSONObject().apply {
            put("slug", item.slug)
            put("name", item.name)
            put("poster", item.posterUrl.ifBlank { item.thumbUrl })
            put("year", item.year)
            put("quality", item.quality.ifBlank { "HD" })
            put("lang", item.lang.ifBlank { "Vietsub" })
        }
        val obj = requestJsonObject("/api/user/favorites/toggle", method = "POST", body = body, token = token)
        val arr = obj.optJSONArray("favorites") ?: return null
        return parseFavoriteList(arr)
    }

    suspend fun saveUserTheme(
        token: String,
        presetId: String,
        accentHex: String,
        accent2Hex: String,
        bgHex: String,
        surfaceHex: String
    ): UserThemeConfig? {
        val themeObj = JSONObject().apply {
            put("presetId", presetId)
            put("accent", accentHex)
            put("accent2", accent2Hex)
            put("bg", bgHex)
            put("surface", surfaceHex)
        }
        val body = JSONObject().apply {
            put("themeConfig", themeObj)
            put("presetId", presetId)
            put("accent", accentHex)
            put("accent2", accent2Hex)
            put("bg", bgHex)
            put("surface", surfaceHex)
        }
        val obj = requestJsonObject("/api/user/theme", method = "POST", body = body, token = token)
        return extractThemeConfigObject(obj)?.let { parseThemeConfig(it) }
            ?: obj.optJSONObject("user")?.let { extractThemeConfigObject(it) }?.let { parseThemeConfig(it) }
            ?: if (obj.has("presetId") || obj.has("accent") || obj.has("bg") || obj.has("surface")) {
                parseThemeConfig(obj)
            } else {
                null
            }
    }

    suspend fun fetchAndroidVersion(): AndroidVersionConfig {
        val obj = requestJsonObject("/api/android/version")
        // Update the installed package even if a mobile build is running on a TV.
        val tv = bond.maniakov.maniflix.BuildConfig.IS_TV_BUILD
        val variantsArr = if (tv) null else obj.optJSONArray("variants")
        val variants = ArrayList<AppVariantInfo>()
        if (variantsArr != null) {
            for (i in 0 until variantsArr.length()) {
                val v = variantsArr.optJSONObject(i) ?: continue
                variants.add(
                    AppVariantInfo(
                        key = v.optString("key", ""),
                        name = v.optString("name", ""),
                        arch = v.optString("arch", ""),
                        minSdk = parseFlexInt(v.opt("minSdk"), 24),
                        downloadUrl = v.optString("downloadUrl", "")
                    )
                )
            }
        }
        return AndroidVersionConfig(
            latestVersion = obj.optString("latestVersion", "1.0.0"),
            minRequiredVersion = obj.optString("minRequiredVersion", "1.0.0"),
            mode = obj.optString("mode", "soft"),
            forceUpdate = obj.optBoolean("forceUpdate", false),
            title = obj.optString("title", ""),
            releaseNotes = obj.optString("releaseNotes", ""),
            downloadUrl = if (tv) {
                obj.optString("androidTvDownloadUrl", "").takeIf {
                    it.substringBefore('?').endsWith("/ManiFlix-AndroidTV.apk") &&
                        it.startsWith("https://github.com/Maniakov132414/ManiFlix-Android/releases/") &&
                        obj.optString("androidTvAppId", bond.maniakov.maniflix.BuildConfig.APPLICATION_ID) == bond.maniakov.maniflix.BuildConfig.APPLICATION_ID
                } ?: UpdateManager.TV_APK
            } else obj.optString("downloadUrl", ""),
            releasePageUrl = obj.optString("releasePageUrl", ""),
            variants = variants
        )
    }

    fun extractErrorMessage(t: Throwable, fallback: String): String {
        if (t is ApiHttpException) {
            val parsed = runCatching {
                JSONObject(t.message).optString("error", "")
            }.getOrDefault("")
            if (parsed.isNotBlank()) return parsed
            return t.message.ifBlank { fallback }
        }
        return t.message?.takeIf { it.isNotBlank() } ?: fallback
    }

    suspend fun fetchMovieCommunity(slug: String, token: String? = null): MovieCommunityResult {
        val encodedSlug = encodePathSegment(slug)
        val obj = requestJsonObject(
            pathAndQuery = "/api/movie/$encodedSlug/community",
            token = token?.takeIf { it.isNotBlank() },
            forceRefresh = true
        )
        return MovieCommunityResult(
            likes = parseFlexInt(obj.opt("likes")),
            userLiked = obj.optBoolean("userLiked", false),
            comments = parseCommentList(obj.optJSONArray("comments"))
        )
    }

    suspend fun toggleMovieLike(slug: String, token: String? = null): MovieCommunityResult {
        val encodedSlug = encodePathSegment(slug)
        val obj = requestJsonObject(
            pathAndQuery = "/api/movie/$encodedSlug/like",
            method = "POST",
            body = JSONObject(),
            token = token?.takeIf { it.isNotBlank() }
        )
        return MovieCommunityResult(
            likes = parseFlexInt(obj.opt("likes")),
            userLiked = obj.optBoolean("userLiked", false)
        )
    }

    suspend fun postMovieComment(
        slug: String,
        text: String,
        authorName: String = "",
        token: String? = null
    ): List<MovieComment> {
        val encodedSlug = encodePathSegment(slug)
        val body = JSONObject().apply {
            put("text", text)
            if (authorName.isNotBlank()) {
                put("authorName", authorName)
            }
        }
        val obj = requestJsonObject(
            pathAndQuery = "/api/movie/$encodedSlug/comment",
            method = "POST",
            body = body,
            token = token?.takeIf { it.isNotBlank() }
        )
        return parseCommentList(obj.optJSONArray("comments"))
    }

    suspend fun fetchActiveAnnouncement(): ActiveAnnouncementResult {
        val obj = requestJsonObject(
            pathAndQuery = "/api/announcements/active",
            forceRefresh = true
        )
        val ann = obj.optJSONObject("announcement")?.let { parseAnnouncement(it) }
        val fundEnabled = obj.optBoolean("fundBannerEnabled", true)
        return ActiveAnnouncementResult(
            announcement = ann,
            fundBannerEnabled = fundEnabled
        )
    }

    suspend fun fetchAdminAnnouncements(token: String): Pair<List<AppAnnouncement>, Boolean> {
        val obj = requestJsonObject("/api/admin/announcements", token = token, forceRefresh = true)
        val arr = obj.optJSONArray("announcements")
        val list = ArrayList<AppAnnouncement>()
        if (arr != null) {
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { list.add(parseAnnouncement(it)) }
            }
        }
        val fundEnabled = obj.optBoolean("fundBannerEnabled", true)
        return list to fundEnabled
    }

    suspend fun createAdminAnnouncement(
        token: String,
        title: String,
        message: String,
        level: String,
        linkUrl: String = "",
        linkLabel: String = "",
        active: Boolean = true,
        deactivateOthers: Boolean = true
    ): AppAnnouncement? {
        val body = JSONObject().apply {
            put("title", title)
            put("message", message)
            put("level", level)
            if (linkUrl.isNotBlank()) put("linkUrl", linkUrl)
            if (linkLabel.isNotBlank()) put("linkLabel", linkLabel)
            put("active", active)
            put("deactivateOthers", deactivateOthers)
        }
        val obj = requestJsonObject("/api/admin/announcements", method = "POST", body = body, token = token)
        return obj.optJSONObject("announcement")?.let { parseAnnouncement(it) }
    }

    suspend fun toggleAdminAnnouncement(
        token: String,
        id: String,
        active: Boolean? = null
    ): AppAnnouncement? {
        val body = JSONObject().apply {
            put("id", id)
            if (active != null) put("active", active)
        }
        val obj = requestJsonObject("/api/admin/announcements/toggle", method = "POST", body = body, token = token)
        return obj.optJSONObject("announcement")?.let { parseAnnouncement(it) }
    }

    suspend fun deleteAdminAnnouncement(token: String, id: String) {
        requestJsonObject(
            pathAndQuery = "/api/admin/announcements/${encodePathSegment(id)}",
            method = "DELETE",
            token = token
        )
    }

    suspend fun fetchAdminUsers(token: String): List<AdminUserRecord> {
        val obj = requestJsonObject("/api/admin/users", token = token, forceRefresh = true)
        val arr = obj.optJSONArray("users") ?: return emptyList()
        val list = ArrayList<AdminUserRecord>(arr.length())
        for (i in 0 until arr.length()) {
            val u = arr.optJSONObject(i) ?: continue
            val uname = u.optString("username", "")
            val isSuper = u.optBoolean("isSuperAdmin", false) || uname.equals("maniakov", ignoreCase = true)
            list.add(
                AdminUserRecord(
                    username = uname,
                    displayName = u.optString("displayName", uname),
                    createdAt = parseFlexLong(u.opt("createdAt")),
                    isAdmin = isSuper || u.optBoolean("isAdmin", false),
                    isSuperAdmin = isSuper,
                    commentBanned = u.optBoolean("commentBanned", false),
                    banned = u.optBoolean("banned", false),
                    favoritesCount = parseFlexInt(u.opt("favoritesCount")),
                    historyCount = parseFlexInt(u.opt("historyCount"))
                )
            )
        }
        return list
    }

    suspend fun setAdminUserRole(token: String, username: String, isAdmin: Boolean) {
        val body = JSONObject().apply {
            put("username", username)
            put("isAdmin", isAdmin)
        }
        requestJsonObject("/api/admin/users/role", method = "POST", body = body, token = token)
    }

    suspend fun setAdminUserStatus(
        token: String,
        username: String,
        commentBanned: Boolean? = null,
        banned: Boolean? = null
    ) {
        val body = JSONObject().apply {
            put("username", username)
            if (commentBanned != null) put("commentBanned", commentBanned)
            if (banned != null) put("banned", banned)
        }
        requestJsonObject("/api/admin/users/status", method = "POST", body = body, token = token)
    }

    suspend fun fetchAdminComments(token: String): List<AdminCommentRecord> {
        val obj = requestJsonObject("/api/admin/comments", token = token, forceRefresh = true)
        val arr = obj.optJSONArray("comments") ?: return emptyList()
        val list = ArrayList<AdminCommentRecord>(arr.length())
        for (i in 0 until arr.length()) {
            val c = arr.optJSONObject(i) ?: continue
            list.add(
                AdminCommentRecord(
                    slug = c.optString("slug", ""),
                    id = c.optString("id", ""),
                    author = c.optString("author", "Khán giả"),
                    username = c.optString("username", "").takeIf { it.isNotBlank() && it != "null" },
                    isAdmin = c.optBoolean("isAdmin", false),
                    isMember = c.optBoolean("isMember", false),
                    text = c.optString("text", ""),
                    createdAt = parseFlexLong(c.opt("createdAt"))
                )
            )
        }
        return list
    }

    suspend fun deleteAdminComment(token: String, slug: String, id: String) {
        val body = JSONObject().apply {
            put("slug", slug)
            put("id", id)
        }
        requestJsonObject("/api/admin/comments", method = "DELETE", body = body, token = token)
    }

    suspend fun fetchAdminReports(token: String): List<AdminReportRecord> {
        val obj = requestJsonObject("/api/admin/reports", token = token, forceRefresh = true)
        val arr = obj.optJSONArray("reports") ?: return emptyList()
        val list = ArrayList<AdminReportRecord>(arr.length())
        for (i in 0 until arr.length()) {
            val r = arr.optJSONObject(i) ?: continue
            list.add(
                AdminReportRecord(
                    id = r.optString("id", ""),
                    slug = r.optString("slug", ""),
                    ep = parseFlexString(r.opt("ep")).ifBlank { "1" },
                    type = r.optString("type", "ad"),
                    mode = r.optString("mode", ""),
                    start = parseFlexDouble(r.opt("start")),
                    end = parseFlexDouble(r.opt("end")),
                    label = r.optString("label", ""),
                    reportType = r.optString("reportType", "new_ad"),
                    markerId = r.optString("markerId", ""),
                    oldStart = if (r.has("oldStart") && !r.isNull("oldStart")) parseFlexDouble(r.opt("oldStart")) else null,
                    oldEnd = if (r.has("oldEnd") && !r.isNull("oldEnd")) parseFlexDouble(r.opt("oldEnd")) else null,
                    timestamp = parseFlexLong(r.opt("timestamp"))
                )
            )
        }
        return list
    }

    suspend fun handleAdminReportAction(
        token: String,
        id: String,
        action: String,
        overrideType: String? = null,
        overrideMode: String? = null
    ) {
        val body = JSONObject().apply {
            put("id", id)
            put("action", action)
            if (!overrideType.isNullOrBlank()) put("overrideType", overrideType)
            if (!overrideMode.isNullOrBlank()) put("overrideMode", overrideMode)
        }
        requestJsonObject("/api/admin/reports/action", method = "POST", body = body, token = token)
    }

    suspend fun fetchAdminMarkers(token: String): List<AdminMarkerRecord> {
        val obj = requestJsonObject("/api/admin/markers", token = token, forceRefresh = true)
        val arr = obj.optJSONArray("markers") ?: return emptyList()
        val list = ArrayList<AdminMarkerRecord>(arr.length())
        for (i in 0 until arr.length()) {
            val m = arr.optJSONObject(i) ?: continue
            list.add(
                AdminMarkerRecord(
                    id = m.optString("id", ""),
                    slug = m.optString("slug", ""),
                    ep = parseFlexString(m.opt("ep")).ifBlank { "1" },
                    type = m.optString("type", "ad"),
                    mode = m.optString("mode", "cut"),
                    start = parseFlexDouble(m.opt("start")),
                    end = parseFlexDouble(m.opt("end")),
                    label = m.optString("label", "")
                )
            )
        }
        return list
    }

    suspend fun saveAdminMarker(
        token: String,
        slug: String,
        ep: String,
        type: String,
        mode: String,
        start: Double,
        end: Double,
        label: String
    ): AdminMarkerRecord? {
        val body = JSONObject().apply {
            put("slug", slug)
            put("ep", ep)
            put("type", type)
            put("mode", mode)
            put("start", start)
            put("end", end)
            put("label", label)
        }
        val obj = requestJsonObject("/api/admin/markers", method = "POST", body = body, token = token)
        val m = obj.optJSONObject("marker") ?: return null
        return AdminMarkerRecord(
            id = m.optString("id", ""),
            slug = slug,
            ep = ep,
            type = m.optString("type", type),
            mode = m.optString("mode", mode),
            start = parseFlexDouble(m.opt("start"), start),
            end = parseFlexDouble(m.opt("end"), end),
            label = m.optString("label", label)
        )
    }

    suspend fun deleteAdminMarker(
        token: String,
        slug: String,
        ep: String = "",
        id: String = "",
        start: Double? = null
    ) {
        val body = JSONObject().apply {
            put("slug", slug)
            if (ep.isNotBlank()) put("ep", ep)
            if (id.isNotBlank()) put("id", id)
            if (start != null) put("start", start)
        }
        requestJsonObject("/api/admin/markers", method = "DELETE", body = body, token = token)
    }

    suspend fun fetchAdminSystem(token: String): AdminSystemStats {
        val obj = requestJsonObject("/api/admin/system", token = token, forceRefresh = true)
        return AdminSystemStats(
            uptimeSec = parseFlexLong(obj.opt("uptimeSec")),
            rssMb = parseFlexDouble(obj.opt("rssMb")),
            usersCount = parseFlexInt(obj.opt("usersCount")),
            commentsCount = parseFlexInt(obj.opt("commentsCount")),
            reportsCount = parseFlexInt(obj.opt("reportsCount")),
            fundBannerEnabled = obj.optBoolean("fundBannerEnabled", true)
        )
    }

    suspend fun clearAdminCache(token: String) {
        requestJsonObject("/api/admin/cache/clear", method = "POST", body = JSONObject(), token = token)
        synchronized(jsonMemoryCache) { jsonMemoryCache.evictAll() }
    }

    suspend fun setFundBannerEnabled(token: String, enabled: Boolean): Boolean {
        val body = JSONObject().apply { put("enabled", enabled) }
        val obj = requestJsonObject("/api/admin/fund-banner", method = "POST", body = body, token = token)
        return obj.optBoolean("fundBannerEnabled", enabled)
    }

    private suspend fun executeAuthRequest(path: String, body: JSONObject): AuthResult {
        return try {
            val obj = requestJsonObject(path, method = "POST", body = body)
            val token = obj.optString("token", "")
            val user = obj.optJSONObject("user")?.let { parseUserInfo(it) }
            val error = obj.optString("error", "")
            val success = obj.optBoolean("success", token.isNotBlank())
            AuthResult(
                success = success && token.isNotBlank(),
                token = token,
                user = user,
                error = error
            )
        } catch (e: ApiHttpException) {
            val msg = runCatching {
                JSONObject(e.message).optString("error", e.message)
            }.getOrDefault(e.message)
            AuthResult(success = false, error = msg.ifBlank { "Lỗi HTTP ${e.statusCode}" })
        } catch (e: Exception) {
            AuthResult(success = false, error = e.message ?: "Lỗi kết nối máy chủ")
        }
    }

    private fun cacheTtlMsForPath(pathAndQuery: String, hasToken: Boolean): Long {
        if (hasToken && !pathAndQuery.startsWith("/api/bootstrap/discover")) return 0L
        if (pathAndQuery.endsWith("/community") ||
            pathAndQuery.startsWith("/api/announcements") ||
            pathAndQuery.startsWith("/api/admin/")
        ) return 0L
        return when {
            pathAndQuery.startsWith("/api/bootstrap/discover") -> if (hasToken) 20_000L else 60_000L
            pathAndQuery.startsWith("/api/movie/") -> 180_000L
            pathAndQuery.startsWith("/api/franchise") -> 180_000L
            pathAndQuery.startsWith("/api/ads/") -> 180_000L
            pathAndQuery.startsWith("/api/movies") -> 60_000L
            pathAndQuery.startsWith("/api/category") -> 60_000L
            pathAndQuery.startsWith("/api/search") -> 60_000L
            pathAndQuery.startsWith("/api/upcoming") -> 120_000L
            else -> 0L
        }
    }

    private suspend fun requestJsonObject(
        pathAndQuery: String,
        method: String = "GET",
        body: JSONObject? = null,
        token: String? = null,
        forceRefresh: Boolean = false
    ): JSONObject {
        val isGet = method.equals("GET", ignoreCase = true) && body == null
        val cleanToken = token?.takeIf { it.isNotBlank() }
        val ttlMs = if (isGet) cacheTtlMsForPath(pathAndQuery, cleanToken != null) else 0L
        val cacheKey = if (cleanToken != null) "$pathAndQuery|tok=${cleanToken.hashCode()}" else pathAndQuery

        if (isGet && ttlMs > 0L && !forceRefresh) {
            val cached = synchronized(jsonMemoryCache) { jsonMemoryCache.get(cacheKey) }
            if (cached != null && System.currentTimeMillis() < cached.expiresAtMs) {
                return if (cached.body.isBlank()) JSONObject() else JSONObject(cached.body)
            }
        }

        if (isGet) {
            val existing = inflightGets[cacheKey]
            if (existing != null) {
                val text = existing.await()
                return if (text.isBlank()) JSONObject() else JSONObject(text)
            }

            val deferred = CompletableDeferred<String>()
            val raced = inflightGets.putIfAbsent(cacheKey, deferred)
            if (raced != null) {
                val text = raced.await()
                return if (text.isBlank()) JSONObject() else JSONObject(text)
            }

            apiScope.launch {
                try {
                    val text = executeOkHttpRequest(pathAndQuery, method, body, cleanToken, forceRefresh)
                    if (ttlMs > 0L) {
                        synchronized(jsonMemoryCache) {
                            jsonMemoryCache.put(
                                cacheKey,
                                CachedJsonEntry(text, System.currentTimeMillis() + ttlMs)
                            )
                        }
                    }
                    deferred.complete(text)
                } catch (t: Throwable) {
                    deferred.completeExceptionally(t)
                } finally {
                    inflightGets.remove(cacheKey, deferred)
                }
            }

            val text = deferred.await()
            return if (text.isBlank()) JSONObject() else JSONObject(text)
        }

        val text = withContext(Dispatchers.IO) {
            executeOkHttpRequest(pathAndQuery, method, body, cleanToken, forceRefresh = true)
        }
        return if (text.isBlank()) JSONObject() else JSONObject(text)
    }

    private fun executeOkHttpRequest(
        pathAndQuery: String,
        method: String,
        body: JSONObject?,
        token: String?,
        forceRefresh: Boolean
    ): String {
        val url = "${AppPreferences.BASE_URL}$pathAndQuery"
        val reqBuilder = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", USER_AGENT)
        if (!token.isNullOrBlank()) {
            reqBuilder.header("Authorization", "Bearer $token")
        }
        if (forceRefresh) {
            reqBuilder.header("Cache-Control", "no-cache")
        }
        if (body != null) {
            val reqBody = body.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
            reqBuilder.method(method, reqBody)
        } else if (method.equals("POST", ignoreCase = true) ||
            method.equals("PUT", ignoreCase = true) ||
            method.equals("PATCH", ignoreCase = true)
        ) {
            reqBuilder.method(method, ByteArray(0).toRequestBody(null))
        } else {
            reqBuilder.method(method, null)
        }
        apiClient.newCall(reqBuilder.build()).execute().use { resp ->
            val code = resp.code
            val text = resp.body?.string().orEmpty()
            if (code !in 200..299) {
                throw ApiHttpException(code, text.ifBlank { "HTTP $code" })
            }
            return text
        }
    }

    internal fun parseMovieList(arr: JSONArray?): List<MovieItem> {
        if (arr == null) return emptyList()
        val list = ArrayList<MovieItem>(arr.length())
        for (i in 0 until arr.length()) {
            val m = arr.optJSONObject(i) ?: continue
            val slug = m.optString("slug", "").trim()
            if (slug.isEmpty()) continue
            list.add(
                MovieItem(
                    id = m.optString("_id", "").ifBlank { slug },
                    name = m.optString("name", slug),
                    slug = slug,
                    originName = m.optString("origin_name", ""),
                    posterUrl = m.optString("poster_url", ""),
                    thumbUrl = m.optString("thumb_url", ""),
                    year = parseFlexInt(m.opt("year")),
                    type = m.optString("type", ""),
                    quality = m.optString("quality", ""),
                    lang = m.optString("lang", ""),
                    subLangs = parseStringList(m.opt("sub_langs")),
                    viName = m.optString("vi_name", ""),
                    enName = m.optString("en_name", ""),
                    romajiName = m.optString("romaji_name", ""),
                    episodeCurrent = m.optString("episode_current", ""),
                    time = m.optString("time", ""),
                    category = parseTagList(m.optJSONArray("category")),
                    country = parseTagList(m.optJSONArray("country"))
                )
            )
        }
        return list
    }

    internal fun parseUpcomingList(arr: JSONArray?): List<UpcomingItem> {
        if (arr == null) return emptyList()
        val list = ArrayList<UpcomingItem>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            parseUpcomingItem(obj)?.let { list.add(it) }
        }
        return list
    }

    internal fun parseUpcomingItem(o: JSONObject): UpcomingItem? {
        val id = o.optString("id", "").trim()
        if (id.isEmpty()) return null
        val daysRaw = o.opt("daysUntil")
        val daysVal = if (daysRaw != null && daysRaw != JSONObject.NULL) {
            daysRaw.toString().trim().toIntOrNull()
        } else {
            null
        }
        return UpcomingItem(
            id = id,
            title = o.optString("title", "").trim(),
            originTitle = o.optString("originTitle", "").trim(),
            enTitle = o.optString("enTitle", "").trim(),
            category = o.optString("category", "movie").trim().lowercase().ifBlank { "movie" },
            releaseDate = o.optString("releaseDate", "").trim(),
            poster = o.optString("poster", "").trim(),
            backdrop = o.optString("backdrop", "").trim(),
            overview = o.optString("overview", "").trim(),
            genres = parseStringList(o.opt("genres")),
            trailerKey = o.optString("trailerKey", "").trim(),
            trailerUrl = o.optString("trailerUrl", "").trim(),
            pinned = o.optBoolean("pinned", false),
            daysUntil = daysVal,
            hypeScore = parseFlexInt(o.opt("hypeScore")),
            lifecycle = o.optString("lifecycle", "upcoming").trim().lowercase().ifBlank { "upcoming" },
            availableSlug = o.optString("availableSlug", "").trim()
        )
    }

    private fun parseMovieDetail(m: JSONObject): MovieDetail {
        val slug = m.optString("slug", "")
        return MovieDetail(
            id = m.optString("_id", "").ifBlank { slug },
            name = m.optString("name", slug),
            slug = slug,
            originName = m.optString("origin_name", ""),
            content = m.optString("content", ""),
            type = m.optString("type", ""),
            status = m.optString("status", ""),
            posterUrl = m.optString("poster_url", ""),
            thumbUrl = m.optString("thumb_url", ""),
            trailerUrl = m.optString("trailer_url", ""),
            time = m.optString("time", ""),
            episodeCurrent = m.optString("episode_current", ""),
            episodeTotal = parseFlexString(m.opt("episode_total")),
            quality = m.optString("quality", ""),
            lang = m.optString("lang", ""),
            subLangs = parseStringList(m.opt("sub_langs")),
            viName = m.optString("vi_name", ""),
            enName = m.optString("en_name", ""),
            romajiName = m.optString("romaji_name", ""),
            year = parseFlexInt(m.opt("year")),
            actor = parseStringList(m.opt("actor")),
            director = parseStringList(m.opt("director")),
            category = parseTagList(m.optJSONArray("category")),
            country = parseTagList(m.optJSONArray("country"))
        )
    }

    private fun parseEpisodeServers(arr: JSONArray?): List<EpisodeServer> {
        if (arr == null) return emptyList()
        val servers = ArrayList<EpisodeServer>(arr.length())
        for (i in 0 until arr.length()) {
            val s = arr.optJSONObject(i) ?: continue
            val dataArr = s.optJSONArray("server_data")
            val episodes = ArrayList<EpisodeItem>()
            if (dataArr != null) {
                for (j in 0 until dataArr.length()) {
                    val ep = dataArr.optJSONObject(j) ?: continue
                    episodes.add(
                        EpisodeItem(
                            name = ep.optString("name", ""),
                            slug = ep.optString("slug", ""),
                            filename = ep.optString("filename", ""),
                            linkEmbed = ep.optString("link_embed", ""),
                            linkM3u8 = ep.optString("link_m3u8", "")
                        )
                    )
                }
            }
            servers.add(
                EpisodeServer(
                    serverName = s.optString("server_name", "Server ${i + 1}"),
                    isAi = s.optBoolean("is_ai", false),
                    serverData = episodes
                )
            )
        }
        return servers
    }

    private fun parseTagList(arr: JSONArray?): List<MovieTag> {
        if (arr == null) return emptyList()
        val list = ArrayList<MovieTag>(arr.length())
        for (i in 0 until arr.length()) {
            val t = arr.optJSONObject(i) ?: continue
            val slug = t.optString("slug", "")
            val name = t.optString("name", "")
            val id = parseFlexString(t.opt("id")).ifBlank { slug.ifBlank { name } }
            list.add(MovieTag(id = id, name = name, slug = slug))
        }
        return list
    }

    private fun parseStringList(raw: Any?): List<String> {
        return when (raw) {
            is JSONArray -> buildList {
                for (i in 0 until raw.length()) {
                    val v = raw.optString(i, "").trim()
                    if (v.isNotEmpty() && v != "null") add(v)
                }
            }
            is String -> raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            else -> emptyList()
        }
    }

    private fun parseUserInfo(u: JSONObject): UserInfo {
        val username = u.optString("username", "")
        val isSuper = u.optBoolean("isSuperAdmin", false) || username.equals("maniakov", ignoreCase = true)
        val isAdm = isSuper || u.optBoolean("isAdmin", false)
        return UserInfo(
            username = username,
            displayName = u.optString("displayName", ""),
            favoritesCount = parseFlexInt(u.opt("favoritesCount")),
            historyCount = parseFlexInt(u.opt("historyCount")),
            themeConfig = extractThemeConfigObject(u)?.let { parseThemeConfig(it) },
            isAdmin = isAdm,
            isSuperAdmin = isSuper,
            commentBanned = u.optBoolean("commentBanned", false)
        )
    }

    private fun parseCommentList(arr: JSONArray?): List<MovieComment> {
        if (arr == null) return emptyList()
        val list = ArrayList<MovieComment>(arr.length())
        for (i in 0 until arr.length()) {
            val c = arr.optJSONObject(i) ?: continue
            list.add(
                MovieComment(
                    id = c.optString("id", ""),
                    author = c.optString("author", "Khán giả vô danh"),
                    username = c.optString("username", "").takeIf { it.isNotBlank() && it != "null" },
                    isAdmin = c.optBoolean("isAdmin", false),
                    isMember = c.optBoolean("isMember", false),
                    text = c.optString("text", ""),
                    createdAt = parseFlexLong(c.opt("createdAt"))
                )
            )
        }
        return list
    }

    private fun parseAnnouncement(a: JSONObject): AppAnnouncement {
        return AppAnnouncement(
            id = a.optString("id", ""),
            title = a.optString("title", ""),
            message = a.optString("message", ""),
            level = a.optString("level", "info"),
            active = a.optBoolean("active", true),
            linkUrl = a.optString("linkUrl", ""),
            linkLabel = a.optString("linkLabel", ""),
            createdAt = parseFlexLong(a.opt("createdAt")),
            createdBy = a.optString("createdBy", "")
        )
    }

    private fun extractThemeConfigObject(container: JSONObject): JSONObject? {
        container.optJSONObject("themeConfig")?.let { return it }
        val rawStr = container.opt("themeConfig") as? String
        if (!rawStr.isNullOrBlank()) {
            runCatching { JSONObject(rawStr) }.getOrNull()?.let { return it }
        }
        container.optJSONObject("theme")?.let { return it }
        return null
    }

    private fun parseThemeConfig(t: JSONObject): UserThemeConfig {
        val accent = t.optString("accent", "").ifBlank { t.optString("accentHex", "") }
        val accent2 = t.optString("accent2", "").ifBlank { accent }
        val bg = t.optString("bg", "").ifBlank { t.optString("bgHex", "") }
        val surface = t.optString("surface", "").ifBlank { t.optString("surfaceHex", "") }
        return UserThemeConfig(
            presetId = t.optString("presetId", ""),
            accent = accent,
            accent2 = accent2,
            bg = bg,
            surface = surface
        )
    }

    private fun parseHistoryList(arr: JSONArray?): List<HistoryEntry> {
        if (arr == null) return emptyList()
        val list = ArrayList<HistoryEntry>(arr.length())
        for (i in 0 until arr.length()) {
            val h = arr.optJSONObject(i) ?: continue
            val slug = h.optString("slug", "").trim()
            if (slug.isEmpty()) continue
            list.add(
                HistoryEntry(
                    slug = slug,
                    name = h.optString("name", slug),
                    poster = h.optString("poster", ""),
                    episodeIndex = parseFlexInt(h.opt("episodeIndex")),
                    episodeName = h.optString("episodeName", ""),
                    currentTime = parseFlexDouble(h.opt("currentTime")),
                    duration = parseFlexDouble(h.opt("duration")),
                    updatedAt = parseFlexLong(h.opt("updatedAt"))
                )
            )
        }
        return list
    }

    private fun parseFavoriteList(arr: JSONArray?): List<FavoriteEntry> {
        if (arr == null) return emptyList()
        val list = ArrayList<FavoriteEntry>(arr.length())
        for (i in 0 until arr.length()) {
            val f = arr.optJSONObject(i) ?: continue
            val slug = f.optString("slug", "").trim()
            if (slug.isEmpty()) continue
            list.add(
                FavoriteEntry(
                    slug = slug,
                    name = f.optString("name", slug),
                    poster = f.optString("poster", ""),
                    year = parseFlexInt(f.opt("year")),
                    quality = f.optString("quality", ""),
                    lang = f.optString("lang", ""),
                    addedAt = parseFlexLong(f.opt("addedAt"))
                )
            )
        }
        return list
    }

    private fun parseFlexString(raw: Any?): String {
        return when (raw) {
            null, JSONObject.NULL -> ""
            is String -> raw
            is Number -> raw.toString()
            else -> raw.toString()
        }
    }

    private fun parseFlexInt(raw: Any?, fallback: Int = 0): Int {
        return when (raw) {
            is Number -> raw.toInt()
            is String -> raw.trim().toIntOrNull() ?: fallback
            else -> fallback
        }
    }

    private fun parseFlexLong(raw: Any?, fallback: Long = 0L): Long {
        return when (raw) {
            is Number -> raw.toLong()
            is String -> raw.trim().toLongOrNull() ?: fallback
            else -> fallback
        }
    }

    private fun parseFlexDouble(raw: Any?, fallback: Double = 0.0): Double {
        return when (raw) {
            is Number -> raw.toDouble()
            is String -> raw.trim().toDoubleOrNull() ?: fallback
            else -> fallback
        }
    }

    private fun encodeQuery(value: String): String =
        URLEncoder.encode(value, "UTF-8")

    private fun encodePathSegment(segment: String): String =
        URLEncoder.encode(segment, "UTF-8").replace("+", "%20")
}
