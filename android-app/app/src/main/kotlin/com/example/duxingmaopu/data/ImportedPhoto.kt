package com.example.duxingmaopu.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.location.Location
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.MediaStore
import java.io.File

data class ImportedPhoto(
  val path: String, val bitmap: Bitmap, val lat: Double?, val lon: Double?,
  val site: Site?, val source: String,
) {
  val ratio get() = bitmap.width.toFloat() / bitmap.height
  fun manual(place: Site) = copy(site=place, lat=30.663-place.y/110870.0,
    lon=104.175+place.x/95850.0, source="手动标记")
}

fun Campus.importPhoto(context: Context, uri: Uri, fix: Location?): ImportedPhoto {
  val resolver = context.contentResolver
  val gps = FloatArray(2)
  fun metadata(original: Uri) = runCatching {
    resolver.openInputStream(original)?.use { ExifInterface(it) }
  }.getOrNull()
  val exif = (if (Build.VERSION.SDK_INT >= 29 && uri.authority == "media")
    metadata(MediaStore.setRequireOriginal(uri)) else null) ?: metadata(uri)
  val embedded = exif?.getLatLong(gps) == true
  val recent = fix?.takeIf { it.hasAccuracy() && it.accuracy <= 80 &&
    SystemClock.elapsedRealtimeNanos() - it.elapsedRealtimeNanos in 0..90000000000L }
  val lat = if (embedded) gps[0].toDouble() else recent?.latitude
  val lon = if (embedded) gps[1].toDouble() else recent?.longitude
  val site = if (lat!=null && lon!=null) locate(lat,lon) else null
  val opts = BitmapFactory.Options().apply { inJustDecodeBounds=true }
  resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it,null,opts) }
  require(opts.outWidth > 0 && opts.outHeight > 0)
  opts.inJustDecodeBounds=false
  opts.inSampleSize=1
  while (maxOf(opts.outWidth,opts.outHeight)/opts.inSampleSize > 2400) opts.inSampleSize *= 2
  val raw = requireNotNull(resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it,null,opts) })
  val matrix = Matrix().apply {
    when (exif?.getAttributeInt(ExifInterface.TAG_ORIENTATION,1)) {
      2 -> setScale(-1f,1f)
      3 -> setRotate(180f)
      4 -> setScale(1f,-1f)
      5 -> { setRotate(90f); postScale(-1f,1f) }
      6 -> setRotate(90f)
      7 -> { setRotate(270f); postScale(-1f,1f) }
      8 -> setRotate(270f)
    }
  }
  val bitmap = Bitmap.createBitmap(raw,0,0,raw.width,raw.height,matrix,true)
  // Re-encode to avoid retaining private EXIF in the display file.
  val file = File.createTempFile("cat_", ".jpg", File(context.filesDir,"cat_photos").apply { mkdirs() })
  file.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.JPEG,94,it)) }
  return ImportedPhoto(file.path,bitmap,lat,lon,site,if (embedded) "照片定位" else "拍摄定位")
}
