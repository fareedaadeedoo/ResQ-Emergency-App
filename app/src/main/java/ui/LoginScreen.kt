package ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.resq.R
import com.example.resq.logic.SettingsManager // ✨ 1. Import SettingsManager เข้ามาใช้งาน
import com.google.firebase.auth.FirebaseAuth

// --- ส่วนกำหนดสี (Theme Colors) ---
private val BrandRed     = Color(0xFF7B0000)
private val BrandRedMid  = Color(0xFF9B1C1C)
private val BrandRedDeep = Color(0xFF4A0000)
private val CardWhite    = Color(0xFFFFFAFA)
private val SubtleGray   = Color(0xFFB0B0B0)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit,
    onNavigateToRegister: () -> Unit
) {
    // --- State สำหรับเก็บค่าในหน้าจอ ---
    var email           by remember { mutableStateOf("") }
    var password        by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isLoading       by remember { mutableStateOf(false) }

    val auth    = FirebaseAuth.getInstance()
    val context = LocalContext.current

    Box(modifier = Modifier.fillMaxSize().background(
        Brush.verticalGradient(listOf(BrandRedMid, BrandRedDeep), 0f, 1400f))) {

        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center) {

            Spacer(Modifier.weight(1.2f))

            // --- ส่วนโลโก้แอป ---
            Text("ResQ", color = Color.White, fontSize = 72.sp,
                fontWeight = FontWeight.Black, letterSpacing = (-2).sp)
            Text("ระบบช่วยเหลือฉุกเฉิน", color = Color.White.copy(0.78f), fontSize = 16.sp,
                fontWeight = FontWeight.Medium, modifier = Modifier.padding(bottom = 48.dp))

            // --- ส่วนบัตรสีขาว (Login Card) ---
            Surface(shape = RoundedCornerShape(28.dp), color = CardWhite,
                shadowElevation = 24.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(horizontal = 26.dp, vertical = 30.dp)) {

                    Text("เข้าสู่ระบบ", fontSize = 24.sp, fontWeight = FontWeight.Bold,
                        color = BrandRed, modifier = Modifier.padding(bottom = 24.dp))

                    // --- ช่องกรอก Email ---
                    Text(stringResource(R.string.email_label), fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold, color = Color(0xFF444444),
                        modifier = Modifier.padding(bottom = 6.dp))
                    OutlinedTextField(
                        value = email, onValueChange = { email = it },
                        placeholder = { Text(stringResource(R.string.email_hint), color = SubtleGray, fontSize = 15.sp) },
                        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        textStyle = LocalTextStyle.current.copy(fontSize = 15.sp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BrandRed, unfocusedBorderColor = Color(0xFFDDDDDD), cursorColor = BrandRed)
                    )

                    Spacer(Modifier.height(18.dp))

                    // --- ช่องกรอก Password ---
                    Text(stringResource(R.string.password_label), fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold, color = Color(0xFF444444),
                        modifier = Modifier.padding(bottom = 6.dp))
                    OutlinedTextField(
                        value = password, onValueChange = { password = it },
                        placeholder = { Text(stringResource(R.string.password_hint), color = SubtleGray, fontSize = 15.sp) },
                        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp),
                        singleLine = true,
                        textStyle = LocalTextStyle.current.copy(fontSize = 15.sp),
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(if (passwordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                    null, tint = Color(0xFF888888))
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BrandRed, unfocusedBorderColor = Color(0xFFDDDDDD), cursorColor = BrandRed)
                    )

                    // --- ปุ่มลืมรหัสผ่าน ---
                    Text(stringResource(R.string.forgot_password), color = BrandRed,
                        fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.align(Alignment.End)
                            .padding(top = 10.dp, bottom = 26.dp).clickable {
                                if (email.isNotEmpty()) {
                                    auth.sendPasswordResetEmail(email.trim())
                                        .addOnCompleteListener { task ->
                                            if (task.isSuccessful) {
                                                Toast.makeText(context, "ส่งอีเมลรีเซ็ตรหัสผ่านแล้ว", Toast.LENGTH_LONG).show()
                                            } else {
                                                Toast.makeText(context, "เกิดข้อผิดพลาด: ${task.exception?.message}", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                } else {
                                    Toast.makeText(context, "กรุณากรอกอีเมลก่อน", Toast.LENGTH_SHORT).show()
                                }
                            })

                    // --- ปุ่มเข้าสู่ระบบ (หัวใจสำคัญของการแก้ไข) ---
                    Button(
                        onClick = {
                            if (email.isNotEmpty() && password.isNotEmpty()) {
                                isLoading = true
                                // 1. ส่งข้อมูลไปเช็คกับ Firebase Auth
                                auth.signInWithEmailAndPassword(email.trim(), password.trim())
                                    .addOnCompleteListener { task ->
                                        if (task.isSuccessful) {
                                            // 2. ✨ [จุดแก้ไข] เมื่อ Login ผ่าน ให้ดึงข้อมูลจาก Cloud มาลงเครื่องทันที
                                            val settingsManager = SettingsManager(context)
                                            settingsManager.syncFromCloud {
                                                isLoading = false
                                                onLoginSuccess() // 3. 🟢 เมื่อ Sync เสร็จค่อยอนุญาตให้เข้าหน้าหลัก
                                            }
                                        } else {
                                            isLoading = false
                                            Toast.makeText(context,
                                                "เข้าสู่ระบบไม่สำเร็จ: ${task.exception?.message}",
                                                Toast.LENGTH_SHORT).show()
                                        }
                                    }
                            } else {
                                Toast.makeText(context, "กรุณากรอกอีเมลและรหัสผ่าน", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(54.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandRed),
                        enabled = !isLoading // ป้องกันการกดซ้ำขณะโหลด
                    ) {
                        if (isLoading) CircularProgressIndicator(color = Color.White,
                            modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                        else Text(stringResource(R.string.login_button_text),
                            color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            // --- ส่วนสมัครสมาชิก ---
            Row(modifier = Modifier.padding(bottom = 36.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.dont_have_account),
                    color = Color.White.copy(0.78f), fontSize = 15.sp)
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.sign_up), color = Color.White,
                    fontSize = 15.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { onNavigateToRegister() })
            }
        }
    }
}