package ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.ui.zIndex

// ── Tokens ─────────────────────────────────────────────────────
private val BarColor    = Color(0xFF7B0000)   // เลือดหมู
private val BubbleColor = Color(0xFF0D0A2E)   // navy
private val LabelOn     = Color.White
private val LabelOff    = Color.White.copy(alpha = 0.50f)

// ── Sizes (ปรับที่นี่ที่เดียว) ──────────────────────────────────
private val BAR_H      = 64.dp    // ความสูงแถบแดง
private val BUBBLE_D   = 58.dp    // เส้นผ่าศูนย์กลาง bubble
private val DIP_EXTRA  = 10.dp    // ช่อง cutout กว้างกว่า bubble ข้างละเท่านี้
private val CORNER_R   = 26.dp    // มุมโค้งของ bar
// ───────────────────────────────────────────────────────────────

data class NavItem(val icon: ImageVector, val label: String)

@Composable
fun ResQBottomNav(
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val items = listOf(
        NavItem(Icons.Default.Warning,  "SOS"),
        NavItem(Icons.Default.GpsFixed, "สถานที่"),
        NavItem(Icons.Default.Settings, "ตั้งค่า"),
    )

    val density   = LocalDensity.current
    val barHpx    = with(density) { BAR_H.toPx() }
    val bubbleRpx = with(density) { (BUBBLE_D / 2).toPx() }
    val dipRpx    = bubbleRpx + with(density) { DIP_EXTRA.toPx() }
    val cornerPx  = with(density) { CORNER_R.toPx() }

    // Bubble โผล่เหนือ bar ครึ่งนึง → ต้องการพื้นที่เหนือ bar = ครึ่ง bubble
    val overlapDp = BUBBLE_D / 2
    val totalH    = BAR_H + overlapDp

    // Animate cutout position
    val cutoutFrac by animateFloatAsState(
        targetValue   = (selectedIndex + 0.5f) / items.size,
        animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
        label         = "cx"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(totalH)
            // วาด bar พร้อม cutout ด้วย Canvas
            .drawBehind {
                val w      = size.width
                val barTop = size.height - barHpx
                val cx     = w * cutoutFrac

                val path = Path().apply {
                    moveTo(0f, barTop + cornerPx)
                    quadraticTo(0f, barTop, cornerPx, barTop)

                    // ไหล่ซ้ายของ dip
                    lineTo(cx - dipRpx - cornerPx * 0.4f, barTop)
                    quadraticTo(cx - dipRpx, barTop, cx - dipRpx, barTop + dipRpx * 0.25f)
                    // ก้นโค้ง — ลึกพอดีให้ bubble นั่งพอดี
                    quadraticTo(cx, barTop + dipRpx * 0.82f, cx + dipRpx, barTop + dipRpx * 0.25f)
                    // ไหล่ขวา
                    quadraticTo(cx + dipRpx, barTop, cx + dipRpx + cornerPx * 0.4f, barTop)

                    lineTo(w - cornerPx, barTop)
                    quadraticTo(w, barTop, w, barTop + cornerPx)
                    lineTo(w, size.height)
                    lineTo(0f, size.height)
                    close()
                }

                // เงาบาง ๆ ใต้ path
                drawPath(path, Color.Black.copy(alpha = 0.18f))
                drawPath(path, BarColor)
            }
    ) {
        Row(
            modifier              = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            items.forEachIndexed { index, item ->
                val isSelected = selectedIndex == index

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication        = null,
                            onClick           = { onTabSelected(index) }
                        ),
                    // จัด content ให้ติดบนสุดของ Box
                    // → bubble จะนั่งอยู่ในพื้นที่ overlapDp ที่โผล่เหนือ bar พอดี
                    contentAlignment = Alignment.TopCenter
                ) {
                    if (isSelected) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier            = Modifier.padding(top = 2.dp)
                        ) {
                            // Glow + Bubble
                            Box(contentAlignment = Alignment.Center) {
                                // Glow ring
                                Box(
                                    Modifier
                                        .size(BUBBLE_D + 14.dp)
                                        .background(
                                            Brush.radialGradient(
                                                listOf(BubbleColor.copy(0.38f), Color.Transparent)
                                            ),
                                            CircleShape
                                        )
                                )
                                // Bubble circle
                                Box(
                                    modifier = Modifier
                                        .size(BUBBLE_D)
                                        .shadow(
                                            elevation    = 14.dp,
                                            shape        = CircleShape,
                                            ambientColor = Color.Black.copy(0.55f),
                                            spotColor    = BubbleColor.copy(0.75f)
                                        )
                                        .background(BubbleColor, CircleShape)
                                        .zIndex(2f),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        item.icon, item.label,
                                        tint     = Color.White,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }

                            // Label อยู่ในแถบแดง ใต้ bubble
                            Spacer(Modifier.height(4.dp))
                            Text(
                                item.label,
                                fontSize   = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color      = LabelOn
                            )
                        }
                    } else {
                        // Inactive — วางกึ่งกลางพื้นที่แถบแดง (ครึ่งล่างของ Box)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 10.dp)
                        ) {
                            Icon(
                                item.icon, item.label,
                                tint     = LabelOff,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(item.label, fontSize = 13.sp, color = LabelOff)
                        }
                    }
                }
            }
        }
    }
}