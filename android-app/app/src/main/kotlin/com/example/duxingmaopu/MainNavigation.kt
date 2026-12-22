package com.example.duxingmaopu

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.duxingmaopu.data.CatLiveStatus
import com.example.duxingmaopu.data.CatRepository
import com.example.duxingmaopu.data.FirstMeetTicket
import com.example.duxingmaopu.ui.components.FirstMeetTicketDialog
import com.example.duxingmaopu.ui.screens.CampusMapScreen
import com.example.duxingmaopu.ui.screens.CatDetailScreen
import com.example.duxingmaopu.ui.screens.CatGenealogyScreen
import com.example.duxingmaopu.ui.screens.ProfileScreen
import com.example.duxingmaopu.ui.screens.RecognizeScreen
import com.example.duxingmaopu.ui.theme.CreamColors

private enum class BottomTab(val label: String, val icon: ImageVector) {
  GENEALOGY("猫谱", Icons.Rounded.Pets),
  MAP("喵地图", Icons.Rounded.Map),
  RECOGNIZE("识猫", Icons.Rounded.CameraAlt),
  PROFILE("我的", Icons.Rounded.Person),
}

@Composable
fun MainNavigation() {
  val context = LocalContext.current
  val repository = remember { CatRepository(context) }
  val uiState by repository.state.collectAsState()

  var currentTab by remember { mutableStateOf(BottomTab.GENEALOGY) }
  var detailCatId by remember { mutableStateOf<String?>(null) }

  var activeTicket by remember { mutableStateOf<FirstMeetTicket?>(null) }
  var isNewTicket by remember { mutableStateOf(false) }

  BackHandler(enabled = detailCatId != null) {
    detailCatId = null
  }

  Box(modifier = Modifier.fillMaxSize().background(CreamColors.Background)) {
    val activeDetailCat = uiState.cats.find { it.id == detailCatId }

    if (activeDetailCat != null) {
      val live = uiState.liveMap[activeDetailCat.id] ?: CatLiveStatus(activeDetailCat.id, "", 0)
      val heatmap = uiState.heatmapMap[activeDetailCat.id]!!
      val hasTicket = uiState.tickets.any { it.catId == activeDetailCat.id }

      CatDetailScreen(
        cat = activeDetailCat,
        liveStatus = live,
        heatmap = heatmap,
        hasTicket = hasTicket,
        onBack = { detailCatId = null },
        onRecordEncounter = { moodKey ->
          repository.recordEncounter(activeDetailCat.id, moodKey)
          Toast.makeText(context, "已记录偶遇 ✨", Toast.LENGTH_SHORT).show()
        },
        onRecordFeeding = {
          repository.recordFeeding(activeDetailCat.id)
          val updated = repository.state.value.liveMap[activeDetailCat.id]
          Toast.makeText(
            context,
            if (updated?.isFull == true) "干饭达标啦 🍚" else "已记录投喂 🥣",
            Toast.LENGTH_SHORT,
          ).show()
        },
        onVoteZone = { zoneKey, voteType ->
          repository.votePettingZone(activeDetailCat.id, zoneKey, voteType)
          Toast.makeText(
            context,
            if (voteType == "safe") "已标记为爽区 😊" else "已标记为雷区 😾",
            Toast.LENGTH_SHORT,
          ).show()
        },
        onPhotoUploaded = { uriString, ratio ->
          repository.updateCatCustomPhoto(activeDetailCat.id, uriString, ratio)
          val (isNew, ticket) = repository.unlockFirstMeetTicket(activeDetailCat.id, incrementPhoto = true)
          if (ticket != null) {
            isNewTicket = isNew
            activeTicket = ticket
          }
        },
        onOpenTicket = {
          val (isNew, ticket) = repository.unlockFirstMeetTicket(activeDetailCat.id, incrementPhoto = false)
          if (ticket != null) {
            isNewTicket = isNew
            activeTicket = ticket
          }
        },
      )
    } else {
      Crossfade(
        targetState = currentTab,
        animationSpec = tween(180),
        label = "tabCrossfade",
      ) { tab ->
        when (tab) {
          BottomTab.GENEALOGY -> CatGenealogyScreen(
            uiState = uiState,
            onSelectCat = { detailCatId = it.id },
          )
          BottomTab.MAP -> CampusMapScreen(
            uiState = uiState,
            onSelectCatDetail = { detailCatId = it.id },
            onRecordEncounter = { catId, moodKey ->
              repository.recordEncounter(catId, moodKey)
              Toast.makeText(context, "已记录偶遇，成大地图气泡已点亮 ✨", Toast.LENGTH_SHORT).show()
            },
            onRecordFeeding = { catId ->
              repository.recordFeeding(catId)
              Toast.makeText(context, "已更新今日饱腹度 🥣", Toast.LENGTH_SHORT).show()
            },
          )
          BottomTab.RECOGNIZE -> RecognizeScreen(
            uiState = uiState,
            onSelectCat = { detailCatId = it.id },
            onUnlockTicket = { catId ->
              val (isNew, ticket) = repository.unlockFirstMeetTicket(catId, incrementPhoto = true)
              if (ticket != null) {
                isNewTicket = isNew
                activeTicket = ticket
              }
            },
          )
          BottomTab.PROFILE -> ProfileScreen(
            uiState = uiState,
            onOpenTicket = { ticket ->
              isNewTicket = false
              activeTicket = ticket
            },
          )
        }
      }

      // 精调比例的悬浮奶油底栏：56dp 纤薄高度 + 四栏对称节奏 + 紧贴手势条安全区
      CreamFloatingTabBar(
        currentTab = currentTab,
        onSelectTab = { currentTab = it },
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .navigationBarsPadding()
          .padding(start = 22.dp, end = 22.dp, bottom = 8.dp),
      )
    }

    // 全局初见纪念票根弹窗
    val ticketToShow = activeTicket
    if (ticketToShow != null) {
      FirstMeetTicketDialog(
        ticket = ticketToShow,
        isNew = isNewTicket,
        onSaveToGallery = {
          val ok = repository.saveTicketToGallery(ticketToShow)
          Toast.makeText(
            context,
            if (ok) "高清票根已保存到相册 (Pictures/DuxingMaopu) 🎫" else "保存失败，请检查存储权限",
            Toast.LENGTH_LONG,
          ).show()
        },
        onDismiss = { activeTicket = null },
      )
    }
  }
}

