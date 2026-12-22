package com.example.duxingmaopu.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.duxingmaopu.data.CatLiveStatus
import com.example.duxingmaopu.data.ENCOUNTER_MOODS
import com.example.duxingmaopu.data.FirstMeetTicket
import com.example.duxingmaopu.data.PettingHeatmapData
import com.example.duxingmaopu.data.ZoneSafetyLevel
import com.example.duxingmaopu.ui.theme.CreamColors
import kotlin.math.roundToInt

// ==================== 核心体验 1：30 分钟偶遇 & 防喂撑饱腹条 ====================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CatLiveStatusCard(
  status: CatLiveStatus,
  onRecordEncounter: (String) -> Unit,
  onRecordFeeding: () -> Unit,
  compact: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val haptic = LocalHapticFeedback.current
  var showMoodPicker by remember { mutableStateOf(false) }
  var showFullConfirm by remember { mutableStateOf(false) }

  val animatedProgress by animateFloatAsState(
    targetValue = status.feedProgress,
    animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
    label = "feedProgress",
  )

  val pulseTransition = rememberInfiniteTransition(label = "livePulse")
  val pulseScale by pulseTransition.animateFloat(
    initialValue = 1f,
    targetValue = 1.65f,
    animationSpec = infiniteRepeatable(
      animation = tween(1300, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "pulseScale",
  )
  val pulseAlpha by pulseTransition.animateFloat(
    initialValue = 0.45f,
    targetValue = 0f,
    animationSpec = infiniteRepeatable(
      animation = tween(1300, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "pulseAlpha",
  )

  if (showFullConfirm) {
    AlertDialog(
      onDismissRequest = { showFullConfirm = false },
      containerColor = CreamColors.Surface,
      shape = RoundedCornerShape(28.dp),
      title = { Text("今天已经吃饱啦", color = CreamColors.InkMain, fontWeight = FontWeight.Bold) },
      text = { Text("小猫今天已经达到干饭目标，过量投喂容易肠胃不适。确定还要记录一次投喂吗？", color = CreamColors.InkSecondary) },
      confirmButton = {
        TextButton(onClick = {
          showFullConfirm = false
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          onRecordFeeding()
        }) {
          Text("仍要记录", color = CreamColors.PrimaryText, fontWeight = FontWeight.SemiBold)
        }
      },
      dismissButton = {
        Button(
          onClick = { showFullConfirm = false },
          colors = ButtonDefaults.buttonColors(containerColor = CreamColors.SageGreenBg, contentColor = CreamColors.SageGreenDark),
          shape = RoundedCornerShape(999.dp),
        ) {
          Text("摸摸就好")
        }
      },
    )
  }

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(if (compact) 22.dp else 28.dp),
    color = CreamColors.Surface,
    border = BorderStroke(1.dp, CreamColors.Border.copy(alpha = 0.85f)),
    shadowElevation = 2.dp,
  ) {
    Column(modifier = Modifier.padding(if (compact) 16.dp else 20.dp)) {
      // 顶部：实时偶遇呼吸状态条
      val isLive = status.isLive
      Row(
        modifier = Modifier
          .clip(RoundedCornerShape(999.dp))
          .background(if (isLive) CreamColors.SageGreenBg else CreamColors.SurfaceSubtle)
          .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(modifier = Modifier.size(14.dp), contentAlignment = Alignment.Center) {
          if (isLive) {
            Box(
              modifier = Modifier
                .size(10.dp)
                .scale(pulseScale)
                .clip(CircleShape)
                .background(CreamColors.SageGreen.copy(alpha = pulseAlpha))
            )
          }
          Box(
            modifier = Modifier
              .size(8.dp)
              .clip(CircleShape)
              .background(if (isLive) CreamColors.SageGreen else CreamColors.InkMuted)
          )
        }
        Spacer(Modifier.width(8.dp))
        val liveText = when {
          isLive -> "${status.encounterAgoText()}被偶遇 · ${status.moodText}"
          status.encounterAt > 0L -> "上次偶遇 ${status.encounterAgoText()} · ${status.moodText}"
          else -> "今天还没人偶遇它，去当第一个发现者吧"
        }
        Text(
          text = liveText,
          fontSize = 12.sp,
          fontWeight = if (isLive) FontWeight.SemiBold else FontWeight.Normal,
          color = if (isLive) CreamColors.SageGreenDark else CreamColors.InkSecondary,
        )
      }

      Spacer(Modifier.height(14.dp))

      // 中部：今日饱腹度能量条
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("今日饱腹度", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = CreamColors.InkMain)
        Text(
          text = "${status.feedCount} / ${status.feedTarget} 顿",
          fontSize = 13.sp,
          fontWeight = FontWeight.Bold,
          color = if (status.isFull) CreamColors.SageGreenDark else CreamColors.PrimaryText,
        )
      }
      Spacer(Modifier.height(8.dp))
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(10.dp)
          .clip(RoundedCornerShape(999.dp))
          .background(CreamColors.SurfaceSubtle)
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth(animatedProgress)
            .height(10.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(
              Brush.horizontalGradient(
                if (status.isFull) listOf(Color(0xFF86C5A1), CreamColors.SageGreen)
                else listOf(Color(0xFFF4C387), CreamColors.PrimaryDeep)
              )
            )
        )
      }
      Spacer(Modifier.height(6.dp))
      Text(
        text = status.feedHintText(),
        fontSize = 12.sp,
        color = if (status.isFull) CreamColors.SageGreenDark else CreamColors.InkMuted,
      )

      Spacer(Modifier.height(14.dp))

      // 底部：双轻交互胶囊按钮
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          modifier = Modifier
            .weight(1f)
            .height(42.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              showMoodPicker = !showMoodPicker
            },
          shape = RoundedCornerShape(999.dp),
          color = if (showMoodPicker) Color(0xFFF3D9BA) else CreamColors.PrimaryLight,
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text("📍 刚偶遇", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = CreamColors.PrimaryText)
          }
        }

        Surface(
          modifier = Modifier
            .weight(1f)
            .height(42.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable {
              if (status.isFull) {
                showFullConfirm = true
              } else {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                showMoodPicker = false
                onRecordFeeding()
              }
            },
          shape = RoundedCornerShape(999.dp),
          color = if (status.isFull) CreamColors.SageGreenBg else CreamColors.Primary,
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = if (status.isFull) "🍚 已吃饱" else "🥣 我喂过啦",
              fontSize = 13.sp,
              fontWeight = FontWeight.SemiBold,
              color = if (status.isFull) CreamColors.SageGreenDark else Color.White,
            )
          }
        }
      }

      // 展开：4 个当前小状态胶囊
      AnimatedVisibility(
        visible = showMoodPicker,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
      ) {
        Column {
          Spacer(Modifier.height(12.dp))
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            ENCOUNTER_MOODS.forEach { mood ->
              Surface(
                modifier = Modifier
                  .clip(RoundedCornerShape(999.dp))
                  .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    showMoodPicker = false
                    onRecordEncounter(mood.key)
                  },
                shape = RoundedCornerShape(999.dp),
                color = CreamColors.Background,
                border = BorderStroke(1.dp, CreamColors.Border),
              ) {
                Text(
                  text = "${mood.emoji} ${mood.label}",
                  fontSize = 12.sp,
                  color = CreamColors.InkMain,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}

// ==================== 核心体验 2：交互式撸猫安全热力图 ====================

@Composable
fun PettingHeatmapCard(
  heatmap: PettingHeatmapData,
  onVoteZone: (zoneKey: String, voteType: String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptic = LocalHapticFeedback.current
  var selectedKey by remember(heatmap.catId) { mutableStateOf("chin") }
  val selectedZone = heatmap.zones.find { it.key == selectedKey } ?: heatmap.zones.first()

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(28.dp),
    color = CreamColors.Surface,
    border = BorderStroke(1.dp, CreamColors.Border.copy(alpha = 0.85f)),
    shadowElevation = 2.dp,
  ) {
    Column(modifier = Modifier.padding(20.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("撸猫安全热力图", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = CreamColors.InkMain)
          Spacer(Modifier.height(3.dp))
          Text(heatmap.summaryText, fontSize = 12.sp, color = CreamColors.PrimaryText)
        }
        Row(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(top = 2.dp),
        ) {
          LegendDot(CreamColors.SageGreen, "爽区")
          LegendDot(CreamColors.CoralRed, "雷区")
        }
      }

      Spacer(Modifier.height(14.dp))

      // 奶油手绘风猫咪侧影 + 5 个可点击悬浮热区
      BoxWithConstraints(
        modifier = Modifier
          .fillMaxWidth()
          .height(190.dp)
          .clip(RoundedCornerShape(22.dp))
          .background(Brush.verticalGradient(listOf(Color(0xFFFCF8F2), Color(0xFFFAF2E7))))
          .border(1.dp, CreamColors.Border.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
      ) {
        val stageW = constraints.maxWidth.toFloat()
        val stageH = constraints.maxHeight.toFloat()

        // 手绘治愈系小猫轮廓
        CatSilhouetteCanvas(modifier = Modifier.fillMaxSize())

        heatmap.zones.forEach { zone ->
          val isSelected = zone.key == selectedKey
          val pinScale by animateFloatAsState(if (isSelected) 1.09f else 1f, label = "pinScale")
          val dotColor = when (zone.level) {
            ZoneSafetyLevel.SAFE -> CreamColors.SageGreen
            ZoneSafetyLevel.CAUTION -> CreamColors.Primary
            ZoneSafetyLevel.DANGER -> CreamColors.CoralRed
            ZoneSafetyLevel.NEUTRAL -> CreamColors.InkMuted
          }

          Surface(
            modifier = Modifier
              .offset {
                IntOffset(
                  x = (stageW * zone.xFraction - 42.dp.toPx()).roundToInt(),
                  y = (stageH * zone.yFraction - 16.dp.toPx()).roundToInt(),
                )
              }
              .scale(pinScale)
              .clip(RoundedCornerShape(999.dp))
              .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                selectedKey = zone.key
              },
            shape = RoundedCornerShape(999.dp),
            color = Color.White.copy(alpha = 0.95f),
            border = BorderStroke(if (isSelected) 2.dp else 1.dp, dotColor.copy(alpha = if (isSelected) 0.95f else 0.5f)),
            shadowElevation = if (isSelected) 6.dp else 2.dp,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(dotColor))
              Spacer(Modifier.width(5.dp))
              Text(zone.name, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = CreamColors.InkMain)
            }
          }
        }
      }

      Spacer(Modifier.height(14.dp))

      // 选中部位详情与投票面板
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(20.dp))
          .background(CreamColors.Background)
          .padding(14.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(selectedZone.name, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = CreamColors.InkMain)
            val (tagBg, tagFg) = when (selectedZone.level) {
              ZoneSafetyLevel.SAFE -> CreamColors.SageGreenBg to CreamColors.SageGreenDark
              ZoneSafetyLevel.CAUTION -> CreamColors.PrimaryLight to CreamColors.PrimaryText
              ZoneSafetyLevel.DANGER -> CreamColors.CoralRedBg to CreamColors.CoralRedDark
              ZoneSafetyLevel.NEUTRAL -> CreamColors.SurfaceSubtle to CreamColors.InkSecondary
            }
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(tagBg)
                .padding(horizontal = 9.dp, vertical = 2.dp)
            ) {
              Text(selectedZone.level.label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = tagFg)
            }
          }
          Text("共 ${selectedZone.total} 人反馈", fontSize = 11.sp, color = CreamColors.InkMuted)
        }

        Spacer(Modifier.height(6.dp))
        Text(selectedZone.tipText, fontSize = 13.sp, color = CreamColors.InkSecondary)
        Spacer(Modifier.height(12.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          val safeActive = selectedZone.myVote == "safe"
          val dangerActive = selectedZone.myVote == "danger"
          Surface(
            modifier = Modifier
              .weight(1f)
              .height(38.dp)
              .clip(RoundedCornerShape(999.dp))
              .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onVoteZone(selectedZone.key, "safe")
              },
            shape = RoundedCornerShape(999.dp),
            color = if (safeActive) CreamColors.SageGreen else Color.White,
            border = BorderStroke(1.dp, CreamColors.SageGreen.copy(alpha = 0.4f)),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Text(
                "😊 很享受 (${selectedZone.safeVotes})",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (safeActive) Color.White else CreamColors.SageGreenDark,
              )
            }
          }

          Surface(
            modifier = Modifier
              .weight(1f)
              .height(38.dp)
              .clip(RoundedCornerShape(999.dp))
              .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onVoteZone(selectedZone.key, "danger")
              },
            shape = RoundedCornerShape(999.dp),
            color = if (dangerActive) CreamColors.CoralRed else Color.White,
            border = BorderStroke(1.dp, CreamColors.CoralRed.copy(alpha = 0.4f)),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Text(
                "😾 会挨抓 (${selectedZone.dangerVotes})",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (dangerActive) Color.White else CreamColors.CoralRedDark,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun LegendDot(color: Color, label: String) {
  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
    Text(label, fontSize = 11.sp, color = CreamColors.InkMuted)
  }
}

