package com.example.duxingmaopu.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.duxingmaopu.data.CampusCat
import com.example.duxingmaopu.data.CatLiveStatus
import com.example.duxingmaopu.data.MaopuUiState
import com.example.duxingmaopu.ui.components.CatLiveStatusCard
import com.example.duxingmaopu.ui.theme.CreamColors
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampusMapScreen(
  uiState: MaopuUiState,
  onSelectCatDetail: (CampusCat) -> Unit,
  onRecordEncounter: (String, String) -> Unit,
  onRecordFeeding: (String) -> Unit,
) {
  val haptic = LocalHapticFeedback.current
  var onlyLive by remember { mutableStateOf(false) }
  var selectedCat by remember { mutableStateOf<CampusCat?>(null) }

  var zoom by remember { mutableFloatStateOf(1f) }
  var panOffset by remember { mutableStateOf(Offset.Zero) }

  val visibleCats = remember(uiState.cats, uiState.liveMap, onlyLive) {
    if (!onlyLive) uiState.cats
    else uiState.cats.filter { uiState.liveMap[it.id]?.isLive == true }
  }
  val liveCount = uiState.liveMap.values.count { it.isLive }

  val pulseTransition = rememberInfiniteTransition(label = "mapHalo")
  val haloScale by pulseTransition.animateFloat(
    initialValue = 1f,
    targetValue = 1.48f,
    animationSpec = infiniteRepeatable(
      animation = tween(1400, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "haloScale",
  )
  val haloAlpha by pulseTransition.animateFloat(
    initialValue = 0.5f,
    targetValue = 0f,
    animationSpec = infiniteRepeatable(
      animation = tween(1400, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "haloAlpha",
  )

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color(0xFFF5EFE5))
  ) {
    // 可双指缩放 + 拖动的奶油手绘校园地图画布
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxSize()
        .pointerInput(Unit) {
          detectTransformGestures { _, pan, gestureZoom, _ ->
            val newZoom = (zoom * gestureZoom).coerceIn(1f, 2.2f)
            zoom = newZoom
            val maxPanX = size.width * (newZoom - 1f) * 0.55f
            val maxPanY = size.height * (newZoom - 1f) * 0.55f
            panOffset = Offset(
              x = (panOffset.x + pan.x).coerceIn(-maxPanX, maxPanX),
              y = (panOffset.y + pan.y).coerceIn(-maxPanY, maxPanY),
            )
          }
        }
        .graphicsLayer {
          scaleX = zoom
          scaleY = zoom
          translationX = panOffset.x
          translationY = panOffset.y
        }
    ) {
      val mapW = constraints.maxWidth.toFloat()
      val mapH = constraints.maxHeight.toFloat()

      // 手绘奶油校园底图（道路、湖泊、绿地、广场）
      Canvas(modifier = Modifier.fillMaxSize()) {
        // 温暖草地与湖泊
        drawRoundRect(
          color = Color(0xFFE7F0E4),
          topLeft = Offset(size.width * 0.08f, size.height * 0.14f),
          size = Size(size.width * 0.36f, size.height * 0.24f),
          cornerRadius = CornerRadius(48f, 48f),
        )
        drawRoundRect(
          color = Color(0xFFE7F0E4),
          topLeft = Offset(size.width * 0.54f, size.height * 0.26f),
          size = Size(size.width * 0.38f, size.height * 0.28f),
          cornerRadius = CornerRadius(52f, 52f),
        )
        drawRoundRect(
          color = Color(0xFFE9EFE2),
          topLeft = Offset(size.width * 0.12f, size.height * 0.58f),
          size = Size(size.width * 0.74f, size.height * 0.26f),
          cornerRadius = CornerRadius(56f, 56f),
        )
        // 园东湖柔和浅蓝
        drawOval(
          color = Color(0xFFDCEBF2),
          topLeft = Offset(size.width * 0.62f, size.height * 0.11f),
          size = Size(size.width * 0.28f, size.height * 0.14f),
        )

        // 校园林荫主干道
        val roadColor = Color(0xFFFFFBF4)
        val roadBorder = Color(0xFFE6D9C8)
        val mainRoad = Path().apply {
          moveTo(size.width * 0.15f, size.height * 0.08f)
          quadraticTo(size.width * 0.42f, size.height * 0.38f, size.width * 0.50f, size.height * 0.90f)
        }
        val crossRoad = Path().apply {
          moveTo(size.width * 0.05f, size.height * 0.48f)
          quadraticTo(size.width * 0.48f, size.height * 0.42f, size.width * 0.95f, size.height * 0.56f)
        }
        drawPath(mainRoad, roadBorder, style = Stroke(width = 34f, cap = StrokeCap.Round))
        drawPath(mainRoad, roadColor, style = Stroke(width = 26f, cap = StrokeCap.Round))
        drawPath(crossRoad, roadBorder, style = Stroke(width = 28f, cap = StrokeCap.Round))
        drawPath(crossRoad, roadColor, style = Stroke(width = 20f, cap = StrokeCap.Round))
      }

      // 校园地标轻水印
      LandmarkTag("园东湖", 0.74f, 0.16f, mapW, mapH)
      LandmarkTag("图书馆广场", 0.32f, 0.43f, mapW, mapH)
      LandmarkTag("法学院草坪", 0.72f, 0.39f, mapW, mapH)
      LandmarkTag("英东体育场", 0.78f, 0.72f, mapW, mapH)
      LandmarkTag("第一教学楼", 0.52f, 0.82f, mapW, mapH)

      // 猫猫定位头像图钉（30 分钟内偶遇的猫带绿色呼吸光圈！）
      visibleCats.forEach { cat ->
        val live = uiState.liveMap[cat.id]
        val isLive = live?.isLive == true

        Column(
          modifier = Modifier
            .offset {
              IntOffset(
                x = (mapW * cat.mapX - 44.dp.toPx()).roundToInt(),
                y = (mapH * cat.mapY - 36.dp.toPx()).roundToInt(),
              )
            }
            .clickable {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              selectedCat = cat
            },
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          // 顶部气泡标签
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (isLive) CreamColors.SageGreenBg else Color(0xFFFFFDF9),
            border = BorderStroke(1.dp, if (isLive) CreamColors.SageGreen else CreamColors.Border),
            shadowElevation = 3.dp,
          ) {
            Text(
              text = if (isLive) "✨ ${cat.name} · ${live!!.encounterAgoText()}" else cat.name,
              fontSize = 11.sp,
              fontWeight = FontWeight.SemiBold,
              color = if (isLive) CreamColors.SageGreenDark else CreamColors.PrimaryText,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }

          Spacer(Modifier.height(4.dp))

          // 圆形猫头像 + 呼吸光环
          Box(modifier = Modifier.size(50.dp), contentAlignment = Alignment.Center) {
            if (isLive) {
              Box(
                modifier = Modifier
                  .size(44.dp)
                  .scale(haloScale)
                  .clip(CircleShape)
                  .background(CreamColors.SageGreen.copy(alpha = haloAlpha))
              )
            }
            Image(
              painter = painterResource(id = cat.photoRes),
              contentDescription = cat.name,
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .border(
                  width = 2.5.dp,
                  color = if (isLive) CreamColors.SageGreen else Color.White,
                  shape = CircleShape,
                ),
            )
          }
        }
      }
    }

    // 顶部悬浮奶油筛选栏
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .statusBarsPadding()
        .padding(horizontal = 16.dp, vertical = 12.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color(0xF2FFFDF9),
        border = BorderStroke(1.dp, CreamColors.Border),
        shadowElevation = 4.dp,
      ) {
        Row(modifier = Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          MapFilterChip("全部 (${uiState.cats.size})", !onlyLive) { onlyLive = false }
          MapFilterChip("✨ 刚偶遇 ($liveCount)", onlyLive) { onlyLive = true }
        }
      }

      // 复位视角按钮
      Surface(
        modifier = Modifier
          .size(42.dp)
          .clip(CircleShape)
          .clickable {
            zoom = 1f
            panOffset = Offset.Zero
          },
        shape = CircleShape,
        color = Color(0xF2FFFDF9),
        border = BorderStroke(1.dp, CreamColors.Border),
        shadowElevation = 4.dp,
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(Icons.Rounded.MyLocation, contentDescription = "复位地图", tint = CreamColors.PrimaryText, modifier = Modifier.size(20.dp))
        }
      }
    }

    // 左下角轻提示
    Surface(
      modifier = Modifier
        .align(Alignment.BottomStart)
        .padding(start = 18.dp, bottom = 104.dp),
      shape = RoundedCornerShape(999.dp),
      color = Color(0xEBFFFDF9),
      border = BorderStroke(1.dp, CreamColors.Border),
      shadowElevation = 3.dp,
    ) {
      Text(
        "双指缩放地图 · 点猫咪头像直接打卡",
        fontSize = 11.sp,
        color = CreamColors.InkSecondary,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
      )
    }

    // 点击猫头像弹出的奶油底部抽屉（内嵌核心体验 1！）
    val current = selectedCat
    if (current != null) {
      val live = uiState.liveMap[current.id] ?: CatLiveStatus(current.id, "", 0)
      ModalBottomSheet(
        onDismissRequest = { selectedCat = null },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = CreamColors.Background,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
              painter = painterResource(id = current.photoRes),
              contentDescription = current.name,
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .size(60.dp)
                .clip(CircleShape)
                .border(3.dp, Color.White, CircleShape),
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(current.name, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = CreamColors.InkMain)
              Text("${current.campus} · ${current.area} · ${current.character}", fontSize = 13.sp, color = CreamColors.InkSecondary)
            }
          }

          Spacer(Modifier.height(16.dp))

          CatLiveStatusCard(
            status = live,
            onRecordEncounter = { mood -> onRecordEncounter(current.id, mood) },
            onRecordFeeding = { onRecordFeeding(current.id) },
            compact = true,
          )

          Spacer(Modifier.height(14.dp))

          Button(
            onClick = {
              val target = current
              selectedCat = null
              onSelectCatDetail(target)
            },
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp),
            shape = RoundedCornerShape(999.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CreamColors.Primary, contentColor = Color.White),
          ) {
            Text("进入「${current.name}」完整档案与撸猫热力图", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
          }
        }
      }
    }
  }
}

@Composable
private fun MapFilterChip(label: String, active: Boolean, onClick: () -> Unit) {
  Box(
    modifier = Modifier
      .clip(RoundedCornerShape(999.dp))
      .background(if (active) CreamColors.PrimaryLight else Color.Transparent)
      .clickable(onClick = onClick)
      .padding(horizontal = 12.dp, vertical = 6.dp)
  ) {
    Text(
      text = label,
      fontSize = 12.sp,
      fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
      color = if (active) CreamColors.PrimaryText else CreamColors.InkSecondary,
    )
  }
}

@Composable
private fun LandmarkTag(text: String, xFraction: Float, yFraction: Float, mapW: Float, mapH: Float) {
  Text(
    text = text,
    fontSize = 11.sp,
    fontWeight = FontWeight.Medium,
    color = Color(0x998E7D70),
    modifier = Modifier.offset {
      IntOffset(
        x = (mapW * xFraction - 28.dp.toPx()).roundToInt(),
        y = (mapH * yFraction).roundToInt(),
      )
    },
  )
}
