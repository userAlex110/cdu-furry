package com.example.duxingmaopu.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.duxingmaopu.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class MaopuUiState(
  val cats: List<CampusCat> = emptyList(),
  val liveMap: Map<String, CatLiveStatus> = emptyMap(),
  val heatmapMap: Map<String, PettingHeatmapData> = emptyMap(),
  val tickets: List<FirstMeetTicket> = emptyList(),
  val photoCountTotal: Int = 36,
)

class CatRepository(context: Context) {
  private val appContext = context.applicationContext
  private val prefs = appContext.getSharedPreferences("cdu_maopu_v2_store", Context.MODE_PRIVATE)

  val campus = Campus(appContext)
  private val baseCats = listOf(
    CampusCat("cdu-cat-1", "大橘", "成都大学", "图书馆南侧台阶", "2023-03", "橘猫", "公", "亲人爱蹭", "午后常在图书馆台阶晒太阳", true, 128, R.drawable.cat_hd_orange_v, 0.75f, null, sites[0].nx, sites[0].ny),
    CampusCat("cdu-cat-2", "三花", "成都大学", "嘤鸣湖·博物馆草坪", "2022-06", "三花", "母", "文静优雅", "爱在嘤鸣湖畔树荫下打盹", true, 96, R.drawable.cat_hd_calico_h, 1.333f, null, sites[1].nx, sites[1].ny),
    CampusCat("cdu-cat-3", "小黑", "成都大学", "鹿鸣湖木栈道", "2023-05", "黑猫", "公", "高冷慢热", "傍晚常在鹿鸣湖和美术馆旁巡逻", true, 84, R.drawable.cat_hd_black_h, 1.333f, null, sites[2].nx, sites[2].ny),
    CampusCat("cdu-cat-4", "小白", "成都大学", "大运广场石凳", "2024-01", "白猫", "母", "超级粘人", "见人就翻肚皮求摸下巴", false, 145, R.drawable.cat_hd_white_v, 0.75f, null, sites[3].nx, sites[3].ny),
    CampusCat("cdu-cat-5", "团子", "成都大学", "第一运动场外廊", "2023-07", "狸花", "公", "淡定佛系", "晚自习下课准时在体育馆路口蹲守", true, 106, R.drawable.cat_hd_tabby_v, 0.75f, null, sites[4].nx, sites[4].ny),
    CampusCat("cdu-cat-6", "奶茶", "成都大学", "1#食堂·新空间广场", "2023-09", "橘白", "公", "干饭达人", "听见撕猫条声音立刻小跑过来", true, 118, R.drawable.cat_hd_orange2_v, 0.75f, null, sites[5].nx, sites[5].ny),
    CampusCat("cdu-cat-7", "蓝莓", "成都大学", "鹤鸣湖荷花亭", "2022-11", "蓝猫", "母", "慵懒温柔", "喜欢在鹤鸣湖木椅上赏花晒太阳", true, 92, R.drawable.cat_hd_blue_h, 1.333f, null, sites[6].nx, sites[6].ny),
    CampusCat("cdu-cat-8", "年糕", "成都大学", "5#食堂·9#教学楼", "2024-02", "白猫", "母", "软糯温顺", "喜欢趴在 9 教连廊里晒午后暖阳", false, 112, R.drawable.cat_hd_white_v, 0.75f, null, sites[7].nx, sites[7].ny),
  )

  private val _state = MutableStateFlow(loadInitialState())
  val state: StateFlow<MaopuUiState> = _state.asStateFlow()

  private fun todayStr(): String = SimpleDateFormat("yyyy-MM-dd", Locale.CHINA).format(Date())

  private fun loadInitialState(): MaopuUiState {
    val cats = loadCatsWithCustomPhotos()
    val liveMap = loadLiveMap()
    val heatmapMap = loadHeatmapMap()
    val tickets = loadTickets()
    val photoCount = prefs.getInt("photo_count_total", 36)
    return MaopuUiState(
      cats = cats,
      liveMap = liveMap,
      heatmapMap = heatmapMap,
      tickets = tickets,
      photoCountTotal = photoCount,
    )
  }

  private fun loadCatsWithCustomPhotos(): List<CampusCat> {
    val saved = prefs.getString("custom_photos_json", null) ?: return baseCats
    val root = runCatching { JSONObject(saved) }.getOrNull() ?: return baseCats
    return baseCats.map { cat ->
      val o = root.optJSONObject(cat.id) ?: return@map cat
      val point = campus.locate(o.optDouble("lat"), o.optDouble("lon"))
      cat.copy(
        customPhotoPath = o.optString("path"),
        photoAspectRatio = o.optDouble("ratio", 0.75).toFloat(),
        mapX = point?.nx ?: cat.mapX, mapY = point?.ny ?: cat.mapY,
        area = point?.let { o.optString("place").ifBlank { it.name } } ?: cat.area,
        photoLocated = point != null,
      )
    }
  }

