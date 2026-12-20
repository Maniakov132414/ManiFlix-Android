package bond.maniakov.maniflix.data

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.mutableStateListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.util.UUID
import java.util.concurrent.TimeUnit

data class BuiltinFontPreset(
    val key: String,
    val label: String
)

data class CustomFontEntry(
    val id: String,
    val name: String,
    val fileName: String,
    val sourceType: String
)

object CustomFontManager {
    private const val PREFS_NAME = "maniflix_custom_fonts"
    private const val KEY_FONTS_JSON = "fonts.list"
    private const val DIR_NAME = "custom_fonts"
    private const val MAX_FONT_BYTES = 25L * 1024L * 1024L

    val BUILTIN_FONTS: List<BuiltinFontPreset> = listOf(
        BuiltinFontPreset("", "Mặc định"),
        BuiltinFontPreset("sans-serif", "Sans-Serif"),
        BuiltinFontPreset("serif", "Serif"),
        BuiltinFontPreset("monospace", "Monospace"),
        BuiltinFontPreset("sans-serif-condensed", "Condensed"),
        BuiltinFontPreset("casual", "Casual")
    )

    private val BUILTIN_KEYS: Set<String> = BUILTIN_FONTS.map { it.key }.toSet()

    val customFonts = mutableStateListOf<CustomFontEntry>()

    private var appContext: Context? = null
    private var prefs: SharedPreferences? = null

    private val fontDownloadClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    fun init(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        fontsDir(ctx)
        loadSavedFonts(ctx)
    }

    private fun ensureContext(context: Context?): Context {
        val ctx = (context ?: appContext)?.applicationContext
            ?: error("CustomFontManager chưa được khởi tạo")
        if (appContext == null) {
            init(ctx)
        }
        return ctx
    }

    private fun fontsDir(context: Context): File {
        val dir = File(context.filesDir, DIR_NAME)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    private fun loadSavedFonts(context: Context) {
        val sp = prefs ?: return
        val raw = sp.getString(KEY_FONTS_JSON, null).orEmpty()
        val loaded = mutableListOf<CustomFontEntry>()
        if (raw.isNotBlank()) {
            runCatching {
                val arr = JSONArray(raw)
                val dir = fontsDir(context)
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id", "").trim()
                    val name = obj.optString("name", "").trim()
                    val fileName = obj.optString("fileName", "").trim()
                    val sourceType = obj.optString("sourceType", "file").trim()
                    if (id.isEmpty() || fileName.isEmpty()) continue
                    val file = File(dir, fileName)
                    if (file.exists() && file.length() > 64L) {
                        loaded.add(
                            CustomFontEntry(
                                id = id,
                                name = name.ifBlank { "Font tuỳ chỉnh" },
                                fileName = fileName,
                                sourceType = sourceType
                            )
                        )
                    }
                }
            }
        }
        customFonts.clear()
        customFonts.addAll(loaded)
        if (AppPreferences.subtitleFontKey.isNotEmpty() &&
            AppPreferences.subtitleFontKey !in BUILTIN_KEYS &&
            customFonts.none { it.id == AppPreferences.subtitleFontKey }
        ) {
            AppPreferences.subtitleFontKey = ""
        }
    }

    private fun persistFonts() {
        val arr = JSONArray()
        for (entry in customFonts) {
            arr.put(
                JSONObject().apply {
                    put("id", entry.id)
                    put("name", entry.name)
                    put("fileName", entry.fileName)
                    put("sourceType", entry.sourceType)
                }
            )
        }
        prefs?.edit()?.putString(KEY_FONTS_JSON, arr.toString())?.apply()
    }

    fun resolveAndroidTypeface(context: Context, fontKey: String, bold: Boolean): Typeface {
        val ctx = ensureContext(context)
        val style = if (bold) Typeface.BOLD else Typeface.NORMAL
        if (fontKey.isBlank()) {
            return if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        }
        if (fontKey in BUILTIN_KEYS) {
            return runCatching { Typeface.create(fontKey, style) }
                .getOrDefault(if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT)
        }
        val entry = customFonts.firstOrNull { it.id == fontKey }
        if (entry != null) {
            val file = File(fontsDir(ctx), entry.fileName)
            if (file.exists()) {
                val loaded = runCatching { Typeface.createFromFile(file) }.getOrNull()
                if (loaded != null) {
                    return if (bold) {
                        runCatching { Typeface.create(loaded, Typeface.BOLD) }.getOrDefault(loaded)
                    } else {
                        loaded
                    }
                }
            }
        }
        return if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    }

