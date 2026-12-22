package com.example.duxingmaopu.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.duxingmaopu.R
import com.example.duxingmaopu.data.FirstMeetTicket
import com.example.duxingmaopu.data.MaopuUiState
import com.example.duxingmaopu.ui.theme.CreamColors

@Composable
fun ProfileScreen(
  uiState: MaopuUiState,
  onOpenTicket: (FirstMeetTicket) -> Unit,
) {
  var showAboutDialog by remember { mutableStateOf(false) }

  if (showAboutDialog) {
    AlertDialog(
      onDismissRequest = { showAboutDialog = false },
      containerColor = CreamColors.Surface,
      shape = RoundedCornerShape(28.dp),
      title = { Text("我的足迹", fontWeight = FontWeight.Bold, color = CreamColors.InkMain) },
      text = {
        Text(
          "与微信小程序共用同一套「奶油治愈极简风」视觉语言与三大核心体验：\n\n" +
            "1. 30 分钟实时偶遇雷达 & 防喂撑饱腹条\n" +
            "2. 交互式撸猫安全热力图\n" +
            "3. 复古奶油初见纪念票根（支持高清保存相册）\n\n" +
            "当前为离线体验版，所有打卡、投票与票根均保存在你的手机本地，重启不丢失。",
          color = CreamColors.InkSecondary,
          fontSize = 13.sp,
          lineHeight = 20.sp,
        )
      },
      confirmButton = {
        TextButton(onClick = { showAboutDialog = false }) {
          Text("知道了", color = CreamColors.PrimaryText, fontWeight = FontWeight.SemiBold)
        }
      },
    )
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(CreamColors.Background)
      .statusBarsPadding()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 16.dp)
      .padding(bottom = 92.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Spacer(Modifier.height(22.dp))

    // 品牌徽标与名字
    Image(
      painter = painterResource(id = R.drawable.ic_launcher_foreground),
      contentDescription = "成大毛茸茸",
      contentScale = ContentScale.Crop,
      modifier = Modifier
        .size(84.dp)
        .clip(CircleShape)
        .background(CreamColors.PrimaryLight).border(3.dp, Color.White, CircleShape),
    )
    Spacer(Modifier.height(12.dp))
    Text("成大毛茸茸", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = CreamColors.InkMain)
    Spacer(Modifier.height(4.dp))
    Text("成都大学校园猫咪图鉴", fontSize = 12.sp, color = CreamColors.InkMuted)

    Spacer(Modifier.height(20.dp))

    // 1 张极简奶油数据统计卡
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(28.dp),
      color = CreamColors.Surface,
      border = BorderStroke(1.dp, CreamColors.Border.copy(alpha = 0.85f)),
      shadowElevation = 2.dp,
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(vertical = 18.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        StatColumn("${uiState.cats.size}", "只校园猫")
        Box(modifier = Modifier.width(1.dp).height(28.dp).background(CreamColors.Border))
        StatColumn("${uiState.photoCountTotal}", "张留影")
        Box(modifier = Modifier.width(1.dp).height(28.dp).background(CreamColors.Border))
        StatColumn("${uiState.tickets.size}", "张初见票根")
      }
    }

    Spacer(Modifier.height(18.dp))

    // 核心体验 3：我的初见纪念票夹
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(28.dp),
      color = CreamColors.Surface,
      border = BorderStroke(1.dp, CreamColors.Border.copy(alpha = 0.85f)),
      shadowElevation = 2.dp,
    ) {
      Column(modifier = Modifier.padding(vertical = 18.dp)) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("🎫 我的初见票夹", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = CreamColors.InkMain)
          Text("已收集 ${uiState.tickets.size} 张", fontSize = 12.sp, color = CreamColors.InkMuted)
        }

        Spacer(Modifier.height(14.dp))

        if (uiState.tickets.isNotEmpty()) {
          LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            items(uiState.tickets, key = { it.catId }) { ticket ->
              Column(
                modifier = Modifier
                  .width(102.dp)
                  .clip(RoundedCornerShape(22.dp))
                  .background(Brush.verticalGradient(listOf(Color(0xFFFFFBF5), CreamColors.PrimaryLight)))
                  .border(1.dp, CreamColors.Primary.copy(alpha = 0.3f), RoundedCornerShape(22.dp))
                  .clickable { onOpenTicket(ticket) }
                  .padding(vertical = 14.dp, horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Image(
                  painter = painterResource(id = ticket.photoRes),
                  contentDescription = ticket.catName,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .border(2.dp, Color.White, CircleShape),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                  ticket.catName,
                  fontSize = 14.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = CreamColors.InkMain,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                  ticket.serialText,
                  fontSize = 11.sp,
                  fontFamily = FontFamily.Monospace,
                  color = CreamColors.PrimaryText,
                )
              }
            }
          }
        } else {
          Text(
            "从相册选一张猫咪照片，解锁你的专属初见票根吧 ✨",
            fontSize = 13.sp,
            color = CreamColors.InkSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 20.dp, vertical = 12.dp),
          )
        }
      }
    }

    Spacer(Modifier.height(16.dp))

    // 极简信息入口卡
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(24.dp))
        .clickable { showAboutDialog = true },
      shape = RoundedCornerShape(24.dp),
      color = CreamColors.Surface,
      border = BorderStroke(1.dp, CreamColors.Border.copy(alpha = 0.85f)),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 18.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text("关于成大毛茸茸", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = CreamColors.InkMain)
          Spacer(Modifier.height(3.dp))
          Text("查看三大核心体验说明与云端同步方案", fontSize = 12.sp, color = CreamColors.InkMuted)
        }
        Text("查看 ›", fontSize = 14.sp, color = CreamColors.PrimaryText, fontWeight = FontWeight.Medium)
      }
    }
  }
}

@Composable
private fun StatColumn(value: String, label: String) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(value, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = CreamColors.PrimaryText)
    Spacer(Modifier.height(3.dp))
    Text(label, fontSize = 12.sp, color = CreamColors.InkMuted)
  }
}
