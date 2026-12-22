package com.example.duxingmaopu.ui.screens

import android.graphics.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.duxingmaopu.data.Campus
import com.example.duxingmaopu.data.Feature
import kotlin.math.*

private class Shape(val f: Feature) {
  val path = Path().apply {
    val p = f.points
    if (f.kind == 7) {
      for (i in p.indices step 2) addCircle(p[i],p[i+1],7f + i%5,Path.Direction.CW)
    } else {
      moveTo(p[0],p[1])
      for (i in 2 until p.size step 2) lineTo(p[i],p[i+1])
      if (f.kind !in 2..3) close()
    }
  }
  val bounds = RectF().also { path.computeBounds(it,true) }
  // Windows follow the actual southern and eastern edges of each footprint.
  val windows = Path().apply {
    if (f.kind == 4) {
      val p = f.points
      for (i in 2 until p.size step 2) {
        val dx = p[i]-p[i-2]
        val dy = p[i+1]-p[i-1]
        val count = (hypot(dx,dy)/10).toInt()
        for (j in 0 until count) {
          val x = p[i-2]+dx*(j+.5f)/count
          val y = p[i-1]+dy*(j+.5f)/count
          addRoundRect(x-1,y-7,x+3,y-2,1f,1f,Path.Direction.CW)
        }
      }
    }
  }
}

private class Atlas(campus: Campus) {
  val shapes = campus.features.sortedBy { when(it.kind) { 4->10; 7->9; else->it.kind } }.map(::Shape)
  val brush = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    strokeJoin=Paint.Join.ROUND
    strokeCap=Paint.Cap.ROUND
  }
  val label = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    textAlign=Paint.Align.CENTER
    typeface=Typeface.DEFAULT_BOLD
    strokeJoin=Paint.Join.ROUND
  }
  val rounded = CornerPathEffect(3f)
  fun ink(rgb:Int, width:Float=0f) = brush.apply {
    color=rgb or Color.BLACK
    style=if(width>0) Paint.Style.STROKE else Paint.Style.FILL
    strokeWidth=width
  }

  fun draw(c:android.graphics.Canvas, view:RectF, detail:Boolean) {
    for (shape in shapes) {
      val b=shape.bounds
      if (!RectF.intersects(b,view)) continue
      val f=shape.f
      val path=shape.path
      val x=b.centerX()
      val y=b.centerY()
      fun layer(rgb:Int, w:Float=0f, dx:Float=0f, dy:Float=0f) {
        c.save()
        c.translate(dx,dy)
        c.drawPath(path,ink(rgb,w))
        c.restore()
      }
      when(f.kind) {
        0 -> { layer(0xE4EDCE); layer(0xCADDB9,3f) }
        1 -> if (f.name=="green") layer(0xBDDEAB) else {
          layer(0xB3D4B6,10f)
          layer(0xFFF5D5,5f)
          layer(0x94D4DA)
          c.save()
          c.clipPath(path)
          for(i in -4..4) for(j in -3..3) {
            val a=x+i*36f+(j%2)*16f
            val h=y+j*30f
            c.drawArc(a,h,a+9,h+5,0f,180f,false,ink(0xD4F5ED,1.6f))
            c.drawArc(a+9,h,a+18,h+5,0f,180f,false,brush)
          }
          c.restore()
        }
        2,3 -> {
          val w=if(f.kind==2) 14f else 6f
          layer(0xDBDCC1,w+2)
          layer(0xFFFBEF,w)
        }
        6 -> {
          layer(0xFFF4DB,5f)
          layer(0xE99E82)
          for (i in listOf(4f,9f,14f)) c.drawRoundRect(b.left+i,b.top+i,b.right-i,b.bottom-i,41-i,41-i,ink(0xFFF1D9,1f))
          c.drawRoundRect(x-25,y-64,x+25,y+64,24f,24f,ink(0x92C59B))
          c.drawRect(x-20,y-44,x+20,y+44,ink(0xFFF6DE,1.5f))
          c.drawLine(x-20,y,x+20,y,brush)
          c.drawCircle(x,y,9f,brush)
        }
        7 -> {
          layer(0xA8C995,dx=2f,dy=3f)
          layer(0x82B685)
          layer(0xABD18F,dy=-3f)
          if(detail) for (i in f.points.indices step 2)
            c.drawCircle(f.points[i]-2,f.points[i+1]-6,3.3f,ink(if(i%8==0) 0xFFE1AB else 0xD4E9A9))
        }
        8 -> layer(0xE6E6AD)
        4 -> {
          val roof=when {
            f.name.endsWith("栋") -> 0xF4AC76
            f.name.endsWith("教") -> 0xA6BED5
            f.name.endsWith("食堂") -> 0xE68363
            f.name.endsWith("馆") -> 0x79BDB4
            else -> 0xC5AED3
          }
          brush.pathEffect=rounded
          layer(0xB4C79E,dx=4f,dy=4f)
          layer(0xAD7957,3f)
          layer(0xFFE2AE)
          for (i in 1..4) layer(0xFFE6B8,dy=-i*2f)
          if(detail) c.drawPath(shape.windows,ink(0x876754))
          layer(0xB37C5E,5f,dy=-10f)
          layer(0xFFFAE8,3f,dy=-10f)
          layer(roof,dy=-10f)
          c.save()
          c.translate(0f,-10f)
          c.clipPath(path)
          c.drawPath(path,ink(0xFFF1D8,5f))
          if(detail) {
            val ridge=ink(0xFFFFFF,1.6f).apply { alpha=120 }
            c.drawPath(path,ink(0xFFFFFF,11f).apply { alpha=42 })
            ridge.strokeWidth=1.6f
            ridge.alpha=140
            c.drawLine(b.left,y,b.right,y,ridge)
            for(i in 0 until (b.width()/12).toInt()) {
              val u=b.left+6+i*12f
              c.drawLine(u,b.top,u+5,y,ink(0xFFFFFF,1f).apply { alpha=90 })
              c.drawLine(u+5,y,u,b.bottom,brush)
            }
            if(f.name=="图书馆") {
              c.drawRoundRect(x-20,y-20,x+20,y+20,4f,4f,ink(0xE0F4E5))
              c.drawRoundRect(x-15,y-15,x+15,y+15,3f,3f,ink(0x508F9C))
              c.drawLine(x-12,y,x+12,y,ink(0xD4F6EF,2f))
              c.drawLine(x,y-12,x,y+12,brush)
            }
          }
          c.restore()
          brush.pathEffect=null
        }
      }
    }
  }
}

