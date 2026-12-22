package com.example.duxingmaopu.data

import android.content.Context
import kotlin.math.hypot

// Local metre grid, north up. Keep projection in sync with tools/campus.py.
data class Site(val name: String, val x: Float, val y: Float) {
  val nx get() = x / 2400f
  val ny get() = y / 1600f
}

val sites = listOf(
  Site("图书馆", 1694f, 620f), Site("嘤鸣湖·博物馆", 1090f, 1130f),
  Site("鹿鸣湖", 2100f, 245f), Site("大运广场", 1690f, 710f),
  Site("第一运动场", 1490f, 1150f), Site("一食堂", 1340f, 970f),
  Site("鹤鸣湖", 470f, 1390f), Site("五食堂", 1320f, 480f),
)

class Feature(val kind: Int, val name: String, val points: FloatArray) {
  private val xs = points.indices.step(2).map { points[it] }
  private val ys = points.indices.step(2).map { points[it+1] }
  val center = Site(name, (xs.min()+xs.max())/2, (ys.min()+ys.max())/2)

  fun contains(x: Float, y: Float): Boolean {
    var inside = false
    var j = xs.lastIndex
    for (i in xs.indices) {
      if ((ys[i] > y) != (ys[j] > y) &&
        x < (xs[j]-xs[i]) * (y-ys[i]) / (ys[j]-ys[i]) + xs[i]) inside = !inside
      j = i
    }
    return inside
  }
}

class Campus(context: Context) {
  val features = context.assets.open("campus.txt").bufferedReader().useLines { lines ->
    lines.map { line ->
      val (kind, name, coordinates) = line.split('|')
      Feature(kind.toInt(), name, coordinates.split(' ').map { it.toFloat() }.toFloatArray())
    }.toList()
  }
  val places = features.filter { it.name.isNotBlank() && it.name != "green" && it.kind != 8 }
    .map {
      when (it.name) {
        "12教", "13教" -> it.center.copy(y = 592f)
        else -> it.center
      }
    }.groupBy { it.name }.map { (name, group) ->
      Site(name, group.map { it.x }.average().toFloat(), group.map { it.y }.average().toFloat())
    }.sortedBy { it.name.removeSuffix("栋").toIntOrNull() ?: 100 }

  val choices = places.flatMap {
    if (it.name in listOf("19栋","20栋")) listOf(it, it.copy(name=it.name+"A"), it.copy(name=it.name+"B"))
    else listOf(it)
  }

  fun nearest(x: Float, y: Float): Site? {
    // Shared courtyards are indexed by the parent dorm number.
    val building = features.firstOrNull { it.kind == 4 && it.name.endsWith("栋") && it.contains(x,y) }
    return building?.center ?: places.minByOrNull { hypot(x-it.x,y-it.y) }
      ?.takeIf { hypot(x-it.x,y-it.y) <= 100f }
  }

  fun locate(lat: Double, lon: Double): Site? {
    val x = ((lon - 104.175) * 95850).toFloat()
    val y = ((30.663 - lat) * 110870).toFloat()
    if (features.none { it.kind == 0 && it.contains(x,y) }) return null
    val closest = nearest(x,y)
    return Site(closest?.let { it.name + "附近" } ?: "十陵校区", x, y)
  }
}
