package com.example.duxingmaopu.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 奶油治愈极简风配色体系（与微信小程序 miniprogram/app.wxss 1:1 对齐）
 */
object CreamColors {
  val Background = Color(0xFFFAF6F0)      // 温暖奶油燕麦白
  val Surface = Color(0xFFFFFFFF)         // 纯净奶油白卡片
  val SurfaceSubtle = Color(0xFFF6F0E8)   // 浅杏仁柔底
  val Border = Color(0xFFEDE4D8)          // 细微暖边

  val Primary = Color(0xFFE8A868)         // 焦糖烤杏仁暖橘
  val PrimaryDeep = Color(0xFFD68E49)     // 深焦糖按下态
  val PrimaryLight = Color(0xFFFFF3E4)    // 浅杏仁奶底
  val PrimaryText = Color(0xFF7C4D25)     // 焦糖拿铁棕文字

  val InkMain = Color(0xFF3D312A)         // 深烘焙可可棕正文
  val InkSecondary = Color(0xFF7A6A5F)    // 暖灰棕副文
  val InkMuted = Color(0xFFA89A8E)        // 浅拿铁灰辅助文字

  val SageGreen = Color(0xFF68A985)       // 治愈鼠尾草绿（爽区/吃饱达标/30分钟实时）
  val SageGreenDark = Color(0xFF3E7B5A)   // 深鼠尾草文字
  val SageGreenBg = Color(0xFFEDF7F1)     // 浅绿柔底

  val CoralRed = Color(0xFFDF7A6E)        // 陶土珊瑚红（雷区警告）
  val CoralRedDark = Color(0xFFC85E52)    // 深珊瑚文字
  val CoralRedBg = Color(0xFFFDF1EF)      // 浅红柔底
}

private val CreamColorScheme = lightColorScheme(
  primary = CreamColors.Primary,
  onPrimary = Color.White,
  primaryContainer = CreamColors.PrimaryLight,
  onPrimaryContainer = CreamColors.PrimaryText,
  secondary = CreamColors.SageGreen,
  onSecondary = Color.White,
  secondaryContainer = CreamColors.SageGreenBg,
  onSecondaryContainer = CreamColors.SageGreenDark,
  error = CreamColors.CoralRed,
  errorContainer = CreamColors.CoralRedBg,
  background = CreamColors.Background,
  onBackground = CreamColors.InkMain,
  surface = CreamColors.Surface,
  onSurface = CreamColors.InkMain,
  surfaceVariant = CreamColors.SurfaceSubtle,
  onSurfaceVariant = CreamColors.InkSecondary,
  outline = CreamColors.Border,
)

private val CreamTypography = Typography(
  headlineMedium = TextStyle(
    fontSize = 24.sp,
    lineHeight = 32.sp,
    fontWeight = FontWeight.Bold,
    color = CreamColors.InkMain,
  ),
  titleLarge = TextStyle(
    fontSize = 20.sp,
    lineHeight = 28.sp,
    fontWeight = FontWeight.SemiBold,
    color = CreamColors.InkMain,
  ),
  titleMedium = TextStyle(
    fontSize = 16.sp,
    lineHeight = 22.sp,
    fontWeight = FontWeight.SemiBold,
    color = CreamColors.InkMain,
  ),
  bodyMedium = TextStyle(
    fontSize = 14.sp,
    lineHeight = 21.sp,
    fontWeight = FontWeight.Normal,
    color = CreamColors.InkSecondary,
  ),
  labelMedium = TextStyle(
    fontSize = 12.sp,
    lineHeight = 16.sp,
    fontWeight = FontWeight.Medium,
    color = CreamColors.InkMuted,
  ),
)

private val CreamShapes = Shapes(
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(18.dp),
  large = RoundedCornerShape(24.dp),
  extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun DuxingMaopuTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = CreamColorScheme,
    typography = CreamTypography,
    shapes = CreamShapes,
    content = content,
  )
}