  fun updateCatCustomPhoto(catId: String, photo: ImportedPhoto) {
    val root = runCatching { JSONObject(prefs.getString("custom_photos_json", "{}")!!) }.getOrDefault(JSONObject())
    root.put(catId, JSONObject().apply {
      put("path", photo.path)
      put("ratio", photo.ratio.toDouble())
      if (photo.site != null) {
        put("lat", photo.lat)
        put("lon", photo.lon)
        put("source", photo.source)
        put("place",photo.site.name)
      }
    })
    prefs.edit().putString("custom_photos_json", root.toString()).apply()
    _state.value = _state.value.copy(cats = loadCatsWithCustomPhotos())
  }

  // ==================== 1. 实时偶遇 & 防喂撑饱腹度 ====================

  private fun loadLiveMap(): Map<String, CatLiveStatus> {
    val today = todayStr()
    val now = System.currentTimeMillis()
    val defaults = mutableMapOf(
      "cdu-cat-1" to CatLiveStatus("cdu-cat-1", today, 2, 3, now - 42 * 60000L, now - 9 * 60000L, "☀️ 正在晒太阳", "图书馆南侧台阶"),
      "cdu-cat-2" to CatLiveStatus("cdu-cat-2", today, 3, 3, now - 18 * 60000L, now - 21 * 60000L, "💤 睡大觉勿扰", "嘤鸣湖·博物馆草坪"),
      "cdu-cat-4" to CatLiveStatus("cdu-cat-4", today, 1, 3, now - 85 * 60000L, now - 5 * 60000L, "🐾 巡逻散步中", "大运广场石凳"),
      "cdu-cat-6" to CatLiveStatus("cdu-cat-6", today, 3, 3, now - 30 * 60000L, now - 40 * 60000L, "🥣 正在干饭", "1#食堂·新空间广场"),
    )
    baseCats.forEach { cat ->
      defaults.putIfAbsent(cat.id, CatLiveStatus(cat.id, today, 0, 3, 0L, 0L, "", cat.area))
    }

    val saved = prefs.getString("live_json", null) ?: return defaults
    runCatching {
      val root = JSONObject(saved)
      root.keys().forEach { catId ->
        val o = root.getJSONObject(catId)
        val storedDate = o.optString("date", today)
        val sameDay = storedDate == today
        defaults[catId] = CatLiveStatus(
          catId = catId,
          date = today,
          feedCount = if (sameDay) o.optInt("feedCount", 0) else 0,
          feedTarget = 3,
          lastFeedAt = if (sameDay) o.optLong("lastFeedAt", 0L) else 0L,
          encounterAt = o.optLong("encounterAt", 0L),
          moodText = o.optString("moodText", ""),
          spot = o.optString("spot", ""),
        )
      }
    }
    return defaults
  }

  private fun saveLiveMap(map: Map<String, CatLiveStatus>) {
    val root = JSONObject()
    map.forEach { (id, s) ->
      root.put(id, JSONObject().apply {
        put("date", s.date)
        put("feedCount", s.feedCount)
        put("lastFeedAt", s.lastFeedAt)
        put("encounterAt", s.encounterAt)
        put("moodText", s.moodText)
        put("spot", s.spot)
      })
    }
    prefs.edit().putString("live_json", root.toString()).apply()
  }

  fun recordEncounter(catId: String, moodKey: String) {
    val cat = _state.value.cats.find { it.id == catId } ?: return
    val mood = ENCOUNTER_MOODS.find { it.key == moodKey } ?: ENCOUNTER_MOODS.first()
    val cur = _state.value.liveMap[catId] ?: CatLiveStatus(catId, todayStr(), 0)
    val updated = cur.copy(
      date = todayStr(),
      encounterAt = System.currentTimeMillis(),
      moodText = "${mood.emoji} ${mood.label}",
      spot = cat.area,
    )
    val newMap = _state.value.liveMap.toMutableMap().apply { put(catId, updated) }
    saveLiveMap(newMap)
    _state.value = _state.value.copy(liveMap = newMap)
  }

