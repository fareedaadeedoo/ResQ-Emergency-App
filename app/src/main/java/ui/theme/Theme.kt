package ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = ResQRed,
    secondary = ResQRedLight,
    tertiary = Color(0xFF1976D2), // สีน้ำเงิน Safety สำหรับฟีเจอร์อื่นๆ
    background = BackgroundGray,
    surface = Color.White,
    onPrimary = Color.White,
    onBackground = TextPrimary
)

@Composable
fun ResQTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = Typography, // พรุ่งนี้มาแก้ฟอนต์ตรงนี้
        content = content
    )
}