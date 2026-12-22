package com.example.duxingmaopu

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.duxingmaopu.ui.theme.CreamColors
import com.example.duxingmaopu.ui.theme.DuxingMaopuTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    // 沉浸式边到边奶油浅色状态栏与导航栏
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
    )

    setContent {
      DuxingMaopuTheme {
        Surface(
          modifier = Modifier.fillMaxSize(),
          color = CreamColors.Background,
        ) {
          MainNavigation()
        }
      }
    }
  }
}