  fun recordFeeding(catId: String) {
    val cat = _state.value.cats.find { it.id == catId } ?: return
    val cur = _state.value.liveMap[catId] ?: CatLiveStatus(catId, todayStr(), 0)
    val now = System.currentTimeMillis()
    val updated = cur.copy(
      date = todayStr(),
      feedCount = (cur.feedCount + 1).coerceAtMost(6),
      lastFeedAt = now,
      encounterAt = now,
      moodText = "🥣 刚吃过小零食",
      spot = cat.area,
    )
    val newMap = _state.value.liveMap.toMutableMap().apply { put(catId, updated) }
    saveLiveMap(newMap)
    _state.value = _state.value.copy(liveMap = newMap)
  }

  // ==================== 2. 交互式撸猫安全热力图 ====================

  private fun defaultHeatmap(catId: String): PettingHeatmapData {
    val presets: Map<String, List<Pair<Int, Int>>> = mapOf(
      "cdu-cat-1" to listOf(18 to 1, 27 to 1, 14 to 4, 3 to 19, 2 to 11),
      "cdu-cat-2" to listOf(15 to 2, 12 to 3, 9 to 7, 1 to 14, 2 to 13),
      "cdu-cat-3" to listOf(8 to 6, 11 to 4, 5 to 8, 1 to 18, 1 to 15),
      "cdu-cat-4" to listOf(24 to 1, 30 to 0, 21 to 2, 10 to 8, 6 to 9),
    )
    val h = catId.hashCode().let { if (it < 0) -it else it }
    val p = presets[catId] ?: listOf(
      (10 + h % 8) to 1,
      (14 + h % 9) to 1,
      (8 + h % 6) to 3,
      2 to (10 + h % 7),
      2 to (8 + h % 5),
    )
    return PettingHeatmapData(
      catId = catId,
      zones = listOf(
        PettingZoneStat("head", "头顶", 0.30f, 0.24f, p[0].first, p[0].second),
        PettingZoneStat("chin", "下巴", 0.22f, 0.48f, p[1].first, p[1].second),
        PettingZoneStat("back", "后背", 0.54f, 0.38f, p[2].first, p[2].second),
        PettingZoneStat("belly", "肚皮", 0.54f, 0.68f, p[3].first, p[3].second),
        PettingZoneStat("tail", "尾巴", 0.82f, 0.34f, p[4].first, p[4].second),
      ),
    )
  }

  private fun loadHeatmapMap(): Map<String, PettingHeatmapData> {
    val map = baseCats.associate { it.id to defaultHeatmap(it.id) }.toMutableMap()
    val saved = prefs.getString("heatmap_json", null) ?: return map
    runCatching {
      val root = JSONObject(saved)
      root.keys().forEach { catId ->
        val base = map[catId] ?: defaultHeatmap(catId)
        val catObj = root.getJSONObject(catId)
        val zones = base.zones.map { z ->
          val zObj = catObj.optJSONObject(z.key)
          if (zObj != null) {
            z.copy(
              safeVotes = zObj.optInt("safe", z.safeVotes),
              dangerVotes = zObj.optInt("danger", z.dangerVotes),
              myVote = zObj.optString("myVote", ""),
            )
          } else z
        }
        map[catId] = PettingHeatmapData(catId, zones)
      }
    }
    return map
  }

  private fun saveHeatmapMap(map: Map<String, PettingHeatmapData>) {
    val root = JSONObject()
    map.forEach { (catId, hm) ->
      val catObj = JSONObject()
      hm.zones.forEach { z ->
        catObj.put(z.key, JSONObject().apply {
          put("safe", z.safeVotes)
          put("danger", z.dangerVotes)
          put("myVote", z.myVote)
        })
      }
      root.put(catId, catObj)
    }
    prefs.edit().putString("heatmap_json", root.toString()).apply()
  }

  fun votePettingZone(catId: String, zoneKey: String, voteType: String) {
    val current = _state.value.heatmapMap[catId] ?: defaultHeatmap(catId)
    val newZones = current.zones.map { z ->
      if (z.key != zoneKey) return@map z
      var safe = z.safeVotes
      var danger = z.dangerVotes
      val newVote: String
      if (z.myVote == voteType) {
        if (voteType == "safe") safe = (safe - 1).coerceAtLeast(0)
        else danger = (danger - 1).coerceAtLeast(0)
        newVote = ""
      } else {
        if (z.myVote == "safe") safe = (safe - 1).coerceAtLeast(0)
        if (z.myVote == "danger") danger = (danger - 1).coerceAtLeast(0)
        if (voteType == "safe") safe += 1 else danger += 1
        newVote = voteType
      }
      z.copy(safeVotes = safe, dangerVotes = danger, myVote = newVote)
    }
    val newMap = _state.value.heatmapMap.toMutableMap().apply {
      put(catId, PettingHeatmapData(catId, newZones))
    }
    saveHeatmapMap(newMap)
    _state.value = _state.value.copy(heatmapMap = newMap)
  }