@Composable
internal fun CampusLayer(campus:Campus,origin:Offset,pixels:Float) {
  val atlas=remember(campus) { Atlas(campus) }
  val places=remember(campus) {
    campus.places.sortedBy { when(it.name) {
      "图书馆","博物馆","鹿鸣湖","鹤鸣湖","第一运动场","大运广场" -> 0
      else -> if(it.name.endsWith("栋") || it.name.endsWith("教")) 1 else 2
    } }
  }
  Canvas(Modifier.fillMaxSize()) {
    val c=drawContext.canvas.nativeCanvas
    val level=pixels/density
    c.save()
    c.translate(origin.x,origin.y)
    c.scale(pixels,pixels)
    atlas.draw(c,RectF(-origin.x/pixels-20,-origin.y/pixels-20,
      (size.width-origin.x)/pixels+20,(size.height-origin.y)/pixels+20),level>.34f)
    c.restore()
    val paint=atlas.label
    paint.textSize=if(level>.8f) 12.sp.toPx() else 10.sp.toPx()
    val boxes=mutableListOf<RectF>()
    for((index,site) in places.withIndex()) {
      if(level<.26f && index>=6) break
      val x=origin.x+site.x*pixels
      val y=origin.y+site.y*pixels+16.dp.toPx()
      if(x !in 0f..size.width || y !in 0f..size.height) continue
      val half=paint.measureText(site.name)/2+3.dp.toPx()
      val rect=RectF(x-half,y-paint.textSize,x+half,y+4.dp.toPx())
      if(boxes.any { RectF.intersects(it,rect) }) continue
      boxes.add(rect)
      paint.style=Paint.Style.STROKE
      paint.strokeWidth=3.dp.toPx()
      paint.color=0xFFFFFCF1.toInt()
      c.drawText(site.name,x,y,paint)
      paint.style=Paint.Style.FILL
      paint.color=0xFF544338.toInt()
      c.drawText(site.name,x,y,paint)
    }
  }
}
