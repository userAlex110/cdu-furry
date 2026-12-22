package com.example.duxingmaopu.ui.screens

import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.duxingmaopu.R
import com.example.duxingmaopu.data.CampusCat
import com.example.duxingmaopu.data.CatLiveStatus
import com.example.duxingmaopu.data.MaopuUiState
import com.example.duxingmaopu.ui.components.CatLiveStatusCard
import com.example.duxingmaopu.ui.theme.CreamColors
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val CDU_MAP_ASPECT = 2000f / 1508f

private data class CduLandmark(
  val name: String,
  val nx: Float,
  val ny: Float,
  val zoom: Float,
)

private val CDU_LANDMARKS = listOf(
  CduLandmark("全景", 0.54f, 0.52f, 1.35f),
  CduLandmark("图书馆", 0.630f, 0.440f, 2.8f),
  CduLandmark("翠鸣湖·博物馆", 0.370f, 0.755f, 2.9f),
  CduLandmark("鹿鸣湖", 0.785f, 0.240f, 2.9f),
  CduLandmark("1#食堂·新空间", 0.470f, 0.665f, 2.8f),
  CduLandmark("第一运动场", 0.575f, 0.765f, 2.7f),
  CduLandmark("5#食堂·9教", 0.495f, 0.395f, 2.8f),
  CduLandmark("鹤鸣湖", 0.175f, 0.905f, 3.0f),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampusMapScreen(
  uiState: MaopuUiState,
  onSelectCatDetail: (CampusCat) -> Unit,
  onRecordEncounter: (String, String) -> Unit,
  onRecordFeeding: (String) -> Unit,
) {
  val haptic = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()
  val density = LocalDensity.current

  var onlyLive by remember { mutableStateOf(false) }
  var selectedCat by remember { mutableStateOf<CampusCat?>(null) }
  var activeLandmark by remember { mutableStateOf("全景") }

  // 平滑动画化的缩放和平移状态（默认聚焦成都大学核心区：图书馆 + 大运广场 + 翠鸣湖）
  val zoomAnim = remember { Animatable(1.85f) }
  val panXAnim = remember { Animatable(-80f) }
  val panYAnim = remember { Animatable(-20f) }

  val visibleCats = remember(uiState.cats, uiState.liveMap, onlyLive) {
    if (!onlyLive) uiState.cats
    else uiState.cats.filter { uiState.liveMap[it.id]?.isLive == true }
  }
  val liveCount = uiState.liveMap.values.count { it.isLive }

  val pulseTransition = rememberInfiniteTransition(label = "mapHalo")
  val haloScale by pulseTransition.animateFloat(
    initialValue = 1f,
    targetValue = 1.55f,
    animationSpec = infiniteRepeatable(
      animation = tween(1350, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "haloScale",
  )
  val haloAlpha by pulseTransition.animateFloat(
    initialValue = 0.52f,
    targetValue = 0f,
    animationSpec = infiniteRepeatable(
      animation = tween(1350, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "haloAlpha",
  )

  BoxWithConstraints(
    modifier = Modifier
      .fillMaxSize()
      .background(Color(0xFFECEAE2)) // 与成大地图边缘底色自然融为一体
  ) {
    val viewW = constraints.maxWidth.toFloat()
    val viewH = constraints.maxHeight.toFloat()

    // 基准地图尺寸：按屏幕高度/宽度协调铺满，保持 2000:1508 原图无拉伸
    val baseW = maxOf(viewW, viewH * CDU_MAP_ASPECT * 0.72f)
    val baseH = baseW / CDU_MAP_ASPECT
    val baseWDp = with(density) { baseW.toDp() }
    val baseHDp = with(density) { baseH.toDp() }

    fun clampPan(px: Float, py: Float, z: Float): Pair<Float, Float> {
      val maxX = ((baseW * z - viewW) / 2f + viewW * 0.18f).coerceAtLeast(80f)
      val maxY = ((baseH * z - viewH) / 2f + viewH * 0.18f).coerceAtLeast(80f)
      return px.coerceIn(-maxX, maxX) to py.coerceIn(-maxY, maxY)
    }

    fun flyTo(nx: Float, ny: Float, targetZoom: Float) {
      val z = targetZoom.coerceIn(1.0f, 4.5f)
      val rawX = -(nx - 0.5f) * baseW * z
      val rawY = -(ny - 0.5f) * baseH * z
      val (cx, cy) = clampPan(rawX, rawY, z)
      scope.launch {
        launch { zoomAnim.animateTo(z, tween(380, easing = FastOutSlowInEasing)) }
        launch { panXAnim.animateTo(cx, tween(380, easing = FastOutSlowInEasing)) }
        launch { panYAnim.animateTo(cy, tween(380, easing = FastOutSlowInEasing)) }
      }
    }

    fun zoomBy(factor: Float) {
      val oldZ = zoomAnim.value
      val newZ = (oldZ * factor).coerceIn(1.0f, 4.5f)
      val ratio = newZ / oldZ
      val (nx, ny) = clampPan(panXAnim.value * ratio, panYAnim.value * ratio, newZ)
      scope.launch {
        launch { zoomAnim.animateTo(newZ, tween(220, easing = FastOutSlowInEasing)) }
        launch { panXAnim.animateTo(nx, tween(220, easing = FastOutSlowInEasing)) }
        launch { panYAnim.animateTo(ny, tween(220, easing = FastOutSlowInEasing)) }
      }
    }

    val zoom = zoomAnim.value
    val panX = panXAnim.value
    val panY = panYAnim.value

    // 地图手势承载层（双指围绕指尖中心无级缩放 + 单指顺滑拖动 + 双击放大/复位）
    Box(
      modifier = Modifier
        .fillMaxSize()
        .pointerInput(baseW, baseH) {
          detectTapGestures(
            onDoubleTap = { tapPos ->
              val oldZ = zoomAnim.value
              val targetZ = if (oldZ < 2.4f) 3.0f else 1.4f
              val cx = viewW / 2f
              val cy = viewH / 2f
              val ratio = targetZ / oldZ
              val rawX = (panXAnim.value - (tapPos.x - cx)) * ratio + (tapPos.x - cx)
              val rawY = (panYAnim.value - (tapPos.y - cy)) * ratio + (tapPos.y - cy)
              val (clampedX, clampedY) = clampPan(rawX, rawY, targetZ)
              scope.launch {
                launch { zoomAnim.animateTo(targetZ, tween(280, easing = FastOutSlowInEasing)) }
                launch { panXAnim.animateTo(clampedX, tween(280, easing = FastOutSlowInEasing)) }
                launch { panYAnim.animateTo(clampedY, tween(280, easing = FastOutSlowInEasing)) }
              }
            }
          )
        }
        .pointerInput(baseW, baseH) {
          detectTransformGestures { centroid, pan, gestureZoom, _ ->
            val oldZ = zoomAnim.value
            val newZ = (oldZ * gestureZoom).coerceIn(1.0f, 4.5f)
            val ratio = newZ / oldZ
            val cx = viewW / 2f
            val cy = viewH / 2f
            val rawX = (panXAnim.value - (centroid.x - cx)) * ratio + (centroid.x - cx) + pan.x
            val rawY = (panYAnim.value - (centroid.y - cy)) * ratio + (centroid.y - cy) + pan.y
            val (clampedX, clampedY) = clampPan(rawX, rawY, newZ)
            scope.launch {
              zoomAnim.snapTo(newZ)
              panXAnim.snapTo(clampedX)
              panYAnim.snapTo(clampedY)
            }
          }
        },
      contentAlignment = Alignment.Center,
    ) {
      // 成都大学高清实景底图（2000×1508，drawable-nodpi 原分辨率渲染）
      Image(
        painter = painterResource(id = R.drawable.cdu_campus_map),
        contentDescription = "成都大学校园地图",
        contentScale = ContentScale.FillBounds,
        modifier = Modifier
          .size(width = baseWDp, height = baseHDp)
          .graphicsLayer {
            scaleX = zoom
            scaleY = zoom
            translationX = panX
            translationY = panY
          },
      )
    }

    // 独立屏幕坐标层：每只猫的图钉精准钉在成大真实地标上，缩放地图时头像始终清晰、不变大糊掉！
    Box(modifier = Modifier.fillMaxSize()) {
      val centerX = viewW / 2f
      val centerY = viewH / 2f
      visibleCats.forEach { cat ->
        val screenX = centerX + (cat.mapX - 0.5f) * baseW * zoom + panX
        val screenY = centerY + (cat.mapY - 0.5f) * baseH * zoom + panY

        // 视野裁剪：屏幕外不绘制
        if (screenX < -160f || screenX > viewW + 160f || screenY < -160f || screenY > viewH + 160f) {
          return@forEach
        }

        val live = uiState.liveMap[cat.id]
        val isLive = live?.isLive == true
        val pinWidthPx = with(density) { 104.dp.toPx() }
        val pinAnchorYPx = with(density) { 68.dp.toPx() }

        Column(
          modifier = Modifier
            .width(104.dp)
            .offset {
              IntOffset(
                x = (screenX - pinWidthPx / 2f).roundToInt(),
                y = (screenY - pinAnchorYPx).roundToInt(),
              )
            }
            .clickable {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              flyTo(cat.mapX, cat.mapY, maxOf(zoom, 2.7f))
              selectedCat = cat
            },
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          // 轻巧名字气泡
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (isLive) CreamColors.SageGreenBg else Color(0xF7FFFDF9),
            border = BorderStroke(1.dp, if (isLive) CreamColors.SageGreen else CreamColors.Border),
            shadowElevation = 3.dp,
          ) {
            Text(
              text = if (isLive) "✨ ${cat.name}" else cat.name,
              fontSize = 10.sp,
              fontWeight = FontWeight.Bold,
              color = if (isLive) CreamColors.SageGreenDark else CreamColors.PrimaryText,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
          }

          Spacer(Modifier.height(3.dp))

          // 圆形猫头像 + 脉冲光环 + 底部定位针尖
          Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
            if (isLive) {
              Box(
                modifier = Modifier
                  .size(40.dp)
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
                .size(40.dp)
                .clip(CircleShape)
                .border(
                  width = 2.5.dp,
                  color = if (isLive) CreamColors.SageGreen else Color.White,
                  shape = CircleShape,
                ),
            )
          }

          Canvas(modifier = Modifier.size(width = 10.dp, height = 6.dp)) {
            val tri = Path().apply {
              moveTo(0f, 0f)
              lineTo(size.width, 0f)
              lineTo(size.width / 2f, size.height)
              close()
            }
            drawPath(tri, color = if (isLive) CreamColors.SageGreen else Color.White)
          }
        }
      }
    }

    // 顶部悬浮控制区：成大标题筛选 + 一键飞往真实地标胶囊
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .statusBarsPadding()
        .padding(top = 10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = Color(0xF5FFFDF9),
          border = BorderStroke(0.8.dp, CreamColors.Border),
          shadowElevation = 4.dp,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("成都大学 · 喵地图", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = CreamColors.InkMain)
          }
        }

        Surface(
          shape = RoundedCornerShape(999.dp),
          color = Color(0xF5FFFDF9),
          border = BorderStroke(0.8.dp, CreamColors.Border),
          shadowElevation = 4.dp,
        ) {
          Row(modifier = Modifier.padding(3.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            MapFilterChip("全部 ${uiState.cats.size}", !onlyLive) { onlyLive = false }
            MapFilterChip("✨ 刚偶遇 $liveCount", onlyLive) { onlyLive = true }
          }
        }
      }

      // 成大真实地标快捷飞转胶囊
      LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
      ) {
        items(CDU_LANDMARKS) { lm ->
          val active = activeLandmark == lm.name
          Surface(
            modifier = Modifier
              .clip(RoundedCornerShape(999.dp))
              .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                activeLandmark = lm.name
                flyTo(lm.nx, lm.ny, lm.zoom)
              },
            shape = RoundedCornerShape(999.dp),
            color = if (active) CreamColors.Primary else Color(0xF2FFFDF9),
            border = BorderStroke(0.8.dp, if (active) CreamColors.Primary else CreamColors.Border),
            shadowElevation = 3.dp,
          ) {
            Text(
              text = lm.name,
              fontSize = 11.sp,
              fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
              color = if (active) Color.White else CreamColors.InkMain,
              modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            )
          }
        }
      }
    }

    // 右下角单手缩放与复位控制条（稳稳停在悬浮底栏上方）
    Surface(
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .navigationBarsPadding()
        .padding(end = 16.dp, bottom = 82.dp),
      shape = RoundedCornerShape(22.dp),
      color = Color(0xF5FFFDF9),
      border = BorderStroke(0.8.dp, CreamColors.Border),
      shadowElevation = 6.dp,
    ) {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
          modifier = Modifier
            .size(40.dp)
            .clickable {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              zoomBy(1.38f)
            },
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Rounded.Add, contentDescription = "放大", tint = CreamColors.InkMain, modifier = Modifier.size(20.dp))
        }
        HorizontalDivider(modifier = Modifier.width(24.dp), thickness = 0.8.dp, color = CreamColors.Border)
        Box(
          modifier = Modifier
            .size(40.dp)
            .clickable {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              zoomBy(0.72f)
            },
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Rounded.Remove, contentDescription = "缩小", tint = CreamColors.InkMain, modifier = Modifier.size(20.dp))
        }
        HorizontalDivider(modifier = Modifier.width(24.dp), thickness = 0.8.dp, color = CreamColors.Border)
        Box(
          modifier = Modifier
            .size(40.dp)
            .clickable {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              activeLandmark = "全景"
              flyTo(0.54f, 0.52f, 1.35f)
            },
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Rounded.MyLocation, contentDescription = "全校视角", tint = CreamColors.PrimaryText, modifier = Modifier.size(18.dp))
        }
      }
    }

    // 点击猫头像弹出的奶油底部抽屉（内嵌核心体验 1！）
    val current = selectedCat
    if (current != null) {
      val live = uiState.liveMap[current.id] ?: CatLiveStatus(current.id, "", 0)
      ModalBottomSheet(
        onDismissRequest = { selectedCat = null },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = CreamColors.Background,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 26.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
              painter = painterResource(id = current.photoRes),
              contentDescription = current.name,
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .size(60.dp)
                .clip(CircleShape)
                .border(2.5.dp, Color.White, CircleShape),
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(current.name, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = CreamColors.InkMain)
              Spacer(Modifier.height(2.dp))
              Text("${current.campus} · ${current.area}", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = CreamColors.PrimaryText)
              Text(current.habit, fontSize = 12.sp, color = CreamColors.InkMuted)
            }
          }

          Spacer(Modifier.height(14.dp))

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
      .padding(horizontal = 10.dp, vertical = 5.dp)
  ) {
    Text(
      text = label,
      fontSize = 11.sp,
      fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
      color = if (active) CreamColors.PrimaryText else CreamColors.InkSecondary,
    )
  }
}
