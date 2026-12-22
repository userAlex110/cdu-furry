package com.example.duxingmaopu.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.duxingmaopu.data.CampusCat
import com.example.duxingmaopu.data.MaopuUiState
import com.example.duxingmaopu.ui.theme.CreamColors
import kotlinx.coroutines.delay

private data class CatMatch(val cat: CampusCat, val confidence: Int)

@Composable
fun RecognizeScreen(
  uiState: MaopuUiState,
  onSelectCat: (CampusCat) -> Unit,
  onUnlockTicket: (String) -> Unit,
) {
  val context = LocalContext.current
  var capturedBitmap by remember { mutableStateOf<Bitmap?>(null) }
  var scanning by remember { mutableStateOf(false) }
  var matches by remember { mutableStateOf<List<CatMatch>>(emptyList()) }

  // 根据图片主色调快速匹配演示候选猫（接入云端 YOLO catFace 后可直接替换为网络请求）
  fun computeDemoMatches(bmp: Bitmap): List<CatMatch> {
    val cx = bmp.width / 2
    val cy = bmp.height / 2
    val pixel = bmp.getPixel(cx.coerceAtLeast(0), cy.coerceAtLeast(0))
    val r = (pixel shr 16) and 0xFF
    val g = (pixel shr 8) and 0xFF
    val b = pixel and 0xFF
    val preferredColour = when {
      r > 180 && g > 180 && b > 180 -> "白猫"
      r < 75 && g < 75 && b < 75 -> "黑猫"
      r > g + 25 && g > b -> "橘猫"
      else -> "三花"
    }
    val sorted = uiState.cats.sortedByDescending {
      when (it.colour) {
        preferredColour -> 100
        "橘白" -> 60
        else -> (it.popularity % 40)
      }
    }
    val probs = listOf(91, 6, 3)
    return sorted.take(3).mapIndexed { i, cat -> CatMatch(cat, probs.getOrElse(i) { 2 }) }
  }

  LaunchedEffect(capturedBitmap) {
    val bmp = capturedBitmap ?: return@LaunchedEffect
    scanning = true
    matches = emptyList()
    delay(650)
    matches = computeDemoMatches(bmp)
    scanning = false
  }

  val cameraLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.TakePicturePreview()
  ) { bmp ->
    if (bmp != null) capturedBitmap = bmp
  }

  val galleryLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri ->
    if (uri != null) {
      runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
          BitmapFactory.decodeStream(stream)
        }
      }.getOrNull()?.let { capturedBitmap = it }
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(CreamColors.Background)
      .statusBarsPadding()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 20.dp)
      .padding(bottom = 112.dp)
  ) {
    Spacer(Modifier.height(14.dp))
    Text("拍照识猫", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = CreamColors.InkMain)
    Text("拍一张或从相册选一张，立刻认出它是哪只校园小猫", fontSize = 12.sp, color = CreamColors.InkMuted)

    Spacer(Modifier.height(18.dp))

    // 拍立得奶油相框预览区
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .height(260.dp),
      shape = RoundedCornerShape(30.dp),
      color = CreamColors.Surface,
      border = BorderStroke(1.dp, CreamColors.Border),
      shadowElevation = 3.dp,
    ) {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val bmp = capturedBitmap
        if (bmp != null) {
          Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = "待识别猫咪照片",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
          if (scanning) {
            Box(
              modifier = Modifier
                .fillMaxSize()
                .background(Color(0x883D312A)),
              contentAlignment = Alignment.Center,
            ) {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = CreamColors.Primary, strokeWidth = 3.dp)
                Spacer(Modifier.height(12.dp))
                Text("正在翻阅猫谱比对花纹…", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
              }
            }
          }
        } else {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp),
          ) {
            Box(
              modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .background(CreamColors.PrimaryLight),
              contentAlignment = Alignment.Center,
            ) {
              Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = CreamColors.PrimaryDeep, modifier = Modifier.size(32.dp))
            }
            Spacer(Modifier.height(14.dp))
            Text("对准校园里偶遇的小猫拍一张", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = CreamColors.InkMain)
            Spacer(Modifier.height(6.dp))
            Text(
              "识别成功后可直接进入档案，或一键解锁它的「初见纪念票根」",
              fontSize = 12.sp,
              color = CreamColors.InkMuted,
              textAlign = TextAlign.Center,
            )
          }
        }
      }
    }

    Spacer(Modifier.height(16.dp))

    // 双操作按钮：调用系统相机 + 从相册选择
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      Button(
        onClick = { cameraLauncher.launch(null) },
        modifier = Modifier
          .weight(1f)
          .height(50.dp),
        shape = RoundedCornerShape(999.dp),
        colors = ButtonDefaults.buttonColors(containerColor = CreamColors.Primary, contentColor = Color.White),
      ) {
        Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("拍一张识猫", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
      }

      Surface(
        modifier = Modifier
          .weight(1f)
          .height(50.dp)
          .clip(RoundedCornerShape(999.dp))
          .clickable {
            galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
          },
        shape = RoundedCornerShape(999.dp),
        color = CreamColors.Surface,
        border = BorderStroke(1.dp, CreamColors.Border),
      ) {
        Row(
          modifier = Modifier.fillMaxSize(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
        ) {
          Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = CreamColors.PrimaryText, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("相册选图", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = CreamColors.PrimaryText)
        }
      }
    }

    // 识别结果候选卡片
    if (matches.isNotEmpty()) {
      Spacer(Modifier.height(22.dp))
      Text("最像这几只校园小猫", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = CreamColors.InkMain)
      Spacer(Modifier.height(10.dp))

      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        matches.forEachIndexed { idx, match ->
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(24.dp))
              .clickable { onSelectCat(match.cat) },
            shape = RoundedCornerShape(24.dp),
            color = CreamColors.Surface,
            border = BorderStroke(1.dp, if (idx == 0) CreamColors.Primary else CreamColors.Border),
            shadowElevation = if (idx == 0) 4.dp else 1.dp,
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Image(
                painter = painterResource(id = match.cat.photoRes),
                contentDescription = match.cat.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                  .size(58.dp)
                  .clip(RoundedCornerShape(18.dp)),
              )
              Spacer(Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  Text(match.cat.name, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = CreamColors.InkMain)
                  Text(
                    "相似度 ${match.confidence}%",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (idx == 0) CreamColors.SageGreenDark else CreamColors.InkMuted,
                  )
                }
                Spacer(Modifier.height(3.dp))
                Text("${match.cat.area} · ${match.cat.character}", fontSize = 12.sp, color = CreamColors.InkSecondary)
              }

              Surface(
                modifier = Modifier
                  .clip(RoundedCornerShape(999.dp))
                  .clickable { onUnlockTicket(match.cat.id) },
                shape = RoundedCornerShape(999.dp),
                color = CreamColors.PrimaryLight,
              ) {
                Text(
                  "🎫 领票根",
                  fontSize = 11.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = CreamColors.PrimaryText,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}
