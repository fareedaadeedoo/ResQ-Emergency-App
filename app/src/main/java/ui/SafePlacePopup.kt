package ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

private val BrandRed  = Color(0xFF7B0000)
private val NavGreen  = Color(0xFF2E7D32)
private val CardWhite = Color(0xFFFFFFFF)

@Composable
fun SafePlacePopup(show: Boolean, hospitalName: String, hospitalPhone: String,
                   targetLat: Double, targetLng: Double, onDismiss: () -> Unit) {
    if (!show) return
    val context = LocalContext.current
    val isReady = targetLat != 0.0

    Dialog(onDismissRequest = onDismiss) {
        Card(modifier = Modifier.fillMaxWidth().padding(8.dp),
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = CardWhite),
            elevation = CardDefaults.cardElevation(18.dp)) {
            Column(modifier = Modifier.padding(30.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {

                Box(modifier = Modifier.size(72.dp)
                    .background(BrandRed.copy(0.10f), CircleShape),
                    contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.LocalHospital, null, tint = BrandRed, modifier = Modifier.size(36.dp))
                }
                Spacer(Modifier.height(18.dp))
                Text("สถานที่ปลอดภัยที่แนะนำ", fontSize = 13.sp,
                    color = Color(0xFF999999), letterSpacing = 0.5.sp)
                Spacer(Modifier.height(6.dp))
                Text(hospitalName, fontSize = 21.sp, fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center, color = Color(0xFF1A1A1A), lineHeight = 28.sp)

                HorizontalDivider(modifier = Modifier.padding(vertical = 22.dp),
                    thickness = 1.dp, color = Color(0xFFF0F0F0))

                Button(
                    onClick = { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$hospitalPhone"))) },
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRed)
                ) {
                    Icon(Icons.Default.Call, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("โทรฉุกเฉิน ($hospitalPhone)", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }

                Spacer(Modifier.height(12.dp))

                Button(
                    onClick = {
                        val uri = if (isReady) "google.navigation:q=$targetLat,$targetLng"
                        else "geo:0,0?q=$hospitalName"
                        val mapIntent = Intent(Intent.ACTION_VIEW, Uri.parse(uri))
                            .setPackage("com.google.android.apps.maps")
                        if (mapIntent.resolveActivity(context.packageManager) != null) {
                            context.startActivity(mapIntent)
                        } else {
                            // fallback: เปิด browser แทนถ้าไม่มี Google Maps
                            val fallbackUri = "https://www.google.com/maps/dir/?api=1&destination=$targetLat,$targetLng"
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUri)))
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isReady) NavGreen.copy(0.12f) else Color(0xFFF5F5F5),
                        contentColor   = if (isReady) NavGreen else Color(0xFF888888)
                    ),
                    elevation = ButtonDefaults.buttonElevation(0.dp)
                ) {
                    if (isReady) {
                        Icon(Icons.Default.Navigation, null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("นำทางไปจุดนี้", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    } else {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = Color(0xFF888888))
                        Spacer(Modifier.width(8.dp))
                        Text("กำลังรอพิกัด...", fontSize = 16.sp)
                    }
                }

                TextButton(onClick = onDismiss, modifier = Modifier.padding(top = 4.dp)) {
                    Text("ปิด", color = Color(0xFFAAAAAA), fontSize = 15.sp)
                }
            }
        }
    }
}