@Composable
private fun CatSilhouetteCanvas(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val sx = size.width / 360f
    val sy = size.height / 220f
    fun p(x: Float, y: Float) = Offset(x * sx, y * sy)

    val fillBody = Color(0xFFF5E9DA)
    val strokeBody = Color(0xFFC5A88C)

    // 地面柔影
    drawOval(
      color = Color(0xFFEFE4D6),
      topLeft = p(64f, 182f),
      size = androidx.compose.ui.geometry.Size(244f * sx, 22f * sy),
    )

    // 翘起的小尾巴
    val tailPath = Path().apply {
      moveTo(272f * sx, 138f * sy)
      cubicTo(308f * sx, 132f * sy, 326f * sx, 98f * sy, 312f * sx, 70f * sy)
      cubicTo(302f * sx, 50f * sy, 282f * sx, 58f * sy, 290f * sx, 74f * sy)
      cubicTo(296f * sx, 88f * sy, 284f * sx, 112f * sy, 262f * sx, 118f * sy)
    }
    drawPath(tailPath, color = Color(0xFFE3CBB2), style = Stroke(width = 16f * sx, cap = StrokeCap.Round))
    drawPath(tailPath, color = strokeBody, style = Stroke(width = 2.4f * sx, cap = StrokeCap.Round))

    // 胖乎乎身体
    val bodyPath = Path().apply {
      moveTo(126f * sx, 116f * sy)
      cubicTo(142f * sx, 94f * sy, 212f * sx, 88f * sy, 254f * sx, 106f * sy)
      cubicTo(280f * sx, 118f * sy, 284f * sx, 154f * sy, 266f * sx, 176f * sy)
      cubicTo(254f * sx, 192f * sy, 236f * sx, 192f * sy, 222f * sx, 192f * sy)
      lineTo(214f * sx, 172f * sy)
      cubicTo(192f * sx, 176f * sy, 166f * sx, 176f * sy, 148f * sx, 170f * sy)
      lineTo(142f * sx, 192f * sy)
      cubicTo(126f * sx, 192f * sy, 114f * sx, 176f * sy, 118f * sx, 156f * sy)
      cubicTo(110f * sx, 142f * sy, 114f * sx, 128f * sy, 126f * sx, 116f * sy)
      close()
    }
    drawPath(bodyPath, color = fillBody)
    drawPath(bodyPath, color = strokeBody, style = Stroke(width = 2.5f * sx, join = StrokeJoin.Round))

    // 尖耳朵
    val leftEar = Path().apply {
      moveTo(84f * sx, 54f * sy)
      lineTo(96f * sx, 24f * sy)
      lineTo(116f * sx, 44f * sy)
      close()
    }
    val rightEar = Path().apply {
      moveTo(122f * sx, 44f * sy)
      lineTo(142f * sx, 26f * sy)
      lineTo(146f * sx, 58f * sy)
      close()
    }
    drawPath(leftEar, color = fillBody)
    drawPath(leftEar, color = strokeBody, style = Stroke(width = 2.4f * sx, join = StrokeJoin.Round))
    drawPath(rightEar, color = fillBody)
    drawPath(rightEar, color = strokeBody, style = Stroke(width = 2.4f * sx, join = StrokeJoin.Round))

    // 圆脑袋
    drawCircle(color = fillBody, radius = 41f * sx, center = p(112f, 84f))
    drawCircle(color = strokeBody, radius = 41f * sx, center = p(112f, 84f), style = Stroke(width = 2.5f * sx))

    // 眼睛、腮红、小嘴巴
    drawCircle(color = Color(0xFF5D4334), radius = 4.2f * sx, center = p(96f, 82f))
    drawCircle(color = Color(0xFF5D4334), radius = 4.2f * sx, center = p(124f, 82f))
    drawCircle(color = Color(0xFFF3C8BC), radius = 5.5f * sx, center = p(86f, 92f), alpha = 0.7f)
    drawCircle(color = Color(0xFFF3C8BC), radius = 5.5f * sx, center = p(134f, 92f), alpha = 0.7f)
    val mouth = Path().apply {
      moveTo(100f * sx, 94f * sy)
      quadraticTo(106f * sx, 100f * sy, 110f * sx, 93f * sy)
      quadraticTo(114f * sx, 100f * sy, 120f * sx, 94f * sy)
    }
    drawPath(mouth, color = Color(0xFF7C5C49), style = Stroke(width = 2.2f * sx, cap = StrokeCap.Round))

    // 胡须
    drawLine(strokeBody, p(72f, 86f), p(54f, 83f), strokeWidth = 2f * sx, cap = StrokeCap.Round)
    drawLine(strokeBody, p(72f, 94f), p(56f, 98f), strokeWidth = 2f * sx, cap = StrokeCap.Round)
    drawLine(strokeBody, p(144f, 86f), p(162f, 83f), strokeWidth = 2f * sx, cap = StrokeCap.Round)
    drawLine(strokeBody, p(144f, 94f), p(160f, 98f), strokeWidth = 2f * sx, cap = StrokeCap.Round)
  }
}