    suspend fun importFromUrl(context: Context, rawUrl: String): Result<CustomFontEntry> =
        withContext(Dispatchers.IO) {
            val ctx = ensureContext(context)
            val trimmed = rawUrl.trim()
            if (!trimmed.startsWith("http://", ignoreCase = true) &&
                !trimmed.startsWith("https://", ignoreCase = true)
            ) {
                return@withContext Result.failure(
                    IllegalArgumentException("Liên kết phải bắt đầu bằng http:// hoặc https://")
                )
            }

            val proxyUrl = "${AppPreferences.BASE_URL}/api/font-proxy?mode=binary&url=${
                URLEncoder.encode(trimmed, "UTF-8")
            }"

            val dir = fontsDir(ctx)
            val tempFile = File(dir, "tmp_${UUID.randomUUID()}.font")
            try {
                val req = Request.Builder()
                    .url(proxyUrl)
                    .header("User-Agent", "ManiFlix-Android/3.5.0-beta.1")
                    .get()
                    .build()

                var suggestedName = extractNameFromUrl(trimmed)
                fontDownloadClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        return@withContext Result.failure(
                            IllegalStateException("Không tải được font từ liên kết (HTTP ${resp.code})")
                        )
                    }
                    extractFileNameFromDisposition(resp.header("Content-Disposition"))?.let {
                        if (it.isNotBlank()) suggestedName = it
                    }
                    val body = resp.body ?: return@withContext Result.failure(
                        IllegalStateException("Máy chủ không trả về dữ liệu font")
                    )
                    val contentLength = body.contentLength()
                    if (contentLength > MAX_FONT_BYTES) {
                        return@withContext Result.failure(
                            IllegalArgumentException("Tệp font vượt quá giới hạn 25 MB")
                        )
                    }
                    body.byteStream().use { input ->
                        tempFile.outputStream().use { output ->
                            val buffer = ByteArray(16 * 1024)
                            var total = 0L
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                total += read
                                if (total > MAX_FONT_BYTES) {
                                    return@withContext Result.failure(
                                        IllegalArgumentException("Tệp font vượt quá giới hạn 25 MB")
                                    )
                                }
                                output.write(buffer, 0, read)
                            }
                        }
                    }
                }

                val validatedExt = validateFontFile(tempFile)
                    .getOrElse { err ->
                        return@withContext Result.failure(err)
                    }

                val id = "custom:${UUID.randomUUID().toString().take(8)}"
                val finalFileName = "${id.replace(':', '_')}.$validatedExt"
                val finalFile = File(dir, finalFileName)
                if (!tempFile.renameTo(finalFile)) {
                    tempFile.copyTo(finalFile, overwrite = true)
                    tempFile.delete()
                }

                val cleanName = cleanDisplayName(suggestedName, "Font URL")
                val entry = CustomFontEntry(
                    id = id,
                    name = cleanName,
                    fileName = finalFileName,
                    sourceType = "url"
                )
                withContext(Dispatchers.Main) {
                    customFonts.add(entry)
                    persistFonts()
                    AppPreferences.subtitleFontKey = entry.id
                }
                Result.success(entry)
            } catch (e: Exception) {
                Result.failure(
                    IllegalStateException(
                        e.message?.takeIf { it.isNotBlank() }
                            ?: "Không thể tải font từ liên kết này"
                    )
                )
            } finally {
                if (tempFile.exists()) {
                    runCatching { tempFile.delete() }
                }
            }
        }

    suspend fun importFromUri(context: Context, uri: Uri): Result<CustomFontEntry> =
        withContext(Dispatchers.IO) {
            val ctx = ensureContext(context)
            val displayName = queryDisplayName(ctx, uri)
            val rawExt = displayName.substringAfterLast('.', "").lowercase()
            if (rawExt.isNotBlank() && rawExt !in setOf("ttf", "otf", "ttc")) {
                return@withContext Result.failure(
                    IllegalArgumentException(
                        "Định dạng .$rawExt không được hỗ trợ. Vui lòng chọn tệp .ttf, .otf hoặc .ttc."
                    )
                )
            }

            val dir = fontsDir(ctx)
            val tempFile = File(dir, "tmp_${UUID.randomUUID()}.font")
            try {
                val input = ctx.contentResolver.openInputStream(uri)
                    ?: return@withContext Result.failure(
                        IllegalStateException("Không thể đọc tệp đã chọn")
                    )
                input.use { stream ->
                    tempFile.outputStream().use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var total = 0L
                        while (true) {
                            val read = stream.read(buffer)
                            if (read == -1) break
                            total += read
                            if (total > MAX_FONT_BYTES) {
                                return@withContext Result.failure(
                                    IllegalArgumentException("Tệp font vượt quá giới hạn 25 MB")
                                )
                            }
                            output.write(buffer, 0, read)
                        }
                    }
                }

                val validatedExt = validateFontFile(tempFile)
                    .getOrElse { err ->
                        return@withContext Result.failure(err)
                    }

                val id = "custom:${UUID.randomUUID().toString().take(8)}"
                val finalFileName = "${id.replace(':', '_')}.$validatedExt"
                val finalFile = File(dir, finalFileName)
                if (!tempFile.renameTo(finalFile)) {
                    tempFile.copyTo(finalFile, overwrite = true)
                    tempFile.delete()
                }

                val cleanName = cleanDisplayName(displayName, "Font tải lên")
                val entry = CustomFontEntry(
                    id = id,
                    name = cleanName,
                    fileName = finalFileName,
                    sourceType = "file"
                )
                withContext(Dispatchers.Main) {
                    customFonts.add(entry)
                    persistFonts()
                    AppPreferences.subtitleFontKey = entry.id
                }
                Result.success(entry)
            } catch (e: Exception) {
                Result.failure(
                    IllegalStateException(
                        e.message?.takeIf { it.isNotBlank() }
                            ?: "Không thể nhập tệp font này"
                    )
                )
            } finally {
                if (tempFile.exists()) {
                    runCatching { tempFile.delete() }
                }
            }
        }

    fun removeCustomFont(context: Context, fontId: String) {
        val ctx = ensureContext(context)
        val idx = customFonts.indexOfFirst { it.id == fontId }
        if (idx < 0) return
        val entry = customFonts.removeAt(idx)
        runCatching { File(fontsDir(ctx), entry.fileName).delete() }
        persistFonts()
        if (AppPreferences.subtitleFontKey == fontId) {
            AppPreferences.subtitleFontKey = ""
        }
    }

    private fun validateFontFile(file: File): Result<String> {
        if (!file.exists() || file.length() < 64L) {
            return Result.failure(IllegalArgumentException("Tệp font quá nhỏ hoặc rỗng."))
        }
        val header = ByteArray(4)
        val readBytes = runCatching {
            file.inputStream().use { it.read(header) }
        }.getOrDefault(0)
        if (readBytes < 4) {
            return Result.failure(IllegalArgumentException("Không thể đọc dữ liệu đầu tệp font."))
        }

        val headerStr = String(header, Charsets.US_ASCII)
        if (headerStr == "wOFF" || headerStr == "wOF2") {
            return Result.failure(
                IllegalArgumentException(
                    "Định dạng WOFF/WOFF2 chưa được hỗ trợ trực tiếp trên Android. Vui lòng dùng .ttf, .otf hoặc .ttc."
                )
            )
        }

        val ext = when {
            header[0] == 0x00.toByte() && header[1] == 0x01.toByte() &&
                header[2] == 0x00.toByte() && header[3] == 0x00.toByte() -> "ttf"
            headerStr == "true" || headerStr == "typ1" -> "ttf"
            headerStr == "OTTO" -> "otf"
            headerStr == "ttcf" -> "ttc"
            else -> return Result.failure(
                IllegalArgumentException(
                    "Tệp không phải font hợp lệ (chỉ hỗ trợ .ttf, .otf, .ttc)."
                )
            )
        }

        val typeface = runCatching { Typeface.createFromFile(file) }.getOrNull()
        if (typeface == null || typeface == Typeface.DEFAULT) {
            return Result.failure(
                IllegalArgumentException(
                    "Android không thể nạp tệp font này (tệp có thể bị hỏng hoặc không tương thích)."
                )
            )
        }
        return Result.success(ext)
    }

    private fun queryDisplayName(context: Context, uri: Uri): String {
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) {
                            val name = cursor.getString(idx)
                            if (!name.isNullOrBlank()) return name
                        }
                    }
                }
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() } ?: "Font tải lên"
    }

    private fun extractNameFromUrl(url: String): String {
        val noQuery = url.substringBefore('?').substringBefore('#')
        val segment = noQuery.substringAfterLast('/', "").trim()
        return if (segment.isNotBlank()) segment else "Font URL"
    }

    private fun extractFileNameFromDisposition(disposition: String?): String? {
        if (disposition.isNullOrBlank()) return null
        val match = Regex("""filename\*?=(?:UTF-8'')?"?([^";\r\n]+)"?""", RegexOption.IGNORE_CASE)
            .find(disposition) ?: return null
        return runCatching { java.net.URLDecoder.decode(match.groupValues[1].trim(), "UTF-8") }
            .getOrDefault(match.groupValues[1].trim())
    }

    private fun cleanDisplayName(raw: String, fallback: String): String {
        val base = raw.trim()
            .replace(Regex("\\.(ttf|otf|ttc)$", RegexOption.IGNORE_CASE), "")
            .replace('_', ' ')
            .trim()
        return if (base.isNotBlank()) base.take(28) else fallback
    }
}
