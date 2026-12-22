package com.example.duxingmaopu.ui.screens

import android.graphics.BitmapFactory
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.duxingmaopu.data.CampusCat
import com.example.duxingmaopu.data.CatLiveStatus
import com.example.duxingmaopu.data.MaopuUiState
import com.example.duxingmaopu.ui.theme.CreamColors
import java.io.File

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
    // 顶部清爽成大标题区
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Bottom,
    ) {
      Column {
        Text("成大猫谱", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = CreamColors.InkMain)
        Text("原比例高清记录 · 成都大学校园猫咪图鉴", fontSize = 11.sp, color = CreamColors.InkMuted)
      }
      val liveCount = uiState.liveMap.values.count { it.isLive }
      if (liveCount > 0) {
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = CreamColors.SageGreenBg,
        ) {
          Text(
            "✨ $liveCount 只刚被偶遇",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = CreamColors.SageGreenDark,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }
    }

    // 纤细奶油胶囊搜索栏
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp)
        .height(42.dp),
      shape = RoundedCornerShape(999.dp),
      color = CreamColors.Surface,
      border = BorderStroke(0.8.dp, CreamColors.Border),
    ) {
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(Icons.Rounded.Search, contentDescription = null, tint = CreamColors.InkMuted, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Box(modifier = Modifier.weight(1f)) {
          if (query.isEmpty()) {
            Text("搜猫名、图书馆/翠鸣湖、性格…", fontSize = 13.sp, color = CreamColors.InkMuted)
          }
          BasicTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            textStyle = TextStyle(fontSize = 13.sp, color = CreamColors.InkMain),
            modifier = Modifier.fillMaxWidth(),
          )
        }
        if (query.isNotEmpty()) {
          Icon(
            Icons.Rounded.Close,
            contentDescription = "清除",
            tint = CreamColors.InkMuted,
            modifier = Modifier
              .size(16.dp)
              .clickable { query = "" },
          )
        }
      }
    }

    Spacer(Modifier.height(10.dp))

    // 花色筛选胶囊
    LazyRow(
      contentPadding = PaddingValues(horizontal = 16.dp),
      horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
      items(colourFilters) { colour ->
        val active = colour == selectedColour
        Surface(
          modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable { selectedColour = colour },
          shape = RoundedCornerShape(999.dp),
          color = if (active) CreamColors.PrimaryLight else CreamColors.Surface,
          border = BorderStroke(0.8.dp, if (active) CreamColors.Primary else CreamColors.Border),
        ) {
          Text(
            text = colour,
            fontSize = 12.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            color = if (active) CreamColors.PrimaryText else CreamColors.InkSecondary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
          )
        }
      }
    }

    Spacer(Modifier.height(10.dp))

    // 小红书风双列不裁切瀑布流：无论横屏还是竖屏，均严格按拍摄原始比例完整呈现！
    LazyVerticalStaggeredGrid(
      columns = StaggeredGridCells.Fixed(2),
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 2.dp, bottom = 92.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalItemSpacing = 10.dp,
    ) {
      items(filteredCats, key = { it.id }) { cat ->
        val live = uiState.liveMap[cat.id]
        XiaohongshuCatCard(
          cat = cat,
          live = live,
          onClick = { onSelectCat(cat) },
        )
      }
    }
  }
}

@Composable
private fun XiaohongshuCatCard(
  cat: CampusCat,
  live: CatLiveStatus?,
  onClick: () -> Unit,
) {
  // 温和限定极端长图范围（0.60 ~ 1.65），常规手机 9:16、3:4、4:3、16:9 均 100% 完整展示不裁切
  val displayRatio = cat.photoAspectRatio.coerceIn(0.60f, 1.65f)
  val customBitmap = remember(cat.customPhotoPath) {
    cat.customPhotoPath?.takeIf { File(it).exists() }?.let { BitmapFactory.decodeFile(it) }
  }

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(20.dp))
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(20.dp),
    color = CreamColors.Surface,
    border = BorderStroke(0.75.dp, CreamColors.Border.copy(alpha = 0.85f)),
    shadowElevation = 2.dp,
  ) {
    Column {
      // 完整原比例图片区（ContentScale.FillWidth 保证画面左右铺满、上下按原比例撑开，零裁切！）
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .aspectRatio(displayRatio)
          .background(CreamColors.SurfaceSubtle)
      ) {
        if (customBitmap != null) {
          Image(
            bitmap = customBitmap.asImageBitmap(),
            contentDescription = cat.name,
            contentScale = ContentScale.FillWidth,
            modifier = Modifier.fillMaxSize(),
          )
        } else {
          Image(
            painter = painterResource(id = cat.photoRes),
            contentDescription = cat.name,
            contentScale = ContentScale.FillWidth,
            modifier = Modifier.fillMaxSize(),
          )
        }

        // 左上角轻巧 30 分钟实时偶遇小胶囊
        if (live != null && live.isLive) {
          Surface(
            modifier = Modifier
              .align(Alignment.TopStart)
              .padding(8.dp),
            shape = RoundedCornerShape(999.dp),
            color = Color(0xEBEDF7F1),
            border = BorderStroke(0.75.dp, CreamColors.SageGreen.copy(alpha = 0.5f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(CreamColors.SageGreen))
              Spacer(Modifier.width(4.dp))
              Text(
                live.encounterAgoText(),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = CreamColors.SageGreenDark,
              )
            }
          }
        }

        // 右下角饱腹小标
        if (live != null && live.isFull) {
          Surface(
            modifier = Modifier
              .align(Alignment.BottomEnd)
              .padding(8.dp),
            shape = RoundedCornerShape(999.dp),
            color = Color(0xCC3D312A),
          ) {
            Text(
              "🍚 已吃饱",
              fontSize = 9.sp,
              color = Color(0xFFFFF8EE),
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            )
          }
        }
      }

      // 精致紧凑图文底部（小红书呼吸感排版）
      Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.weight(1f),
          ) {
            Text(
              text = cat.name,
              fontSize = 15.sp,
              fontWeight = FontWeight.Bold,
              color = CreamColors.InkMain,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            val genderColor = if (cat.gender == "公") Color(0xFF5B89B8) else Color(0xFFD47A96)
            Text(
              text = if (cat.gender == "公") "♂" else "♀",
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              color = genderColor,
            )
          }
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(999.dp))
              .background(if (cat.sterilized) CreamColors.SageGreenBg else CreamColors.PrimaryLight)
              .padding(horizontal = 6.dp, vertical = 2.dp)
          ) {
            Text(
              text = if (cat.sterilized) "已绝育" else "待绝育",
              fontSize = 9.sp,
              fontWeight = FontWeight.Medium,
              color = if (cat.sterilized) CreamColors.SageGreenDark else CreamColors.PrimaryText,
            )
          }
        }

        Spacer(Modifier.height(4.dp))
        Text(
          text = cat.character,
          fontSize = 12.sp,
          color = CreamColors.InkSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(5.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = CreamColors.Primary, modifier = Modifier.size(12.dp))
          Spacer(Modifier.width(2.dp))
          Text(
            text = cat.area,
            fontSize = 11.sp,
            color = CreamColors.InkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}
