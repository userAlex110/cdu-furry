package com.example.duxingmaopu

import android.graphics.Bitmap
import android.media.ExifInterface
import android.net.Uri
import androidx.test.platform.app.InstrumentationRegistry
import com.example.duxingmaopu.data.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class CampusTest {
  private val context = InstrumentationRegistry.getInstrumentation().targetContext
  private val campus = Campus(context)

  @Test fun boundaryAndLandmarks() {
    assertNull(campus.locate(0.0,0.0))
    assertNull(campus.locate(30.660,104.182))
    assertNull(campus.locate(Double.NaN,Double.NaN))
    for (p in sites) {
      val result = requireNotNull(campus.locate(30.663-p.y/110870.0,104.175+p.x/95850.0))
      assertEquals(p.nx,result.nx,.00001f)
      assertEquals(p.ny,result.ny,.00001f)
    }
  }

  @Test fun buildingLookup() {
    for (place in campus.choices) {
      assertNotNull(place.name,campus.locate(30.663-place.y/110870.0,104.175+place.x/95850.0))
    }
    for(n in 1..20) assertTrue(campus.places.any { it.name=="${n}栋" })
    for(n in 1..18) assertTrue(campus.places.any { it.name=="${n}教" })
    assertEquals("12栋附近",campus.locate(30.65684,104.18862)?.name)
    assertEquals("20栋",campus.nearest(1770f,156f)?.name)
    assertEquals("20栋",campus.nearest(1770f,244f)?.name)
    assertTrue(campus.choices.any { it.name=="20栋A" })
  }

  @Test fun photoGpsAndRotation() {
    val file = File.createTempFile("test",".jpg",context.cacheDir)
    try {
      file.outputStream().use { Bitmap.createBitmap(80,40,Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG,90,it) }
      val plain = campus.importPhoto(context,Uri.fromFile(file),null)
      File(plain.path).delete()
      assertNull(plain.site)
      ExifInterface(file.path).apply {
        setAttribute(ExifInterface.TAG_GPS_LATITUDE,"30/1,39/1,28/1")
        setAttribute(ExifInterface.TAG_GPS_LATITUDE_REF,"N")
        setAttribute(ExifInterface.TAG_GPS_LONGITUDE,"104/1,11/1,336/10")
        setAttribute(ExifInterface.TAG_GPS_LONGITUDE_REF,"E")
        setAttribute(ExifInterface.TAG_ORIENTATION,"6")
        saveAttributes()
      }
      val photo = campus.importPhoto(context,Uri.fromFile(file),null)
      try {
        assertTrue(photo.site?.name?.contains("图书馆")==true)
        assertEquals(.5f,photo.ratio,.001f)
        assertFalse(ExifInterface(photo.path).getLatLong(FloatArray(2)))
      } finally { File(photo.path).delete() }
    } finally { file.delete() }
  }
}
