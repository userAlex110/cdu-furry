package com.example.duxingmaopu.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.duxingmaopu.data.CampusCat
import com.example.duxingmaopu.data.CatLiveStatus
import com.example.duxingmaopu.data.MaopuUiState
import com.example.duxingmaopu.ui.theme.CreamColors

@Composable
fun CatGenealogyScreen(
  uiState: MaopuUiState,
  onSelectCat: (CampusCat) -> Unit,
) {
  var query by remember { mutableStateOf("") }
  var selectedColour by remember { mutableStateOf("全部") }

  val colourFilters = remember(uiState.cats) {
    listOf("全部") + uiState.cats.map { it.colour }.distinct()
  }

  val filteredCats = remember(uiState.cats, query, selectedColour) {
    uiState.cats.filter { cat ->
      val matchColour = selectedColour == "全部" || cat.colour == selectedColour
      val q = query.trim()
      val matchQuery = q.isEmpty() || cat.name.contains(q, true) || cat.area.contains(q, true) || cat.character.contains(q, true)
      matchColour && matchQuery
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(CreamColors.Background)
      .statusBarsPadding()
  ) {
    // 顶部治愈系轻标题
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp, vertical = 12.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Bottom,
    ) {
      Column {
        Text("笃行猫谱", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = CreamColors.InkMain)
        Text("奶油极简版 · 记录校园毛茸茸的日常", fontSize = 12.sp, color = CreamColors.InkMuted)
      }
      val liveCount = uiState.liveMap.values.count { it.isLive }
      if (liveCount > 0) {
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = CreamColors.SageGreenBg,
        ) {
          Text(
            "✨ $liveCount 只刚刚被偶遇",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = CreamColors.SageGreenDark,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          )
        }
      }
    }

    // 圆润奶油胶囊搜索框
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .height(46.dp),
      shape = RoundedCornerShape(999.dp),
      color = CreamColors.Surface,
      border = BorderStroke(1.dp, CreamColors.Border),
      shadowElevation = 1.dp,
    ) {
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(Icons.Rounded.Search, contentDescription = null, tint = CreamColors.InkMuted, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Box(modifier = Modifier.weight(1f)) {
          if (query.isEmpty()) {
            Text("搜索猫猫名字、常驻地或性格…", fontSize = 14.sp, color = CreamColors.InkMuted)
          }
          BasicTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            textStyle = TextStyle(fontSize = 14.sp, color = CreamColors.InkMain),
            modifier = Modifier.fillMaxWidth(),
          )
        }
        if (query.isNotEmpty()) {
          Icon(
            Icons.Rounded.Close,
            contentDescription = "清除",
            tint = CreamColors.InkMuted,
            modifier = Modifier
              .size(18.dp)
              .clickable { query = "" },
          )
        }
      }
    }

    Spacer(Modifier.height(12.dp))

    // 花色胶囊横滑筛选
    LazyRow(
      contentPadding = PaddingValues(horizontal = 20.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      items(colourFilters) { colour ->
        val active = colour == selectedColour
        Surface(
          modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable { selectedColour = colour },
          shape = RoundedCornerShape(999.dp),
          color = if (active) CreamColors.PrimaryLight else CreamColors.Surface,
          border = BorderStroke(1.dp, if (active) CreamColors.Primary else CreamColors.Border),
        ) {
          Text(
            text = colour,
            fontSize = 12.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            color = if (active) CreamColors.PrimaryText else CreamColors.InkSecondary,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
          )
        }
      }
    }

    Spacer(Modifier.height(12.dp))

    // 猫猫奶油大圆角卡片列表
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 112.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      items(filteredCats, key = { it.id }) { cat ->
        val live = uiState.liveMap[cat.id]
        CatMinimalCard(
          cat = cat,
          live = live,
          onClick = { onSelectCat(cat) },
        )
      }
    }
  }
}

@Composable
private fun CatMinimalCard(
  cat: CampusCat,
  live: CatLiveStatus?,
  onClick: () -> Unit,
) {
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(28.dp))
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(28.dp),
    color = CreamColors.Surface,
    border = BorderStroke(1.dp, CreamColors.Border.copy(alpha = 0.85f)),
    shadowElevation = 3.dp,
  ) {
    Column {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(210.dp)
          .background(CreamColors.SurfaceSubtle)
      ) {
        Image(
          painter = painterResource(id = cat.photoRes),
          contentDescription = cat.name,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )

        // 30 分钟刚偶遇实时悬浮胶囊
        if (live != null && live.isLive) {
          Surface(
            modifier = Modifier
              .align(Alignment.TopStart)
              .padding(14.dp),
            shape = RoundedCornerShape(999.dp),
            color = Color(0xEEEDF7F1),
            border = BorderStroke(1.dp, CreamColors.SageGreen.copy(alpha = 0.45f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(CreamColors.SageGreen))
              Spacer(Modifier.width(6.dp))
              Text(
                "${live.encounterAgoText()} · ${live.moodText}",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = CreamColors.SageGreenDark,
              )
            }
          }
        }

        // 饱腹达标柔光角标
        if (live != null && live.isFull) {
          Surface(
            modifier = Modifier
              .align(Alignment.BottomEnd)
              .padding(14.dp),
            shape = RoundedCornerShape(999.dp),
            color = Color(0xD93D312A),
          ) {
            Text(
              "🍚 今日已吃饱",
              fontSize = 11.sp,
              color = Color(0xFFFFF8EE),
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }
      }

      Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(cat.name, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = CreamColors.InkMain)
            val genderColor = if (cat.gender == "公") Color(0xFF5B89B8) else Color(0xFFD47A96)
            val genderBg = if (cat.gender == "公") Color(0xFFEFF5FB) else Color(0xFFFDF2F5)
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(genderBg)
                .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
              Text(if (cat.gender == "公") "♂ 男孩" else "♀ 女孩", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = genderColor)
            }
          }

          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(999.dp))
              .background(if (cat.sterilized) CreamColors.SageGreenBg else CreamColors.PrimaryLight)
              .padding(horizontal = 10.dp, vertical = 3.dp)
          ) {
            Text(
              if (cat.sterilized) "已绝育" else "待绝育",
              fontSize = 11.sp,
              fontWeight = FontWeight.Medium,
              color = if (cat.sterilized) CreamColors.SageGreenDark else CreamColors.PrimaryText,
            )
          }
        }

        Spacer(Modifier.height(8.dp))
        Text("${cat.character} · ${cat.habit}", fontSize = 13.sp, color = CreamColors.InkSecondary)
        Spacer(Modifier.height(8.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = CreamColors.Primary, modifier = Modifier.size(15.dp))
          Spacer(Modifier.width(4.dp))
          Text("${cat.campus} · ${cat.area}", fontSize = 12.sp, color = CreamColors.InkMuted)
        }
      }
    }
  }
}
