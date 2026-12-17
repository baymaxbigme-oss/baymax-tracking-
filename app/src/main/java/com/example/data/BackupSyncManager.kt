package com.example.data

import android.content.Context
import android.util.Base64
import androidx.compose.runtime.Immutable
import com.example.model.CustomReward
import com.example.model.Milestone
import com.example.model.ProfileSecurity
import com.example.model.SavedPlaylist
import com.example.model.ScheduleTask
import com.example.model.SurfaceMode
import com.example.model.TaskCategory
import com.example.model.TaskPriority
import com.example.model.TaskStep
import com.example.model.ThemePreset
import com.example.model.ThemeSettings
import com.example.util.DateUtils
import com.example.util.WallpaperUtils
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

@Immutable
data class ProfileBundle(
    val email: String,
    val totalWeeks: Int,
    val baseMondayIso: String,
    val spentPoints: Int,
    val focusSessionsDone: Int,
    val security: ProfileSecurity,
    val seenWrappedPeriods: List<String>,
    val theme: ThemeSettings,
    val tasks: List<ScheduleTask>,
    val milestones: List<Milestone>,
    val unlockedMilestones: Map<Int, List<String>>,
    val customRewards: List<CustomReward>,
    val savedPlaylists: List<SavedPlaylist>
)

object BackupSyncManager {

