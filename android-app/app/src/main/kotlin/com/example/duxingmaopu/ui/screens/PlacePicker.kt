package com.example.duxingmaopu.ui.screens

import android.Manifest.permission.*
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.duxingmaopu.data.*
import com.example.duxingmaopu.ui.theme.CreamColors
import kotlinx.coroutines.*

@Composable
internal fun locateAction(campus:Campus, found:(Site)->Unit): ()->Unit {
  val context=LocalContext.current
  val scope=rememberCoroutineScope()
  val latest by rememberUpdatedState(found)
  var busy by remember { mutableStateOf(false) }
  fun hint(text:String) = Toast.makeText(context,text,Toast.LENGTH_LONG).show()
  fun locate() {
    if(busy) return
    busy=true
    scope.launch {
      try {
        val fix=currentFix(context)
        when {
          fix==null -> hint("未能定位，请打开手机定位或手动选楼栋")
          !fix.hasAccuracy() || fix.accuracy>80 -> hint("定位精度不足，请到室外重试或手动选楼栋")
          android.os.SystemClock.elapsedRealtimeNanos()-fix.elapsedRealtimeNanos !in 0..90000000000L -> hint("位置已过期，请重试")
          else -> {
            val point=campus.locate(fix.latitude,fix.longitude)
            if(point==null) hint("当前位置在成大校区范围外")
            else latest(point)
          }
        }
      } catch(e:CancellationException) { throw e }
      catch(e:Exception) { hint("暂时无法定位，可手动选楼栋") }
      finally { busy=false }
    }
  }
  val permission=rememberLauncherForActivityResult(RequestMultiplePermissions()) {
    if(it.values.any { granted -> granted }) locate() else hint("没有定位权限，可手动选择地点")
  }
  if(busy) Dialog(onDismissRequest={}) {
    Surface(shape=RoundedCornerShape(22.dp),color=CreamColors.Background) {
      Row(Modifier.padding(22.dp),verticalAlignment=Alignment.CenterVertically) {
        CircularProgressIndicator(Modifier.size(20.dp),strokeWidth=2.dp)
        Text("  正在获取当前位置…")
      }
    }
  }
  return {
    if(context.checkSelfPermission(ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED) locate()
    else permission.launch(arrayOf(ACCESS_COARSE_LOCATION,ACCESS_FINE_LOCATION))
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlacePicker(campus:Campus, dismiss:()->Unit, select:(Site)->Unit) {
  var query by remember { mutableStateOf("") }
  val list=remember(query) {
    val key=query.trim().replace("宿舍","栋").replace("号教学楼","教")
    campus.choices.filter { it.name.contains(key,true) || it.name.replace("栋","").contains(key,true) }
      .sortedByDescending { it.name.startsWith(key,true) }
  }
  ModalBottomSheet(onDismissRequest=dismiss,containerColor=CreamColors.Background,
    sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true)) {
    Column(Modifier.padding(horizontal=20.dp).imePadding()) {
      OutlinedTextField(query,{query=it},modifier=Modifier.fillMaxWidth(),singleLine=true,
        shape=RoundedCornerShape(18.dp),placeholder={ Text("搜楼栋或地名，如 12栋、20A") },
        leadingIcon={ Icon(Icons.Rounded.Search,null) })
      LazyColumn(Modifier.fillMaxWidth().heightIn(max=410.dp).navigationBarsPadding()) {
        if(list.isEmpty()) item { Text("未找到地点，试试楼号",Modifier.padding(20.dp)) }
        items(list) { place ->
          Row(Modifier.fillMaxWidth().clickable { select(place) }.padding(vertical=14.dp),
            verticalAlignment=Alignment.CenterVertically) {
            Icon(Icons.Rounded.Place,null,tint=CreamColors.PrimaryDeep)
            Text(place.name,Modifier.padding(start=10.dp).weight(1f))
            if("栋" in place.name) Text("学生宿舍",color=CreamColors.InkSecondary)
            else if(place.name.endsWith("教")) Text("教学楼",color=CreamColors.InkSecondary)
          }
        }
      }
    }
  }
}
