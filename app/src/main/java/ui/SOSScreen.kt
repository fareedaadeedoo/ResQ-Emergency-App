package ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.drawscope.Stroke

private val BrandRed     = Color(0xFF7B0000)
private val BrandRedMid  = Color(0xFF9B1C1C)
private val BrandRedDeep = Color(0xFF4A0000)
private val SurfaceBg    = Color(0xFFFDF5F5)
private val CardWhite    = Color(0xFFFFFFFF)

@Composable
fun SOSScreen(locationText: String, onSosClick: () -> Unit) {
    var isCountingDown by remember { mutableStateOf(false) }
    var ticks          by remember { mutableIntStateOf(5) }

    LaunchedEffect(isCountingDown, ticks) {
        if (isCountingDown && ticks > 0) { delay(1000); ticks-- }
        else if (isCountingDown && ticks == 0) { isCountingDown = false; ticks = 5; onSosClick() }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f, targetValue = 1.07f,
        animationSpec = infiniteRepeatable(tween(1400), RepeatMode.Reverse), label = "scale"
    )

    Column(
        modifier = Modifier.fillMaxSize().background(SurfaceBg)
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Location Card
        Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
            color = CardWhite, shadowElevation = 8.dp) {
            Row(modifier = Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(48.dp).background(BrandRed.copy(0.10f), CircleShape),
                    contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.GpsFixed, null, tint = BrandRed, modifier = Modifier.size(24.dp))
                }
                Spacer(Modifier.width(16.dp))
                Column {
                    Text("ตำแหน่งปัจจุบัน", fontSize = 13.sp, fontWeight = FontWeight.Bold,
                        color = BrandRed, letterSpacing = 0.3.sp)
                    Spacer(Modifier.height(3.dp))
                    Text(locationText, fontSize = 15.sp, fontWeight = FontWeight.Medium,
                        color = Color(0xFF1A1A1A), lineHeight = 21.sp)
                }
            }
        }

        // Center
        if (isCountingDown) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("กำลังส่งสัญญาณฉุกเฉินใน", fontSize = 18.sp,
                    fontWeight = FontWeight.Medium, color = Color(0xFF555555))
                Spacer(Modifier.height(32.dp))
                CountdownCircle(ticks, 5, BrandRed)
                Spacer(Modifier.height(32.dp))
                OutlinedButton(
                    onClick = { isCountingDown = false; ticks = 5 },
                    shape   = RoundedCornerShape(16.dp),
                    colors  = ButtonDefaults.outlinedButtonColors(contentColor = BrandRed),
                    border  = androidx.compose.foundation.BorderStroke(2.dp, BrandRed),
                    modifier = Modifier.height(52.dp).widthIn(min = 160.dp)
                ) {
                    Icon(Icons.Default.Cancel, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("ยกเลิก", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                }
            }
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("แตะเพื่อขอความช่วยเหลือฉุกเฉิน",
                    color = Color(0xFF777777), fontSize = 17.sp,
                    fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
                Spacer(Modifier.height(32.dp))
                Box(contentAlignment = Alignment.Center,
                    modifier = Modifier.size(280.dp).scale(scale)) {
                    Box(modifier = Modifier.size(280.dp).background(
                        Brush.radialGradient(listOf(BrandRed.copy(0.20f), Color.Transparent)), CircleShape))
                    Surface(onClick = { isCountingDown = true }, shape = CircleShape,
                        modifier = Modifier.size(230.dp).shadow(24.dp, CircleShape),
                        color = Color.Transparent) {
                        Box(contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize()
                                .background(Brush.radialGradient(listOf(BrandRedMid, BrandRedDeep)), CircleShape)
                                .border(4.dp, Color.White.copy(0.18f), CircleShape)) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("SOS", fontSize = 70.sp, fontWeight = FontWeight.Black,
                                    color = Color.White, letterSpacing = (-1).sp)
                                Text("ขอความช่วยเหลือ", fontSize = 15.sp,
                                    color = Color.White.copy(0.85f), fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        // Footer
        Surface(shape = RoundedCornerShape(16.dp), color = BrandRed.copy(0.07f),
            modifier = Modifier.fillMaxWidth()) {
            Text("ระบบจะส่งตำแหน่งและข้อมูลทางการแพทย์ของคุณโดยอัตโนมัติ",
                fontSize = 14.sp, color = Color(0xFF666666), textAlign = TextAlign.Center,
                lineHeight = 22.sp,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp))
        }
    }
}

@Composable
fun CountdownCircle(ticks: Int, total: Int, color: Color) {
    val progress by animateFloatAsState(ticks / total.toFloat(), tween(800), label = "p")
    Box(contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(190.dp)) {
            drawArc(color.copy(0.15f), -90f, 360f, false, style = Stroke(20f, cap = StrokeCap.Round))
            drawArc(color, -90f, 360f * progress, false, style = Stroke(20f, cap = StrokeCap.Round))
        }
        Text("$ticks", fontSize = 60.sp, fontWeight = FontWeight.Bold, color = color)
    }
}