  // ==================== 3. 初见纪念票根 ====================

  private fun loadTickets(): List<FirstMeetTicket> {
    val saved = prefs.getString("tickets_json", null)
    if (saved == null) {
      val now = System.currentTimeMillis()
      val seeds = listOf(
        FirstMeetTicket("cdu-cat-1", "大橘", R.drawable.cat_hd_orange_v, "成都大学 · 图书馆南侧台阶", "亲人爱蹭 · 橘猫", todayStr(), 47, "阳光刚好，毛茸茸的相遇值得珍藏", now - 3600000L * 4),
        FirstMeetTicket("cdu-cat-4", "小白", R.drawable.cat_hd_white_v, "成都大学 · 大运广场石凳", "超级粘人 · 白猫", todayStr(), 63, "在成大的转角，收获一声软绵绵的喵", now - 3600000L * 20),
      )
      saveTickets(seeds)
      return seeds
    }
    val list = mutableListOf<FirstMeetTicket>()
    runCatching {
      val arr = JSONArray(saved)
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        val catId = o.getString("catId")
        val photoRes = baseCats.find { it.id == catId }?.photoRes ?: R.drawable.cat_hd_orange_v
        list.add(
          FirstMeetTicket(
            catId = catId,
            catName = o.getString("catName"),
            photoRes = photoRes,
            spot = o.optString("spot", "成都大学"),
            character = o.optString("character", "校园自由居民"),
            meetDate = o.optString("meetDate", todayStr()),
            serialNo = o.optInt("serialNo", 1),
            quote = o.optString("quote", "阳光刚好，毛茸茸的相遇值得珍藏"),
            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
          )
        )
      }
    }
    return list.sortedByDescending { it.createdAt }
  }

  private fun saveTickets(tickets: List<FirstMeetTicket>) {
    val arr = JSONArray()
    tickets.forEach { t ->
      arr.put(JSONObject().apply {
        put("catId", t.catId)
        put("catName", t.catName)
        put("spot", t.spot)
        put("character", t.character)
        put("meetDate", t.meetDate)
        put("serialNo", t.serialNo)
        put("quote", t.quote)
        put("createdAt", t.createdAt)
      })
    }
    prefs.edit().putString("tickets_json", arr.toString()).apply()
  }

  fun unlockFirstMeetTicket(catId: String, incrementPhoto: Boolean = false): Pair<Boolean, FirstMeetTicket?> {
    val cat = _state.value.cats.find { it.id == catId } ?: return false to null
    if (incrementPhoto) {
      val nextPhotos = _state.value.photoCountTotal + 1
      prefs.edit().putInt("photo_count_total", nextPhotos).apply()
      _state.value = _state.value.copy(photoCountTotal = nextPhotos)
    }

    val existing = _state.value.tickets.find { it.catId == catId }
    if (existing != null) return false to existing

    val serialNo = (cat.popularity / 2 + 12).coerceIn(18, 999)
    val quotes = listOf(
      "阳光刚好，毛茸茸的相遇值得珍藏",
      "在成大的转角，收获一声软绵绵的喵",
      "今天份的好运，是被小猫允许靠近",
      "镜头定格的不只是小猫，还有此刻的微风",
    )
    val ticket = FirstMeetTicket(
      catId = cat.id,
      catName = cat.name,
      photoRes = cat.photoRes,
      spot = if (incrementPhoto && !cat.photoLocated) "拍摄位置未知" else "${cat.campus} · ${cat.area}",
      character = "${cat.character} · ${cat.colour}",
      meetDate = todayStr(),
      serialNo = serialNo,
      quote = quotes[serialNo % quotes.size],
      createdAt = System.currentTimeMillis(),
    )
    val updated = listOf(ticket) + _state.value.tickets
    saveTickets(updated)
    _state.value = _state.value.copy(tickets = updated)
    return true to ticket
  }

  fun saveTicketToGallery(ticket: FirstMeetTicket): Boolean {
    return runCatching {
      val w = 1080
      val h = 1620
      val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
      val c = Canvas(bmp)
      val paint = Paint(Paint.ANTI_ALIAS_FLAG)

      paint.color = 0xFFFAF6F0.toInt()
      c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)

      val cardRect = RectF(64f, 84f, w - 64f, h - 84f)
      paint.color = 0xFFFFFDF9.toInt()
      c.drawRoundRect(cardRect, 64f, 64f, paint)
      paint.style = Paint.Style.STROKE
      paint.strokeWidth = 4f
      paint.color = 0xFFEADCCB.toInt()
      c.drawRoundRect(cardRect, 64f, 64f, paint)
      paint.style = Paint.Style.FILL

      val topBarPath = Path().apply {
        addRoundRect(RectF(64f, 84f, w - 64f, 224f), floatArrayOf(64f, 64f, 64f, 64f, 0f, 0f, 0f, 0f), Path.Direction.CW)
      }
      paint.color = 0xFFFFF4E6.toInt()
      c.drawPath(topBarPath, paint)

      paint.color = 0xFF945D29.toInt()
      paint.textSize = 36f
      paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      c.drawText("FIRST MEET TICKET · 初见纪念", 120f, 168f, paint)
      paint.textAlign = Paint.Align.RIGHT
      c.drawText(ticket.serialText, w - 120f, 168f, paint)

      val cx = w / 2f
      val cy = 470f
      val r = 188f
      paint.color = 0xFFFFF4E6.toInt()
      c.drawCircle(cx, cy, r + 18f, paint)
      val srcBmp = BitmapFactory.decodeResource(appContext.resources, ticket.photoRes)
      if (srcBmp != null) {
        c.save()
        val clipPath = Path().apply { addCircle(cx, cy, r, Path.Direction.CW) }
        c.clipPath(clipPath)
        val scale = maxOf((r * 2f) / srcBmp.width, (r * 2f) / srcBmp.height)
        val dw = srcBmp.width * scale
        val dh = srcBmp.height * scale
        c.drawBitmap(srcBmp, null, RectF(cx - dw / 2f, cy - dh / 2f, cx + dw / 2f, cy + dh / 2f), paint)
        c.restore()
      }

      paint.textAlign = Paint.Align.CENTER
      paint.color = 0xFF3D312A.toInt()
      paint.textSize = 76f
      paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      c.drawText(ticket.catName, cx, 770f, paint)

      paint.color = 0xFF7C4D25.toInt()
      paint.textSize = 44f
      paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      c.drawText("你是全校第 ${ticket.serialNo} 位记录它的猫友", cx, 854f, paint)

      paint.color = 0xFF9D8D80.toInt()
      paint.textSize = 36f
      paint.typeface = Typeface.DEFAULT
      c.drawText(ticket.character, cx, 922f, paint)

      val dashY = 1020f
      paint.style = Paint.Style.STROKE
      paint.strokeWidth = 5f
      paint.color = 0xFFE6D6C3.toInt()
      paint.pathEffect = DashPathEffect(floatArrayOf(22f, 16f), 0f)
      c.drawLine(110f, dashY, w - 110f, dashY, paint)
      paint.pathEffect = null
      paint.style = Paint.Style.FILL
      paint.color = 0xFFFAF6F0.toInt()
      c.drawCircle(64f, dashY, 38f, paint)
      c.drawCircle(w - 64f, dashY, 38f, paint)

      paint.textAlign = Paint.Align.LEFT
      paint.color = 0xFFA89A8E.toInt()
      paint.textSize = 32f
      c.drawText("相遇日期", 128f, 1126f, paint)
      c.drawText("相遇地点", 560f, 1126f, paint)

      paint.color = 0xFF3D312A.toInt()
      paint.textSize = 44f
      paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      c.drawText(ticket.meetDate, 128f, 1192f, paint)
      c.drawText(ticket.spot.take(12), 560f, 1192f, paint)

      paint.color = 0xFFFAF6F0.toInt()
      c.drawRoundRect(RectF(120f, 1264f, w - 120f, 1384f), 32f, 32f, paint)
      paint.textAlign = Paint.Align.CENTER
      paint.color = 0xFF7A6A5F.toInt()
      paint.textSize = 34f
      paint.typeface = Typeface.DEFAULT
      c.drawText("“${ticket.quote}”", cx, 1336f, paint)

      paint.textAlign = Paint.Align.LEFT
      paint.color = 0xFFB4A597.toInt()
      paint.textSize = 30f
      c.drawText("成大毛茸茸 · 成都大学猫咪记忆馆", 128f, 1476f, paint)
      paint.textAlign = Paint.Align.RIGHT
      paint.color = 0xFF945D29.toInt()
      paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      c.drawText("🐾 初见认证", w - 128f, 1476f, paint)

      val fileName = "cdu_ticket_${ticket.catId}_${System.currentTimeMillis()}.png"
      val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/CDUFurry")
        }
      }
      val uri = appContext.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        ?: return@runCatching false
      appContext.contentResolver.openOutputStream(uri)?.use { out ->
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
      }
      bmp.recycle()
      true
    }.getOrDefault(false)
  }
}
