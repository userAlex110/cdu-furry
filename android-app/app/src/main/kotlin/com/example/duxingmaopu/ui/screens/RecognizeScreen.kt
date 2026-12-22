package com.example.duxingmaopu.ui.screens

import android.Manifest.permission.*
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.location.LocationManagerCompat
import com.example.duxingmaopu.data.*
import com.example.duxingmaopu.ui.theme.CreamColors
import java.io.File
import kotlinx.coroutines.*

class PhotoActions(val album: (String?) -> Unit, val camera: () -> Unit)

internal suspend fun currentFix(context: Context): Location? {
  if (context.checkSelfPermission(ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
    context.checkSelfPermission(ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) return null
  val manager = context.getSystemService(LocationManager::class.java)
  val providers = listOf("gps","fused","network").filter {
    runCatching { manager.isProviderEnabled(it) }.getOrDefault(false)
  }
  if (providers.isEmpty()) return null
  return withTimeoutOrNull(9000) {
    coroutineScope {
      val fixes = kotlinx.coroutines.channels.Channel<Location?>(providers.size)
      val requests = providers.map { provider ->
        launch {
          val result = try {
            suspendCancellableCoroutine<Location?> { continuation ->
              val signal = android.os.CancellationSignal()
              continuation.invokeOnCancellation { signal.cancel() }
              LocationManagerCompat.getCurrentLocation(manager,provider,signal,
                ContextCompat.getMainExecutor(context)) { continuation.resumeWith(Result.success(it)) }
            }
          } catch (e:CancellationException) { throw e }
          catch (e:Exception) { null }
          fixes.send(result)
        }
      }
      try {
        var best:Location? = null
        for (i in providers.indices) {
          val fix=fixes.receive() ?: continue
          if (!fix.hasAccuracy() || android.os.SystemClock.elapsedRealtimeNanos()-fix.elapsedRealtimeNanos !in 0..90000000000L) continue
          if(best==null || fix.accuracy<best.accuracy) best=fix
          if(fix.accuracy<=35f) break
        }
        best
      } finally {
        requests.forEach { it.cancel() }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberPhotoActions(campus: Campus, cats: List<CampusCat>, save: (String,ImportedPhoto) -> Unit): PhotoActions {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var target by rememberSaveable { mutableStateOf<String?>(null) }
  var pending by rememberSaveable { mutableStateOf<Uri?>(null) }
  var draft by remember { mutableStateOf<ImportedPhoto?>(null) }
  var busy by remember { mutableStateOf(false) }
  val capture = remember { File(context.cacheDir,"capture/photo.jpg").apply { parentFile?.mkdirs() } }
  val cameraUri = remember { FileProvider.getUriForFile(context,context.packageName+".capture",capture) }

  fun read(uri: Uri, camera: Boolean = false) {
    pending = null
    busy = true
    scope.launch {
      try {
        val fix = if (camera) runCatching { currentFix(context) }.getOrNull() else null
        draft = withContext(Dispatchers.IO) { campus.importPhoto(context,uri,fix) }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Toast.makeText(context,"无法读取照片，请重新选择",Toast.LENGTH_LONG).show()
      } finally {
        if (camera) capture.delete()
        busy = false
      }
    }
  }

  val mediaPermission = rememberLauncherForActivityResult(RequestPermission()) { pending?.let { read(it) } }
  val album = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
    if (uri != null) {
      if (Build.VERSION.SDK_INT >= 29 && context.checkSelfPermission(ACCESS_MEDIA_LOCATION) != PackageManager.PERMISSION_GRANTED) {
        pending = uri
        mediaPermission.launch(ACCESS_MEDIA_LOCATION)
      } else read(uri)
    }
  }
  val original = rememberLauncherForActivityResult(OpenDocument()) { uri ->
    if (uri != null) {
      draft?.let { File(it.path).delete() }
      draft = null
      read(uri)
    }
  }
  val camera = rememberLauncherForActivityResult(TakePicture()) { ok ->
    if (ok) read(cameraUri,true) else capture.delete()
  }
  fun shoot() {
    capture.delete()
    runCatching { camera.launch(cameraUri) }.onFailure {
      Toast.makeText(context,"没有可用的系统相机",Toast.LENGTH_SHORT).show()
    }
  }
  val permission = rememberLauncherForActivityResult(RequestMultiplePermissions()) { shoot() }

  if (busy) AlertDialog(onDismissRequest={},confirmButton={},text={ Text("正在读取照片和拍摄位置…") })
  draft?.let { photo ->
    fun discard() { File(photo.path).delete(); draft = null }
    var picker by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf(target) }
    val locate=locateAction(campus) { point -> draft=photo.manual(point).copy(source="当前位置") }
    ModalBottomSheet(onDismissRequest={ discard() },containerColor=CreamColors.Background,
      sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true)) {
      Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal=18.dp).navigationBarsPadding(),
        verticalArrangement=Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
          Text("记录这次偶遇",Modifier.weight(1f),fontSize=21.sp,fontWeight=FontWeight.Bold)
          IconButton(onClick={ discard() }) { Icon(Icons.Rounded.Close,"取消") }
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color.White).padding(10.dp),
          verticalAlignment=Alignment.CenterVertically) {
          Image(photo.bitmap.asImageBitmap(),"照片预览",Modifier.size(108.dp,142.dp)
            .clip(RoundedCornerShape(16.dp)).clickable { original.launch(arrayOf("image/*")) },contentScale=ContentScale.Crop)
          Column(Modifier.padding(start=12.dp).weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp)) {
            Text(photo.site?.let { photo.source } ?: if(photo.lat!=null) "校外照片" else "照片未带位置",
              fontSize=12.sp,color=CreamColors.InkSecondary)
            Row(Modifier.fillMaxWidth().clickable { picker=true }.padding(vertical=5.dp),verticalAlignment=Alignment.CenterVertically) {
              Text(photo.site?.name ?: "选择楼栋或地点",Modifier.weight(1f),fontWeight=FontWeight.Bold,fontSize=15.sp)
              Icon(Icons.Rounded.ChevronRight,"选择地点",Modifier.size(18.dp))
            }
            Row(Modifier.clip(RoundedCornerShape(14.dp)).background(CreamColors.SageGreenBg)
              .clickable { locate() }.padding(9.dp),verticalAlignment=Alignment.CenterVertically) {
              Icon(Icons.Rounded.MyLocation,null,Modifier.size(16.dp),tint=CreamColors.SageGreenDark)
              Text("  用当前位置",color=CreamColors.SageGreenDark,fontSize=13.sp)
            }
            if(photo.site!=null) Text("移除地点",Modifier.clickable {
              draft=photo.copy(site=null,lat=null,lon=null) },fontSize=12.sp,color=CreamColors.InkSecondary)
            else Text("从文件选原图",Modifier.clickable { original.launch(arrayOf("image/*")) },
              fontSize=12.sp,color=CreamColors.PrimaryText)
          }
        }
        Text("遇见了谁？",fontWeight=FontWeight.Bold,fontSize=16.sp)
        cats.chunked(4).forEach { group ->
          Row(Modifier.fillMaxWidth()) {
            group.forEach { cat ->
              val active=selected==cat.id
              Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).clickable { selected=cat.id },
                horizontalAlignment=Alignment.CenterHorizontally) {
                Image(painterResource(cat.photoRes),cat.name,Modifier.size(55.dp)
                  .border(3.dp,if(active) CreamColors.PrimaryDeep else Color.Transparent,CircleShape)
                  .padding(4.dp).clip(CircleShape),contentScale=ContentScale.Crop)
                Text(if(active) "✓ "+cat.name else cat.name,fontSize=13.sp,
                  color=if(active) CreamColors.PrimaryText else CreamColors.InkSecondary)
              }
            }
          }
        }
        Text("保存后更新本机封面，地点可留空",fontSize=12.sp,color=CreamColors.InkSecondary)
        Button(onClick={ selected?.let { draft=null;save(it,photo) } },enabled=selected!=null,
          modifier=Modifier.fillMaxWidth().height(50.dp),colors=ButtonDefaults.buttonColors(containerColor=CreamColors.PrimaryText)) {
          Text(selected?.let { "保存到"+cats.first { c -> c.id==it }.name+"的档案" } ?: "请先选择猫咪")
        }
        Spacer(Modifier.height(6.dp))
      }
    }
    if(picker) PlacePicker(campus,{ picker=false }) { draft=photo.manual(it);picker=false }
  }
  return PhotoActions(album = {
    target = it
    album.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
  }, camera = {
    target = null
    if (context.checkSelfPermission(ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED) shoot()
    else permission.launch(arrayOf(ACCESS_COARSE_LOCATION,ACCESS_FINE_LOCATION))
  })
}
