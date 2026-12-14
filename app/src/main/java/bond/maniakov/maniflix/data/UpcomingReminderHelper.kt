package bond.maniakov.maniflix.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import bond.maniakov.maniflix.MainActivity
import bond.maniakov.maniflix.R
import bond.maniakov.maniflix.model.UpcomingItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

object UpcomingReminderHelper {
    private const val PREFS_NAME = "mf_upcoming_reminders_v1"
    private const val KEY_ITEMS = "reminders.items.v1"
    private const val CHANNEL_ID = "mf_upcoming_releases"
    private const val CHANNEL_NAME_VI = "Phim sắp tới"
    private const val CHANNEL_DESC_VI = "Thông báo khi phim bạn đặt nhắc đã có bản xem"

    private data class StoredReminder(
        val item: UpcomingItem,
        val addedAt: Long,
        val notifiedAvailable: Boolean
    )

    private var prefs: SharedPreferences? = null
    private var storedEntries: List<StoredReminder> = emptyList()

    var reminders by mutableStateOf<List<UpcomingItem>>(emptyList())
        private set

    var remindedIds by mutableStateOf<Set<String>>(emptySet())
        private set

    fun init(context: Context) {
        val appCtx = context.applicationContext
        if (prefs == null) {
            prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
        ensureNotificationChannel(appCtx)
        loadFromPrefs()
    }

    fun isReminded(id: String): Boolean = id.isNotBlank() && id in remindedIds

    fun toggleReminder(item: UpcomingItem): Boolean {
        val cleanId = item.id.trim()
        if (cleanId.isEmpty()) return false
        return if (isReminded(cleanId)) {
            removeReminder(cleanId)
            false
        } else {
            addReminder(item)
            true
        }
    }

    fun addReminder(item: UpcomingItem) {
        val cleanId = item.id.trim()
        if (cleanId.isEmpty()) return
        val existing = storedEntries.firstOrNull { it.item.id == cleanId }
        val nextEntry = StoredReminder(
            item = item,
            addedAt = existing?.addedAt ?: System.currentTimeMillis(),
            notifiedAvailable = existing?.notifiedAvailable ?: false
        )
        storedEntries = listOf(nextEntry) + storedEntries.filterNot { it.item.id == cleanId }
        syncAndPersist()
    }

    fun removeReminder(id: String) {
        val cleanId = id.trim()
        if (cleanId.isEmpty()) return
        storedEntries = storedEntries.filterNot { it.item.id == cleanId }
        syncAndPersist()
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun checkRemindersAndNotify(context: Context) {
        val appCtx = context.applicationContext
        init(appCtx)
        val snapshot = storedEntries
        if (snapshot.isEmpty()) return

        val res = runCatching {
            ManiFlixApi.checkUpcomingReminders(snapshot.map { it.item })
        }.getOrNull() ?: return

        if (res.statuses.isEmpty()) return

        val newlyAvailable = ArrayList<UpcomingItem>()
        val updated = snapshot.map { entry ->
            val st = res.statuses[entry.item.id] ?: return@map entry
            val mergedItem = entry.item.copy(
                title = st.title.ifBlank { entry.item.title },
                poster = st.poster.ifBlank { entry.item.poster },
                releaseDate = st.releaseDate.ifBlank { entry.item.releaseDate },
                daysUntil = st.daysUntil ?: entry.item.daysUntil,
                lifecycle = st.lifecycle.ifBlank { entry.item.lifecycle },
                availableSlug = st.availableSlug.ifBlank { entry.item.availableSlug }
            )
            val isNowAvailable = mergedItem.lifecycle == "available" && mergedItem.availableSlug.isNotBlank()
            val shouldNotify = isNowAvailable && !entry.notifiedAvailable
            if (shouldNotify) {
                newlyAvailable.add(mergedItem)
            }
            entry.copy(
                item = mergedItem,
                notifiedAvailable = entry.notifiedAvailable || isNowAvailable
            )
        }

        withContext(Dispatchers.Main.immediate) {
            storedEntries = updated
            syncAndPersist()

            newlyAvailable.forEach { readyItem ->
                postAvailableNotification(appCtx, readyItem)
            }
        }
    }

    private fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME_VI,
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = CHANNEL_DESC_VI
        }
        manager.createNotificationChannel(channel)
    }

