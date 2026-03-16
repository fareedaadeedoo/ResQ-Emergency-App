package ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.resq.logic.PlaceItem
import com.example.resq.logic.SOSManager

// --- 🎨 กำหนดโทนสี ResQ (Brand Red) ---
private val BrandRed      = Color(0xFF7B0000)
private val SurfaceBg     = Color(0xFFFDF5F5)
private val CardWhite     = Color(0xFFFFFFFF)
private val TextPrimary   = Color(0xFF1A1A1A)
private val TextSecondary = Color(0xFF888888)

// --- 📂 1. กำหนดหมวดหมู่และ Keyword ในการกรองข้อมูล ---
enum class PlaceCategory(val title: String, val icon: ImageVector, val keywords: List<String>) {
    ALL("ทั้งหมด", Icons.Default.AllInclusive, emptyList()),
    HOSPITAL("สถานพยาบาล", Icons.Default.LocalHospital, listOf("โรงพยาบาล", "Hospital", "คลินิก", "Medical", "ศูนย์แพทย์")),
    POLICE("สถานีตำรวจ", Icons.Default.Security, listOf("ตำรวจ", "Police", "สภ.", "สถานีตำรวจ")),
    RESCUE("กู้ภัย / ดับเพลิง", Icons.Default.FireTruck, listOf("กู้ภัย", "Rescue", "ดับเพลิง", "Fire")),
    PUBLIC("จุดปลอดภัย", Icons.Default.LocationCity, listOf("เขต", "อำเภอ", "ศาลากลาง", "Park", "เทศบาล"))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SafePlaceScreen(userLat: Double, userLng: Double) {
    val context = LocalContext.current
    val sosManager = remember { SOSManager(context) }

    var allPlaces by remember { mutableStateOf<List<PlaceItem>>(emptyList()) }
    var selectedCategory by remember { mutableStateOf(PlaceCategory.ALL) }
    var isLoading by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf(false) }

    val filteredPlaces = remember(allPlaces, selectedCategory) {
        if (selectedCategory == PlaceCategory.ALL) allPlaces
        else allPlaces.filter { place ->
            selectedCategory.keywords.any { keyword ->
                place.name.contains(keyword, ignoreCase = true)
            }
        }
    }

    LaunchedEffect(userLat, userLng) {
        if (userLat != 0.0 && userLng != 0.0) {
            isLoading = true
            loadError = false
            sosManager.fetchAllSafePlaces(userLat, userLng) { result ->
                allPlaces = result
                isLoading = false
                loadError = result.isEmpty()
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("SAFE PLACE", fontWeight = FontWeight.ExtraBold, color = Color.White) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BrandRed)
            )
        },
        containerColor = SurfaceBg
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {

            // --- 📑 3. แถบปุ่มเลือกหมวดหมู่ (Filter Chips) ---
            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(PlaceCategory.entries.toTypedArray()) { category ->
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = { selectedCategory = category },
                        label = { Text(category.title, fontSize = 12.sp) },
                        leadingIcon = { Icon(category.icon, null, modifier = Modifier.size(16.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BrandRed,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White
                        ),
                        shape = RoundedCornerShape(20.dp)
                    )
                }
            }

            // --- 📍 4. รายการสถานที่ปลอดภัยใกล้คุณ ---
            Box(modifier = Modifier.fillMaxSize()) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = BrandRed)
                } else if (loadError) {
                    Column(modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.WifiOff, null, tint = Color.LightGray,
                            modifier = Modifier.size(64.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("โหลดข้อมูลไม่สำเร็จ", color = TextSecondary, fontSize = 16.sp,
                            fontWeight = FontWeight.Medium)
                        Text("กรุณาตรวจสอบอินเทอร์เน็ตแล้วลองใหม่",
                            color = TextSecondary, fontSize = 13.sp)
                    }
                } else if (filteredPlaces.isEmpty()) {
                    EmptyListMessage(selectedCategory.title)
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filteredPlaces) { place ->
                            SafePlaceItemCard(place)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyListMessage(categoryTitle: String) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Default.SearchOff, null, tint = Color.LightGray, modifier = Modifier.size(64.dp))
        Spacer(Modifier.height(8.dp))
        Text("ไม่พบข้อมูลในหมวด $categoryTitle", color = TextSecondary)
    }
}

