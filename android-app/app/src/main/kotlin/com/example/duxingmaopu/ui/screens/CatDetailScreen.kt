package com.example.duxingmaopu.ui.screens

import android.graphics.BitmapFactory
import android.widget.Toast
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.duxingmaopu.data.CampusCat
import com.example.duxingmaopu.data.CatLiveStatus
import com.example.duxingmaopu.data.PettingHeatmapData
import com.example.duxingmaopu.ui.components.CatLiveStatusCard
import com.example.duxingmaopu.ui.components.PettingHeatmapCard
import com.example.duxingmaopu.ui.theme.CreamColors
import java.io.File
import java.io.FileOutputStream

@Composable
fun CatDetailScreen(
  cat: CampusCat,
  liveStatus: CatLiveStatus,
  heatmap: PettingHeatmapData,
  hasTicket: Boolean,
  onBack: () -> Unit,
  onRecordEncounter: (String) -> Unit,
  onRecordFeeding: () -> Unit,
  onVoteZone: (String, String) -> Unit,
  onPhotoUploaded: (localPath: String, aspectRatio: Float) -> Unit,
  onOpenTicket: () -> Unit,
) {
  val context = LocalContext.current

  // 真实相册选图：完整保留手机原图宽高比并落盘，首页瀑布流立即以原比例高清更新！
  val photoPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri ->
    if (uri != null) {
      runCatching {
        val dir = File(context.filesDir, "cat_photos").apply { mkdirs() }
        val outFile = File(dir, "${cat.id}_${System.currentTimeMillis()}.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
          FileOutputStream(outFile).use { output -> input.copyTo(output) }
        }
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(outFile.absolutePath, opts)
        val ratio = if (opts.outWidth > 0 && opts.outHeight > 0) {
          opts.outWidth.toFloat() / opts.outHeight.toFloat()
        } else 0.75f
        onPhotoUploaded(outFile.absolutePath, ratio)
        Toast.makeText(context, "新猫照已按原比例收录 ✨", Toast.LENGTH_SHORT).show()
      }.onFailure {
        Toast.makeText(context, "读取照片失败，请重试", Toast.LENGTH_SHORT).show()
      }
    }
  }

  val displayRatio = cat.photoAspectRatio.coerceIn(0.62f, 1.65f)
  val customBitmap = remember(cat.customPhotoPath) {
    cat.customPhotoPath?.takeIf { File(it).exists() }?.let { BitmapFactory.decodeFile(it) }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(CreamColors.Background)
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(horizontal = 16.dp)
    ) {
      Spacer(Modifier.height(8.dp))

      // 奶油极简顶栏
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .clickable(onClick = onBack),
          shape = CircleShape,
          color = CreamColors.Surface,
          border = BorderStroke(0.8.dp, CreamColors.Border),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回", tint = CreamColors.InkMain, modifier = Modifier.size(19.dp))
          }
        }

        Text("猫猫档案", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = CreamColors.InkMain)

        Surface(
          modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onOpenTicket),
          shape = RoundedCornerShape(999.dp),
          color = CreamColors.PrimaryLight,
          border = BorderStroke(0.8.dp, CreamColors.Primary.copy(alpha = 0.4f)),
        ) {
          Text(
            text = if (hasTicket) "🎫 我的票根" else "🎫 打卡初见",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = CreamColors.PrimaryText,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          )
        }
      }

      Spacer(Modifier.height(14.dp))

      // 原比例高清猫咪肖像（不裁切，完整展示用户拍的横图或竖图）
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .aspectRatio(displayRatio),
        shape = RoundedCornerShape(26.dp),
        color = CreamColors.SurfaceSubtle,
        shadowElevation = 4.dp,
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
      }

      Spacer(Modifier.height(14.dp))

      // 猫咪名称与核心标签
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(cat.name, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = CreamColors.InkMain)
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(CreamColors.PrimaryLight)
            .padding(horizontal = 10.dp, vertical = 3.dp)
        ) {
          Text("${cat.colour} · ${cat.gender}", fontSize = 12.sp, color = CreamColors.PrimaryText, fontWeight = FontWeight.Medium)
        }
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (cat.sterilized) CreamColors.SageGreenBg else CreamColors.SurfaceSubtle)
            .padding(horizontal = 10.dp, vertical = 3.dp)
        ) {
          Text(
            if (cat.sterilized) "已绝育" else "待绝育",
            fontSize = 12.sp,
            color = if (cat.sterilized) CreamColors.SageGreenDark else CreamColors.InkSecondary,
          )
        }
      }

      Spacer(Modifier.height(14.dp))

      // 核心体验 1：30 分钟偶遇 & 防喂撑饱腹条
      CatLiveStatusCard(
        status = liveStatus,
        onRecordEncounter = onRecordEncounter,
        onRecordFeeding = onRecordFeeding,
      )

      Spacer(Modifier.height(14.dp))

      // 核心体验 2：交互式撸猫安全热力图
      PettingHeatmapCard(
        heatmap = heatmap,
        onVoteZone = onVoteZone,
      )

      Spacer(Modifier.height(14.dp))

      // 极简猫咪档案卡
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = CreamColors.Surface,
        border = BorderStroke(0.8.dp, CreamColors.Border.copy(alpha = 0.85f)),
        shadowElevation = 2.dp,
      ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
          Text("基本信息", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = CreamColors.InkMain)
          ProfileRow("成大常驻地", "${cat.campus} · ${cat.area}")
          ProfileRow("预估生日", cat.birthday)
          ProfileRow("性格特点", cat.character)
          ProfileRow("日常习惯", cat.habit)
        }
      }

      Spacer(Modifier.height(18.dp))

      // 底部主按钮：从相册选一张真猫照片并按原比例更新首页瀑布流 + 解锁初见票根
      Button(
        onClick = {
          photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp),
        shape = RoundedCornerShape(999.dp),
        colors = ButtonDefaults.buttonColors(containerColor = CreamColors.Primary, contentColor = Color.White),
      ) {
        Icon(Icons.Rounded.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("上传新猫照（原比例展示 · 领票根）", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
      }

      Spacer(Modifier.height(24.dp))
    }
  }
}

@Composable
private fun ProfileRow(label: String, value: String) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(label, fontSize = 13.sp, color = CreamColors.InkMuted)
    Spacer(Modifier.width(16.dp))
    Text(value, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = CreamColors.InkMain)
  }
}