    private fun postAvailableNotification(context: Context, item: UpcomingItem) {
        val slug = item.availableSlug.trim()
        if (slug.isEmpty()) return

        val uiLang = AppPreferences.uiLanguage
        val displayTitle = item.localizedTitle(uiLang)
        val notifTitle = if (uiLang == "en") {
            "$displayTitle is ready to watch"
        } else {
            "$displayTitle đã có bản xem"
        }
        val notifBody = if (uiLang == "en") {
            "This title you saved is now streaming on ManiFlix. Tap to open it."
        } else {
            "Phim bạn đặt nhắc vừa lên sóng trên ManiFlix. Chạm để xem ngay."
        }

        AppState.showBanner(
            if (uiLang == "en") "$displayTitle is now available" else "$displayTitle vừa có bản xem"
        )

        if (!hasNotificationPermission(context)) return
        val compatManager = NotificationManagerCompat.from(context)
        if (!compatManager.areNotificationsEnabled()) return

        ensureNotificationChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = Uri.parse("maniflix://movie/$slug")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            item.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_upcoming)
            .setContentTitle(notifTitle)
            .setContentText(notifBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(notifBody))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            compatManager.notify(item.id.hashCode(), notification)
        }
    }

    private fun loadFromPrefs() {
        val raw = prefs?.getString(KEY_ITEMS, null).orEmpty()
        if (raw.isBlank()) {
            storedEntries = emptyList()
            reminders = emptyList()
            remindedIds = emptySet()
            return
        }
        val parsed = runCatching {
            val arr = JSONArray(raw)
            val list = ArrayList<StoredReminder>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val itemObj = obj.optJSONObject("item") ?: obj
                val item = ManiFlixApi.parseUpcomingItem(itemObj) ?: continue
                list.add(
                    StoredReminder(
                        item = item,
                        addedAt = obj.optLong("addedAt", System.currentTimeMillis()),
                        notifiedAvailable = obj.optBoolean("notifiedAvailable", false)
                    )
                )
            }
            list
        }.getOrDefault(emptyList())

        storedEntries = parsed
        reminders = parsed.map { it.item }
        remindedIds = parsed.mapTo(HashSet()) { it.item.id }
    }

    private fun syncAndPersist() {
        reminders = storedEntries.map { it.item }
        remindedIds = storedEntries.mapTo(HashSet()) { it.item.id }

        val arr = JSONArray()
        storedEntries.forEach { entry ->
            val item = entry.item
            val genresArr = JSONArray().apply {
                item.genres.forEach { put(it) }
            }
            val itemObj = JSONObject().apply {
                put("id", item.id)
                put("title", item.title)
                put("originTitle", item.originTitle)
                put("enTitle", item.enTitle)
                put("category", item.category)
                put("releaseDate", item.releaseDate)
                put("poster", item.poster)
                put("backdrop", item.backdrop)
                put("overview", item.overview)
                put("genres", genresArr)
                put("trailerKey", item.trailerKey)
                put("trailerUrl", item.trailerUrl)
                put("pinned", item.pinned)
                if (item.daysUntil != null) put("daysUntil", item.daysUntil)
                put("hypeScore", item.hypeScore)
                put("lifecycle", item.lifecycle)
                put("availableSlug", item.availableSlug)
            }
            arr.put(
                JSONObject().apply {
                    put("item", itemObj)
                    put("addedAt", entry.addedAt)
                    put("notifiedAvailable", entry.notifiedAvailable)
                }
            )
        }
        prefs?.edit()?.putString(KEY_ITEMS, arr.toString())?.apply()
    }
}