@Composable
private fun CreamFloatingTabBar(
  currentTab: BottomTab,
  onSelectTab: (BottomTab) -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptic = LocalHapticFeedback.current
  Surface(
    modifier = modifier
      .fillMaxWidth()
      .height(56.dp),
    shape = RoundedCornerShape(28.dp),
    color = Color(0xF7FFFDF9),
    border = BorderStroke(0.8.dp, CreamColors.Border),
    shadowElevation = 8.dp,
  ) {
    Row(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 6.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      BottomTab.entries.forEach { tab ->
        val selected = tab == currentTab
        val bgColor by animateColorAsState(
          targetValue = if (selected) CreamColors.PrimaryLight else Color.Transparent,
          animationSpec = tween(180),
          label = "tabBg",
        )
        val tintColor by animateColorAsState(
          targetValue = if (selected) CreamColors.PrimaryText else CreamColors.InkMuted,
          animationSpec = tween(180),
          label = "tabTint",
        )

        Column(
          modifier = Modifier
            .weight(1f)
            .fillMaxSize()
            .clip(RoundedCornerShape(22.dp))
            .background(bgColor)
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
            ) {
              if (!selected) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSelectTab(tab)
              }
            },
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          Icon(
            imageVector = tab.icon,
            contentDescription = tab.label,
            tint = tintColor,
            modifier = Modifier.size(20.dp),
          )
          Spacer(Modifier.height(1.dp))
          Text(
            text = tab.label,
            fontSize = 10.sp,
            lineHeight = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = tintColor,
          )
        }
      }
    }
  }
}