    fun generateSaltHex(lengthBytes: Int = 16): String {
        val bytes = ByteArray(lengthBytes)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashSecret(secret: String, salt: String): String {
        val text = "$salt:$secret:tgb_v1"
        val digest = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun serializeThemeToJson(theme: ThemeSettings, embedImages: Boolean = false): JSONObject {
        return JSONObject().apply {
            put("preset", theme.preset.key)
            put("customImagePath", theme.customImagePath)
            put("useBundledWallpaper", theme.useBundledWallpaper)
            if (embedImages && theme.customImagePath.isNotBlank()) {
                put("customImageData", WallpaperUtils.fileToDataUri(theme.customImagePath))
            }
            put("overlay", theme.overlayPercent)
            put("appIcon", theme.appIconEmoji)
            put("appIconImagePath", theme.appIconImagePath)
            put("useBundledAppIcon", theme.useBundledAppIcon)
            if (embedImages && theme.appIconImagePath.isNotBlank()) {
                put("appIconData", WallpaperUtils.fileToDataUri(theme.appIconImagePath))
            }
            put("accentColorHex", theme.accentColorHex ?: JSONObject.NULL)
            put("customBgColorHex", theme.customBgColorHex ?: JSONObject.NULL)
            put("customCardColorHex", theme.customCardColorHex ?: JSONObject.NULL)
            put("surfaceMode", theme.surfaceMode.key)
            put("cardOpacity", theme.cardOpacityPercent)
            put("cardRadius", theme.cardRadiusDp)
            put("autoDarkFromImg", theme.autoDarkFromImage)
        }
    }

    fun parseThemeFromJson(context: Context, jsonStr: String): ThemeSettings {
        if (jsonStr.isBlank()) return ThemeSettings()
        return try {
            val obj = JSONObject(jsonStr)
            var bgPath = obj.optString("customImagePath", "")
            val bgData = obj.optString("customImageData", "")
            if (bgData.startsWith("data:image")) {
                val saved = WallpaperUtils.saveDataUriToFile(context, bgData, "bg")
                if (saved.isNotBlank()) bgPath = saved
            }
            var iconPath = obj.optString("appIconImagePath", "")
            val iconData = obj.optString("appIconData", "")
            if (iconData.startsWith("data:image")) {
                val saved = WallpaperUtils.saveDataUriToFile(context, iconData, "appicon")
                if (saved.isNotBlank()) iconPath = saved
            }
            val parsedPreset = ThemePreset.fromKey(obj.optString("preset", "aurora"))
            val parsedIconEmoji = obj.optString("appIcon", "📅").ifBlank { "📅" }
            val useBundledBg = if (obj.has("useBundledWallpaper")) {
                obj.optBoolean("useBundledWallpaper", true)
            } else {
                bgPath.isBlank() && parsedPreset == ThemePreset.AURORA
            }
            val useBundledIcon = if (obj.has("useBundledAppIcon")) {
                obj.optBoolean("useBundledAppIcon", true)
            } else {
                iconPath.isBlank() && parsedIconEmoji == "📅"
            }
            val accentVal = if (obj.isNull("accentColorHex")) null else obj.optLong("accentColorHex")
            val customBgVal = if (obj.isNull("customBgColorHex") || !obj.has("customBgColorHex")) null else obj.optLong("customBgColorHex")
            val customCardVal = if (obj.isNull("customCardColorHex") || !obj.has("customCardColorHex")) null else obj.optLong("customCardColorHex")
            ThemeSettings(
                preset = parsedPreset,
                customImagePath = bgPath,
                useBundledWallpaper = useBundledBg,
                overlayPercent = obj.optInt("overlay", 20),
                appIconEmoji = parsedIconEmoji,
                appIconImagePath = iconPath,
                useBundledAppIcon = useBundledIcon,
                accentColorHex = accentVal,
                customBgColorHex = customBgVal,
                customCardColorHex = customCardVal,
                surfaceMode = SurfaceMode.fromKey(obj.optString("surfaceMode", "auto")),
                cardOpacityPercent = obj.optInt("cardOpacity", 90),
                cardRadiusDp = obj.optInt("cardRadius", 16),
                autoDarkFromImage = obj.optBoolean("autoDarkFromImg", false)
            )
        } catch (_: Exception) {
            ThemeSettings()
        }
    }

    fun exportToIcs(weekNum: Int, baseMondayIso: String, tasks: List<ScheduleTask>): String {
        val sb = StringBuilder()
        sb.append("BEGIN:VCALENDAR\r\n")
        sb.append("VERSION:2.0\r\n")
        sb.append("PRODID:-//ThoiGianBieu//VN\r\n")
        tasks.filter { it.week == weekNum }.forEach { task ->
            val date = DateUtils.getDateForWeekDay(baseMondayIso, task.week, task.day)
            val startParts = task.start.split(":").mapNotNull { it.toIntOrNull() }
            val endParts = task.end.split(":").mapNotNull { it.toIntOrNull() }
            val sh = startParts.getOrElse(0) { 9 }
            val sm = startParts.getOrElse(1) { 0 }
            val eh = endParts.getOrElse(0) { sh + 1 }
            val em = endParts.getOrElse(1) { sm }
            sb.append("BEGIN:VEVENT\r\n")
            sb.append("UID:${task.id}@thoigianbieu\r\n")
            sb.append("DTSTART:${DateUtils.formatIcsDateTime(date, sh, sm)}\r\n")
            sb.append("DTEND:${DateUtils.formatIcsDateTime(date, eh, em)}\r\n")
            sb.append("SUMMARY:${task.title} (${task.category.label})\r\n")
            sb.append("END:VEVENT\r\n")
        }
        sb.append("END:VCALENDAR\r\n")
        return sb.toString()
    }

    fun exportProfileToJson(bundle: ProfileBundle, embedImages: Boolean): JSONObject {
        val tasksArr = JSONArray()
        bundle.tasks.forEach { t ->
            val stepsArr = JSONArray()
            t.steps.forEach { st ->
                stepsArr.put(JSONObject().apply {
                    put("id", st.id)
                    put("title", st.title)
                    put("done", st.done)
                    put("sortOrder", st.sortOrder)
                })
            }
            tasksArr.put(JSONObject().apply {
                put("id", t.id)
                put("week", t.week)
                put("day", t.day)
                put("start", t.start)
                put("end", t.end)
                put("title", t.title)
                put("category", t.category.label)
                put("priority", t.priority.key)
                put("points", t.points)
                put("order", t.sortOrder)
                put("done", t.done)
                put("madeUp", t.madeUp)
                put("steps", stepsArr)
            })
        }
        val milestonesArr = JSONArray()
        bundle.milestones.forEach { m ->
            milestonesArr.put(JSONObject().apply {
                put("id", m.id)
                put("percent", m.percent)
                put("emoji", m.emoji)
                put("customImagePath", m.customImagePath)
                if (embedImages && m.customImagePath.isNotBlank()) {
                    put("customImageData", WallpaperUtils.fileToDataUri(m.customImagePath))
                }
                put("title", m.title)
                put("desc", m.desc)
                put("bonusTip", m.bonusTip)
            })
        }
        val rewardsArr = JSONArray()
        bundle.customRewards.forEach { r ->
            rewardsArr.put(JSONObject().apply {
                put("id", r.id)
                put("emoji", r.emoji)
                put("customImagePath", r.customImagePath)
                if (embedImages && r.customImagePath.isNotBlank()) {
                    put("customImageData", WallpaperUtils.fileToDataUri(r.customImagePath))
                }
                put("title", r.title)
                put("desc", r.desc)
                put("cost", r.cost)
                put("redeemedCount", r.redeemedCount)
            })
        }
        val playlistsArr = JSONArray()
        bundle.savedPlaylists.forEach { p ->
            playlistsArr.put(JSONObject().apply {
                put("id", p.id)
                put("name", p.name)
                put("url", p.url)
            })
        }
        val unlockedObj = JSONObject()
        bundle.unlockedMilestones.forEach { (wk, ids) ->
            unlockedObj.put(wk.toString(), JSONArray(ids))
        }
        return JSONObject().apply {
            put("email", bundle.email)
            put("totalWeeks", bundle.totalWeeks)
            put("baseMondayISO", bundle.baseMondayIso)
            put("spentPoints", bundle.spentPoints)
            put("focusSessionsDone", bundle.focusSessionsDone)
            put("seenWrappedPeriods", JSONArray(bundle.seenWrappedPeriods))
            put("security", JSONObject().apply {
                put("enabled", bundle.security.enabled)
                put("salt", bundle.security.salt)
                put("hash", bundle.security.hash)
                put("lockOnLoad", bundle.security.lockOnLoad)
            })
            put("theme", serializeThemeToJson(bundle.theme, embedImages))
            put("tasks", tasksArr)
            put("milestones", milestonesArr)
            put("unlockedWeekMilestones", unlockedObj)
            put("customRewards", rewardsArr)
            put("savedPlaylists", playlistsArr)
        }
    }

    fun parseProfileFromJson(context: Context, obj: JSONObject, overrideEmail: String? = null): ProfileBundle {
        val email = (overrideEmail ?: obj.optString("email", "")).trim().lowercase()
        val tasks = mutableListOf<ScheduleTask>()
        val tasksArr = obj.optJSONArray("tasks") ?: JSONArray()
        for (i in 0 until tasksArr.length()) {
            val tObj = tasksArr.getJSONObject(i)
            val tid = tObj.optString("id", "imp_${System.currentTimeMillis()}_$i")
            val steps = mutableListOf<TaskStep>()
            val stepsArr = tObj.optJSONArray("steps") ?: JSONArray()
            for (j in 0 until stepsArr.length()) {
                val sObj = stepsArr.getJSONObject(j)
                steps.add(
                    TaskStep(
                        id = sObj.optString("id", "st_${tid}_$j"),
                        taskId = tid,
                        title = sObj.optString("title", ""),
                        done = sObj.optBoolean("done", false),
                        sortOrder = sObj.optInt("sortOrder", j)
                    )
                )
            }
            tasks.add(
                ScheduleTask(
                    id = tid,
                    week = tObj.optInt("week", 1).coerceAtLeast(1),
                    day = tObj.optInt("day", 0).coerceIn(0, 6),
                    start = tObj.optString("start", "09:00"),
                    end = tObj.optString("end", "10:00"),
                    title = tObj.optString("title", "Công việc"),
                    category = TaskCategory.fromLabel(tObj.optString("category", "Công việc")),
                    priority = TaskPriority.fromKey(tObj.optString("priority", "medium")),
                    points = tObj.optInt("points", 20).coerceAtLeast(5),
                    sortOrder = tObj.optInt("order", i),
                    done = tObj.optBoolean("done", false),
                    madeUp = tObj.optBoolean("madeUp", false),
                    steps = steps
                )
            )
        }

        val milestones = mutableListOf<Milestone>()
        val msArr = obj.optJSONArray("milestones") ?: JSONArray()
        for (i in 0 until msArr.length()) {
            val mObj = msArr.getJSONObject(i)
            var imgPath = mObj.optString("customImagePath", "")
            val imgData = mObj.optString("customImageData", "")
            if (imgData.startsWith("data:image")) {
                val saved = WallpaperUtils.saveDataUriToFile(context, imgData, "ms")
                if (saved.isNotBlank()) imgPath = saved
            }
            milestones.add(
                Milestone(
                    id = mObj.optString("id", "m_${System.currentTimeMillis()}_$i"),
                    percent = mObj.optInt("percent", 25).coerceIn(5, 100),
                    emoji = mObj.optString("emoji", "🎯").ifBlank { "🎯" },
                    customImagePath = imgPath,
                    title = mObj.optString("title", "Mốc thưởng"),
                    desc = mObj.optString("desc", ""),
                    bonusTip = mObj.optString("bonusTip", "")
                )
            )
        }

        val rewards = mutableListOf<CustomReward>()
        val rwArr = obj.optJSONArray("customRewards") ?: JSONArray()
        for (i in 0 until rwArr.length()) {
            val rObj = rwArr.getJSONObject(i)
            var imgPath = rObj.optString("customImagePath", "")
            val imgData = rObj.optString("customImageData", "")
            if (imgData.startsWith("data:image")) {
                val saved = WallpaperUtils.saveDataUriToFile(context, imgData, "rw")
                if (saved.isNotBlank()) imgPath = saved
            }
            rewards.add(
                CustomReward(
                    id = rObj.optString("id", "r_${System.currentTimeMillis()}_$i"),
                    emoji = rObj.optString("emoji", "🎁").ifBlank { "🎁" },
                    customImagePath = imgPath,
                    title = rObj.optString("title", "Phần thưởng"),
                    desc = rObj.optString("desc", ""),
                    cost = rObj.optInt("cost", 50).coerceAtLeast(10),
                    redeemedCount = rObj.optInt("redeemedCount", 0)
                )
            )
        }

        val playlists = mutableListOf<SavedPlaylist>()
        val plArr = obj.optJSONArray("savedPlaylists") ?: JSONArray()
        for (i in 0 until plArr.length()) {
            val pObj = plArr.getJSONObject(i)
            playlists.add(
                SavedPlaylist(
                    id = pObj.optString("id", "pl_$i"),
                    name = pObj.optString("name", "Danh sách phát"),
                    url = pObj.optString("url", "")
                )
            )
        }

        val unlockedMap = mutableMapOf<Int, List<String>>()
        val unObj = obj.optJSONObject("unlockedWeekMilestones")
        if (unObj != null) {
            unObj.keys().forEach { wkKey ->
                val wk = wkKey.toIntOrNull()
                if (wk != null) {
                    val arr = unObj.optJSONArray(wkKey) ?: JSONArray()
                    val list = mutableListOf<String>()
                    for (k in 0 until arr.length()) list.add(arr.getString(k))
                    unlockedMap[wk] = list
                }
            }
        }

        val seenList = mutableListOf<String>()
        val seenArr = obj.optJSONArray("seenWrappedPeriods") ?: JSONArray()
        for (i in 0 until seenArr.length()) seenList.add(seenArr.getString(i))

        val secObj = obj.optJSONObject("security")
        val security = if (secObj != null) {
            ProfileSecurity(
                enabled = secObj.optBoolean("enabled", false),
                salt = secObj.optString("salt", ""),
                hash = secObj.optString("hash", ""),
                lockOnLoad = secObj.optBoolean("lockOnLoad", false)
            )
        } else ProfileSecurity()

        val themeObj = obj.optJSONObject("theme")
        val theme = if (themeObj != null) parseThemeFromJson(context, themeObj.toString()) else ThemeSettings()

        return ProfileBundle(
            email = email,
            totalWeeks = obj.optInt("totalWeeks", 4).coerceAtLeast(1),
            baseMondayIso = obj.optString("baseMondayISO", "").ifBlank { DateUtils.toISODate(DateUtils.getMondayOfDate()) },
            spentPoints = obj.optInt("spentPoints", 0).coerceAtLeast(0),
            focusSessionsDone = obj.optInt("focusSessionsDone", 0).coerceAtLeast(0),
            security = security,
            seenWrappedPeriods = seenList,
            theme = theme,
            tasks = tasks,
            milestones = milestones,
            unlockedMilestones = unlockedMap,
            customRewards = rewards,
            savedPlaylists = playlists
        )
    }

    fun buildTgbSyncPackage(bundle: ProfileBundle, password: String?): String {
        val raw = JSONObject().apply {
            put("email", bundle.email)
            put("profile", exportProfileToJson(bundle, embedImages = true))
            put("exportedAt", System.currentTimeMillis())
        }.toString()

        val pkg = if (password.isNullOrEmpty()) {
            JSONObject().apply {
                put("v", 1)
                put("encrypted", false)
                put("data", Base64.encodeToString(raw.toByteArray(Charsets.UTF_8), Base64.NO_WRAP))
            }
        } else {
            val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
            val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1")
            val spec = PBEKeySpec(password.toCharArray(), salt, 60000, 256)
            val key = SecretKeySpec(factory.generateSecret(spec).encoded, "AES")
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
            val ct = cipher.doFinal(raw.toByteArray(Charsets.UTF_8))
            JSONObject().apply {
                put("v", 1)
                put("encrypted", true)
                put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
                put("iv", Base64.encodeToString(iv, Base64.NO_WRAP))
                put("ct", Base64.encodeToString(ct, Base64.NO_WRAP))
            }
        }
        return "TGBSYNC:${pkg}"
    }

    fun isSyncPackageEncrypted(rawText: String): Boolean {
        val jsonPart = rawText.trim().removePrefix("TGBSYNC:")
        val pkg = JSONObject(jsonPart)
        return pkg.optBoolean("encrypted", false)
    }

    fun parseTgbSyncPackage(context: Context, rawText: String, password: String?): ProfileBundle {
        val jsonPart = rawText.trim().removePrefix("TGBSYNC:")
        val pkg = JSONObject(jsonPart)
        val plainJson = if (!pkg.optBoolean("encrypted", false)) {
            String(Base64.decode(pkg.getString("data"), Base64.DEFAULT), Charsets.UTF_8)
        } else {
            if (password.isNullOrEmpty()) throw IllegalStateException("NEED_PASSWORD")
            val salt = Base64.decode(pkg.getString("salt"), Base64.DEFAULT)
            val iv = Base64.decode(pkg.getString("iv"), Base64.DEFAULT)
            val ct = Base64.decode(pkg.getString("ct"), Base64.DEFAULT)
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1")
            val spec = PBEKeySpec(password.toCharArray(), salt, 60000, 256)
            val key = SecretKeySpec(factory.generateSecret(spec).encoded, "AES")
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            String(cipher.doFinal(ct), Charsets.UTF_8)
        }
        val wrapper = JSONObject(plainJson)
        val email = wrapper.optString("email", "")
        val profileObj = wrapper.getJSONObject("profile")
        return parseProfileFromJson(context, profileObj, email)
    }
}
