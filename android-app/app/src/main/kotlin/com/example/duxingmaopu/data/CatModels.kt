package com.example.duxingmaopu.data

import androidx.annotation.DrawableRes

data class CampusCat(
  val id: String,
  val name: String,
  val campus: String,
  val area: String,
  val birthday: String,
  val colour: String,
  val gender: String,
  val character: String,
  val habit: String,
  val sterilized: Boolean,
  val popularity: Int,
  @param:DrawableRes val photoRes: Int,
  /** 照片原始宽高比（宽/高），例如竖屏 3:4 为 0.75f，横屏 4:3 为 1.333f */
  val photoAspectRatio: Float,
  /** 用户在手机本地新上传的实拍图路径（如有则优先展示，按原比例不裁切） */
  val customPhotoPath: String? = null,
  /** 成都大学实景地图归一化坐标 (0f..1f) */
  val mapX: Float,
  val mapY: Float,
  val photoLocated: Boolean = false,
)

data class EncounterMood(
  val key: String,
  val emoji: String,
  val label: String,
)

val ENCOUNTER_MOODS = listOf(
  EncounterMood("sun", "☀️", "正在晒太阳"),
  EncounterMood("sleep", "💤", "睡大觉勿扰"),
  EncounterMood("walk", "🐾", "巡逻散步中"),
  EncounterMood("eat", "🥣", "正在干饭"),
)

data class CatLiveStatus(
  val catId: String,
  val date: String,
  val feedCount: Int,
  val feedTarget: Int = 3,
  val lastFeedAt: Long = 0L,
  val encounterAt: Long = 0L,
  val moodText: String = "",
  val spot: String = "",
) {
  val isFull: Boolean get() = feedCount >= feedTarget
  val feedProgress: Float get() = (feedCount.toFloat() / feedTarget.toFloat()).coerceIn(0f, 1f)
  val isLive: Boolean get() = encounterAt > 0L && (System.currentTimeMillis() - encounterAt) <= 30 * 60 * 1000L

  fun encounterAgoText(): String = formatAgo(encounterAt)

  fun feedHintText(): String = when {
    isFull -> "今日干饭已达标，摸摸头就好，别喂撑啦"
    feedCount > 0 -> {
      val ago = formatAgo(lastFeedAt)
      "今日已投喂 $feedCount/$feedTarget 次${if (ago.isNotEmpty()) "，$ago 刚吃过" else ""}"
    }
    else -> "今天还没人记录投喂，可以适当加餐"
  }
}

enum class ZoneSafetyLevel(val label: String) {
  SAFE("爽区"),
  CAUTION("看心情"),
  DANGER("雷区"),
  NEUTRAL("待探索"),
}

data class PettingZoneStat(
  val key: String,
  val name: String,
  val xFraction: Float,
  val yFraction: Float,
  val safeVotes: Int,
  val dangerVotes: Int,
  val myVote: String = "",
) {
  val total: Int get() = safeVotes + dangerVotes
  val safePct: Int get() = if (total > 0) (safeVotes * 100 / total) else 0
  val dangerPct: Int get() = if (total > 0) (100 - safePct) else 0

  val level: ZoneSafetyLevel
    get() = when {
      total == 0 -> ZoneSafetyLevel.NEUTRAL
      safePct >= 65 -> ZoneSafetyLevel.SAFE
      dangerPct >= 60 -> ZoneSafetyLevel.DANGER
      else -> ZoneSafetyLevel.CAUTION
    }

  val tipText: String
    get() = when (level) {
      ZoneSafetyLevel.SAFE -> "$safePct% 猫友觉得这里很享受，放心轻摸"
      ZoneSafetyLevel.DANGER -> "$dangerPct% 猫友警告容易挨抓/轻啃，谨慎下手"
      ZoneSafetyLevel.CAUTION -> "好评 $safePct%，建议先试探两下再继续"
      ZoneSafetyLevel.NEUTRAL -> "还没有猫友投票，快来分享手感"
    }
}

data class PettingHeatmapData(
  val catId: String,
  val zones: List<PettingZoneStat>,
) {
  val summaryText: String
    get() {
      val bestSafe = zones.filter { it.total >= 2 && it.level == ZoneSafetyLevel.SAFE }.maxByOrNull { it.safePct }
      val worstDanger = zones.filter { it.total >= 2 && it.level == ZoneSafetyLevel.DANGER }.maxByOrNull { it.dangerPct }
      val parts = buildList {
        if (bestSafe != null) add("${bestSafe.name} ${bestSafe.safePct}% 爽区")
        if (worstDanger != null) add("${worstDanger.name} ${worstDanger.dangerPct}% 雷区")
      }
      return if (parts.isNotEmpty()) parts.joinToString(" · ") else "点点猫咪身体，一起画出撸猫攻略"
    }
}

data class FirstMeetTicket(
  val catId: String,
  val catName: String,
  @param:DrawableRes val photoRes: Int,
  val spot: String,
  val character: String,
  val meetDate: String,
  val serialNo: Int,
  val quote: String,
  val createdAt: Long,
) {
  val serialText: String get() = "NO.${serialNo.toString().padStart(4, '0')}"
}

fun formatAgo(ts: Long): String {
  if (ts <= 0L) return ""
  val diffMin = ((System.currentTimeMillis() - ts) / 60000L).coerceAtLeast(0L)
  return when {
    diffMin < 1 -> "刚刚"
    diffMin < 60 -> "${diffMin}分钟前"
    diffMin < 60 * 24 -> "${diffMin / 60}小时前"
    else -> "${diffMin / (60 * 24)}天前"
  }
}