// ==================== 核心体验 3：复古奶油初见纪念票根 ====================

@Composable
fun FirstMeetTicketDialog(
  ticket: FirstMeetTicket,
  isNew: Boolean,
  onSaveToGallery: () -> Unit,
  onDismiss: () -> Unit,
) {
  val haptic = LocalHapticFeedback.current
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(Color(0x992E241E))
        .clickable(onClick = onDismiss)
        .padding(horizontal = 24.dp),
      contentAlignment = Alignment.Center,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clickable(enabled = false) {},
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        if (isNew) {
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = CreamColors.PrimaryLight,
            shadowElevation = 4.dp,
          ) {
            Text(
              "✨ 解锁一张新的初见纪念票根",
              fontSize = 13.sp,
              fontWeight = FontWeight.SemiBold,
              color = CreamColors.PrimaryText,
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
            )
          }
          Spacer(Modifier.height(12.dp))
        }

        // 复古奶油票根主体
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(28.dp),
          color = Color(0xFFFFFDF9),
          border = BorderStroke(1.dp, Color(0xFFEADCCB)),
          shadowElevation = 14.dp,
        ) {
          Column {
            // 顶部杏仁奶条
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(Color(0xFFFFF4E5), Color(0xFFFBE9D2))))
                .padding(horizontal = 20.dp, vertical = 13.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                "FIRST MEET TICKET",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp,
                color = CreamColors.PrimaryText,
              )
              Text(
                ticket.serialText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = CreamColors.PrimaryText,
              )
            }

            // 猫咪肖像与序号
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 20.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Image(
                painter = painterResource(id = ticket.photoRes),
                contentDescription = ticket.catName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                  .size(104.dp)
                  .clip(CircleShape)
                  .border(4.dp, CreamColors.PrimaryLight, CircleShape),
              )
              Spacer(Modifier.height(12.dp))
              Text(ticket.catName, fontSize = 23.sp, fontWeight = FontWeight.Bold, color = CreamColors.InkMain)
              Spacer(Modifier.height(6.dp))
              Text(
                "你是全校第 ${ticket.serialNo} 位记录它的猫友",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = CreamColors.PrimaryText,
              )
              Spacer(Modifier.height(4.dp))
              Text(ticket.character, fontSize = 12.sp, color = CreamColors.InkMuted)
            }

            // 锯齿虚线 + 左右半圆撕票缺口
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(26.dp),
              contentAlignment = Alignment.Center,
            ) {
              Canvas(modifier = Modifier.fillMaxSize()) {
                val y = size.height / 2f
                drawLine(
                  color = Color(0xFFE6D6C3),
                  start = Offset(20.dp.toPx(), y),
                  end = Offset(size.width - 20.dp.toPx(), y),
                  strokeWidth = 1.5.dp.toPx(),
                  pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f),
                )
                drawCircle(color = Color(0x992E241E), radius = 12.dp.toPx(), center = Offset(0f, y))
                drawCircle(color = Color(0x992E241E), radius = 12.dp.toPx(), center = Offset(size.width, y))
              }
            }

            // 相遇详情与印章
            Column(modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp)) {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("相遇日期", fontSize = 11.sp, color = CreamColors.InkMuted)
                  Spacer(Modifier.height(3.dp))
                  Text(ticket.meetDate, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = CreamColors.InkMain)
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text("相遇地点", fontSize = 11.sp, color = CreamColors.InkMuted)
                  Spacer(Modifier.height(3.dp))
                  Text(ticket.spot, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = CreamColors.InkMain)
                }
              }

              Spacer(Modifier.height(14.dp))
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(14.dp))
                  .background(CreamColors.Background)
                  .padding(horizontal = 14.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  "“${ticket.quote}”",
                  fontSize = 12.sp,
                  color = CreamColors.InkSecondary,
                  textAlign = TextAlign.Center,
                )
              }

              Spacer(Modifier.height(14.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("成大毛茸茸 · 校园猫咪记忆馆", fontSize = 11.sp, color = CreamColors.InkMuted)
                Box(
                  modifier = Modifier
                    .rotate(-4f)
                    .border(1.5.dp, CreamColors.Primary.copy(alpha = 0.65f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                  Text("🐾 初见认证", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = CreamColors.PrimaryText)
                }
              }
              Spacer(Modifier.height(8.dp))
            }
          }
        }

        Spacer(Modifier.height(16.dp))

        Button(
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onSaveToGallery()
          },
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
          shape = RoundedCornerShape(999.dp),
          colors = ButtonDefaults.buttonColors(containerColor = CreamColors.Primary, contentColor = Color.White),
        ) {
          Text("保存高清票根到手机相册", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(8.dp))
        TextButton(
          onClick = onDismiss,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text("先收进我的票夹", color = Color(0xFFFFF8EE), fontSize = 14.sp)
        }
      }
    }
  }
}
