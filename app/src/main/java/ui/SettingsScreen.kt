package ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.resq.logic.SettingsManager
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

private val BrandRed      = Color(0xFF7B0000)
private val SurfaceBg     = Color(0xFFFDF5F5)
private val CardWhite     = Color(0xFFFFFFFF)
private val TextPrimary   = Color(0xFF1A1A1A)
private val TextSecondary = Color(0xFF888888)
private val SaveGreen     = Color(0xFF2E7D32)
private val SafeBlue      = Color(0xFF1565C0)
private val HiddenPurple  = Color(0xFF6A1B9A)
private val SlateGray     = Color(0xFF455A64)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onSignOut: () -> Unit = {}) {
    val context         = LocalContext.current
    val settingsManager = remember { SettingsManager(context) }

    // 🔗 Firebase Reference
    val auth = FirebaseAuth.getInstance()
    val currentUser = auth.currentUser
    val userDb = FirebaseDatabase.getInstance().getReference("users")

    var isEditMode            by remember { mutableStateOf(false) }
    var userName              by remember { mutableStateOf(settingsManager.getUserName()) }
    var userMedicalInfo       by remember { mutableStateOf(settingsManager.getMedicalInfo()) }
    var selectedBloodType     by remember { mutableStateOf(settingsManager.getUserBlood()) }
    var isAutoSosEnabled      by remember { mutableStateOf(settingsManager.isAutoSosEnabled) }
    var isHiddenVolumeEnabled by remember { mutableStateOf(settingsManager.isHiddenVolumeEnabled) }
    var isHiddenVoiceEnabled  by remember { mutableStateOf(settingsManager.isHiddenVoiceEnabled) }
    var secretVoiceCommand    by remember { mutableStateOf(settingsManager.secretVoiceCommand) }

    val emergencyContacts = remember {
        mutableStateListOf<Pair<String, String>>().apply {
            addAll(settingsManager.getEmergencyContacts().ifEmpty { listOf("" to "") })
        }
    }

    var bloodTypeExpanded by remember { mutableStateOf(false) }
    val bloodOptions = listOf("A", "B", "AB", "O", "A+", "A-", "B+", "B-", "O+", "O-")

    // 📥 1. ดึงข้อมูลจาก Firebase ทันทีที่เข้าหน้านี้ (แก้ไขให้ซิงค์สถานะปุ่มด้วย)
    LaunchedEffect(currentUser?.uid) {
        currentUser?.uid?.let { uid ->
            userDb.child(uid).get().addOnSuccessListener { snapshot ->
                if (snapshot.exists()) {
                    userName = snapshot.child("name").value?.toString() ?: userName
                    selectedBloodType = snapshot.child("bloodType").value?.toString() ?: selectedBloodType
                    userMedicalInfo = snapshot.child("medicalInfo").value?.toString() ?: userMedicalInfo

                    // 🆕 ซิงค์สถานะปุ่มจาก Firebase
                    isAutoSosEnabled = snapshot.child("autoSosEnabled").value as? Boolean ?: isAutoSosEnabled
                    isHiddenVolumeEnabled = snapshot.child("hiddenVolumeEnabled").value as? Boolean ?: isHiddenVolumeEnabled
                    isHiddenVoiceEnabled = snapshot.child("hiddenVoiceEnabled").value as? Boolean ?: isHiddenVoiceEnabled
                    secretVoiceCommand = snapshot.child("secretVoiceCommand").value?.toString() ?: secretVoiceCommand

                    // อัปเดตข้อมูลเบอร์ติดต่อ
                    val contactsSnapshot = snapshot.child("emergencyContacts")
                    if (contactsSnapshot.exists()) {
                        emergencyContacts.clear()
                        contactsSnapshot.children.forEach { child ->
                            val cName = child.child("name").value?.toString() ?: ""
                            val cPhone = child.child("phone").value?.toString() ?: ""
                            emergencyContacts.add(cName to cPhone)
                        }
                    }

                    // อัปเดตค่าเข้าเครื่อง (Local Sync — เฉพาะ SharedPrefs ไม่ trigger service)
                    settingsManager.saveProfile(userName, selectedBloodType, userMedicalInfo, emergencyContacts.toList())
                    settingsManager.isHiddenVolumeEnabled = isHiddenVolumeEnabled
                    settingsManager.saveHiddenVoiceEnabledLocal(isHiddenVoiceEnabled)
                    settingsManager.secretVoiceCommand = secretVoiceCommand
                }
            }
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("ตั้งค่าความปลอดภัย", color = Color.White,
                    fontWeight = FontWeight.Bold, fontSize = 20.sp) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = BrandRed)
            )
        },
        bottomBar = {
            Surface(modifier = Modifier.fillMaxWidth(), shadowElevation = 12.dp, color = CardWhite) {
                Button(
                    onClick = {
                        if (isEditMode) {
                            // 📤 2. บันทึกข้อมูลลง Firebase
                            currentUser?.uid?.let { uid ->
                                val profileData = mapOf(
                                    "name" to userName,
                                    "bloodType" to selectedBloodType,
                                    "medicalInfo" to userMedicalInfo,
                                    "emergencyContacts" to emergencyContacts.map { mapOf("name" to it.first, "phone" to it.second) },
                                    "autoSosEnabled" to isAutoSosEnabled,
                                    "hiddenVolumeEnabled" to isHiddenVolumeEnabled,
                                    "hiddenVoiceEnabled" to isHiddenVoiceEnabled,
                                    "secretVoiceCommand" to secretVoiceCommand
                                )
                                userDb.child(uid).updateChildren(profileData)
                            }

                            // บันทึกลงเครื่อง (Local)
                            settingsManager.saveProfile(userName, selectedBloodType, userMedicalInfo, emergencyContacts.toList())
                            settingsManager.isHiddenVolumeEnabled = isHiddenVolumeEnabled
                            settingsManager.isHiddenVoiceEnabled  = isHiddenVoiceEnabled
                            settingsManager.secretVoiceCommand    = secretVoiceCommand
                            settingsManager.setAutoSos(isAutoSosEnabled)

                            Toast.makeText(context, "บันทึกข้อมูลเรียบร้อย", Toast.LENGTH_SHORT).show()
                        }
                        isEditMode = !isEditMode
                    },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp).height(54.dp),
                    shape  = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (isEditMode) SaveGreen else SafeBlue)
                ) {
                    Icon(if (isEditMode) Icons.Default.Save else Icons.Default.Edit, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isEditMode) "บันทึกข้อมูลทั้งหมด" else "แก้ไขข้อมูลโปรไฟล์",
                        fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
        },
        containerColor = SurfaceBg
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().background(SurfaceBg)
            .padding(innerPadding).verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {

            // 1. ระบบความปลอดภัย
            SettingsSectionUI("ระบบความปลอดภัย", Icons.Default.Shield, SafeBlue) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("ตรวจจับแรงกระแทกอัตโนมัติ", fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp, color = TextPrimary)
                        Text("ส่ง SOS เมื่อเกิดอุบัติเหตุรุนแรง", fontSize = 13.sp, color = TextSecondary)
                    }
                    Switch(checked = isAutoSosEnabled,
                        onCheckedChange = {
                            isAutoSosEnabled = it
                            settingsManager.setAutoSos(it)
                        },
                        colors = SwitchDefaults.colors(checkedTrackColor = SafeBlue))
                }
            }

            // 2. โหมดแจ้งเหตุลับ
            SettingsSectionUI("โหมดแจ้งเหตุลับ", Icons.Default.Lock, HiddenPurple) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isHiddenVolumeEnabled, onCheckedChange = { isHiddenVolumeEnabled = it },
                        enabled = isEditMode, colors = CheckboxDefaults.colors(checkedColor = HiddenPurple))
                    Text("กดปุ่มลดเสียง 5 ครั้ง", fontSize = 15.sp, color = TextPrimary)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isHiddenVoiceEnabled, onCheckedChange = { isHiddenVoiceEnabled = it },
                        enabled = isEditMode, colors = CheckboxDefaults.colors(checkedColor = HiddenPurple))
                    Text("ใช้คำสั่งเสียงลับ", fontSize = 15.sp, color = TextPrimary)
                }
                if (isHiddenVoiceEnabled) {
                    Spacer(Modifier.height(6.dp))
                    if (isEditMode) {
                        CustomTextField(secretVoiceCommand, { secretVoiceCommand = it }, "ประโยคลับ", Icons.Default.Mic, accentColor = HiddenPurple)
                    } else {
                        Surface(shape = RoundedCornerShape(10.dp), color = HiddenPurple.copy(0.07f)) {
                            Text("คำสั่งปัจจุบัน: \"$secretVoiceCommand\"",
                                color = HiddenPurple, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp))
                        }
                    }
                }
            }

            // 3. ข้อมูลส่วนตัว
            SettingsSectionUI("ข้อมูลส่วนตัว", Icons.Default.Person, BrandRed) {
                if (isEditMode) {
                    CustomTextField(userName, { userName = it }, "ชื่อ-นามสกุล", Icons.Default.AccountCircle, accentColor = BrandRed)
                    Spacer(Modifier.height(10.dp))
                    Box(Modifier.fillMaxWidth()) {
                        OutlinedTextField(value = selectedBloodType, onValueChange = {}, readOnly = true,
                            label = { Text("หมู่เลือด", fontSize = 13.sp) },
                            leadingIcon = { Icon(Icons.Default.Favorite, null, tint = BrandRed, modifier = Modifier.size(18.dp)) },
                            modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
                            textStyle = LocalTextStyle.current.copy(fontSize = 15.sp),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = BrandRed, focusedLabelColor = BrandRed))
                        Box(Modifier.matchParentSize().clickable { bloodTypeExpanded = true })
                        DropdownMenu(bloodTypeExpanded, { bloodTypeExpanded = false }) {
                            bloodOptions.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option, fontSize = 15.sp, fontWeight = FontWeight.Medium) },
                                    onClick = { selectedBloodType = option; bloodTypeExpanded = false })
                            }
                        }
                    }
                } else {
                    InfoRow("ชื่อ", userName)
                    InfoRow("หมู่เลือด", selectedBloodType)
                }
            }

            // 4. ข้อมูลทางการแพทย์
            SettingsSectionUI("ข้อมูลทางการแพทย์", Icons.Default.MedicalServices, BrandRed) {
                if (isEditMode) {
                    CustomTextField(userMedicalInfo, { userMedicalInfo = it },
                        "โรคประจำตัว / การแพ้ยา", Icons.Default.Info, isSingleLine = false, accentColor = BrandRed)
                } else {
                    Text(userMedicalInfo.ifBlank { "ไม่มีข้อมูลทางการแพทย์" },
                        fontSize = 15.sp, color = if (userMedicalInfo.isBlank()) TextSecondary else TextPrimary)
                }
            }

            // 5. ผู้ติดต่อฉุกเฉิน
            SettingsSectionUI("ผู้ติดต่อฉุกเฉิน", Icons.Default.ContactPhone, SlateGray) {
                emergencyContacts.forEachIndexed { index, contact ->
                    if (isEditMode) {
                        Column(Modifier.padding(bottom = 12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(shape = RoundedCornerShape(8.dp), color = BrandRed.copy(0.08f)) {
                                    Text("คนที่ ${index + 1}", fontWeight = FontWeight.Bold, fontSize = 12.sp,
                                        color = BrandRed, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                                }
                                Spacer(Modifier.weight(1f))
                                if (emergencyContacts.size > 1)
                                    IconButton(onClick = { emergencyContacts.removeAt(index) }, modifier = Modifier.size(34.dp)) {
                                        Icon(Icons.Default.Delete, null, modifier = Modifier.size(18.dp), tint = Color(0xFFCC3333))
                                    }
                            }
                            Spacer(Modifier.height(8.dp))
                            CustomTextField(contact.first, { emergencyContacts[index] = it to contact.second }, "ชื่อ", Icons.Default.Badge, accentColor = BrandRed)
                            Spacer(Modifier.height(6.dp))
                            CustomTextField(contact.second, { emergencyContacts[index] = contact.first to it }, "เบอร์", Icons.Default.Phone, keyboardType = KeyboardType.Phone, accentColor = BrandRed)
                        }
                    } else {
                        if (contact.first.isNotBlank()) {
                            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CheckCircle, null, tint = SaveGreen, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(contact.first, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = TextPrimary)
                                Text("  ·  ${contact.second}", fontSize = 15.sp, color = TextSecondary)
                            }
                        }
                    }
                }
                if (isEditMode && emergencyContacts.size < 5)
                    TextButton(onClick = { emergencyContacts.add("" to "") },
                        colors = ButtonDefaults.textButtonColors(contentColor = BrandRed)) {
                        Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("เพิ่มผู้ติดต่อ", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    }
            }

            // 6. บัญชีผู้ใช้
            SettingsSectionUI("บัญชีผู้ใช้", Icons.Default.ExitToApp, SlateGray) {
                Text("อีเมลปัจจุบัน: ${FirebaseAuth.getInstance().currentUser?.email ?: "ไม่ได้ระบุ"}",
                    fontSize = 14.sp, color = TextSecondary, modifier = Modifier.padding(bottom = 14.dp))
                OutlinedButton(
                    onClick = {
                        // ✅ ล้างข้อมูลในเครื่อง และปิด Service ก่อน Logout
                        settingsManager.clearAllData()
                        FirebaseAuth.getInstance().signOut()
                        Toast.makeText(context, "ออกจากระบบสำเร็จ", Toast.LENGTH_SHORT).show()
                        onSignOut()
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape  = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, BrandRed.copy(0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = BrandRed)
                ) {
                    Icon(Icons.Default.Logout, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("ออกจากระบบ", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun InfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
            color = Color(0xFF888888), modifier = Modifier.width(88.dp))
        Text(value.ifBlank { "ไม่ระบุ" }, fontSize = 15.sp,
            fontWeight = FontWeight.Medium, color = Color(0xFF1A1A1A))
    }
}

@Composable
fun SettingsSectionUI(title: String, icon: ImageVector, accentColor: Color,
                      content: @Composable ColumnScope.() -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(3.dp)) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(40.dp)
                    .background(accentColor.copy(0.10f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center) {
                    Icon(icon, null, tint = accentColor, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFF1A1A1A))
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 14.dp),
                thickness = 1.dp, color = Color(0xFFF0F0F0))
            content()
        }
    }
}

@Composable
fun CustomTextField(value: String, onValueChange: (String) -> Unit, label: String,
                    icon: ImageVector, isSingleLine: Boolean = true,
                    keyboardType: KeyboardType = KeyboardType.Text, accentColor: Color) {
    OutlinedTextField(
        value = value, onValueChange = onValueChange,
        label = { Text(label, fontSize = 13.sp) },
        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
        leadingIcon = { Icon(icon, null, modifier = Modifier.size(20.dp), tint = accentColor) },
        singleLine = isSingleLine,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        textStyle = LocalTextStyle.current.copy(fontSize = 15.sp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor   = accentColor,
            unfocusedBorderColor = Color(0xFFE0E0E0),
            focusedLabelColor    = accentColor
        )
    )
}