@Composable
fun SafePlaceItemCard(place: PlaceItem) {
    val context = LocalContext.current

    // --- 📞 5. ✨ ส่วนสำคัญ: ระบบเบอร์โทรศัพท์อัจฉริยะแยกตามสถานที่ ---
    val phoneNumber = remember(place.name, place.phone) {
        if (place.phone.isNotBlank()) {
            place.phone // ถ้า API มีเบอร์จริงมาให้ (เช่น เบอร์โรงพยาบาลเฉพาะเจาะจง) ให้ใช้เบอร์นั้น
        } else {
            // กรณีไม่มีเบอร์ในฐานข้อมูล ให้วิเคราะห์ชื่อแล้วใส่เบอร์สายด่วนไทย
            when {
                // ถ้าเป็น หมวดตำรวจ
                place.name.contains("ตำรวจ", ignoreCase = true) ||
                        place.name.contains("Police", ignoreCase = true) ||
                        place.name.contains("สภ.", ignoreCase = true) -> "191"

                // ถ้าเป็น หมวดกู้ภัย หรือ ดับเพลิง
                place.name.contains("กู้ภัย", ignoreCase = true) ||
                        place.name.contains("Rescue", ignoreCase = true) ||
                        place.name.contains("ดับเพลิง", ignoreCase = true) ||
                        place.name.contains("Fire", ignoreCase = true) -> "199"

                // ถ้าเป็น หมวดการแพทย์ หรือ โรงพยาบาล
                place.name.contains("โรงพยาบาล", ignoreCase = true) ||
                        place.name.contains("Hospital", ignoreCase = true) ||
                        place.name.contains("คลินิก", ignoreCase = true) ||
                        place.name.contains("Medical", ignoreCase = true) ||
                        place.name.contains("อนามัย", ignoreCase = true) -> "1669"

                // กรณีอื่นๆ ที่ระบุไม่ได้
                else -> "1669"
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardWhite),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // เลือกไอคอนตามประเภท
                val icon = when {
                    place.name.contains("โรงพยาบาล") || place.name.contains("Hospital") -> Icons.Default.LocalHospital
                    place.name.contains("ตำรวจ") || place.name.contains("Police") -> Icons.Default.Security
                    place.name.contains("กู้ภัย") || place.name.contains("Rescue") -> Icons.Default.FireTruck
                    else -> Icons.Default.Apartment
                }

                Box(
                    modifier = Modifier.size(44.dp).background(BrandRed.copy(0.1f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, null, tint = BrandRed, modifier = Modifier.size(24.dp))
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(place.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimary)
                    Text("ห่างจากคุณ ${String.format("%.2f", place.distance)} กม.", color = BrandRed, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            }

            Spacer(Modifier.height(16.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // --- 📲 ปุ่มโทรด่วน (เบอร์จะเปลี่ยนตามสถานที่โดยอัตโนมัติ) ---
                OutlinedButton(
                    onClick = {
                        val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phoneNumber"))
                        context.startActivity(dialIntent)
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = BrandRed)
                ) {
                    Icon(Icons.Default.Call, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("โทร: $phoneNumber", fontSize = 13.sp)
                }

                // --- 🧭 ปุ่มนำทาง ---
                Button(
                    onClick = {
                        val uri = Uri.parse("google.navigation:q=${place.latLng.latitude},${place.latLng.longitude}")
                        val mapIntent = Intent(Intent.ACTION_VIEW, uri).apply { setPackage("com.google.android.apps.maps") }
                        if (mapIntent.resolveActivity(context.packageManager) != null) {
                            context.startActivity(mapIntent)
                        } else {
                            val fallbackUri = "https://www.google.com/maps/dir/?api=1&destination=${place.latLng.latitude},${place.latLng.longitude}"
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUri)))
                        }
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRed)
                ) {
                    Icon(Icons.Default.Navigation, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("นำทาง", fontSize = 13.sp)
                }
            }
        }
    }
}