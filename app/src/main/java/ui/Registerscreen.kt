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
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

private val BrandRed     = Color(0xFF7B0000)
private val BrandRedMid  = Color(0xFF9B1C1C)
private val BrandRedDeep = Color(0xFF4A0000)
private val CardWhite    = Color(0xFFFFFAFA)
private val SubtleGray   = Color(0xFFB0B0B0)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterScreen(onRegisterSuccess: () -> Unit, onBackToLogin: () -> Unit) {
    var name            by remember { mutableStateOf("") }
    var email           by remember { mutableStateOf("") }
    var password        by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmVisible  by remember { mutableStateOf(false) }
    var isLoading       by remember { mutableStateOf(false) }

    val auth    = FirebaseAuth.getInstance()
    val db      = FirebaseDatabase.getInstance().getReference("users")
    val context = LocalContext.current

    Box(
        modifier = Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(BrandRedMid, BrandRedDeep), 0f, 1600f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(56.dp))

            // Logo
            Text("ResQ", color = Color.White, fontSize = 60.sp,
                fontWeight = FontWeight.Black, letterSpacing = (-2).sp)
            Text("สมัครสมาชิก", color = Color.White.copy(0.78f), fontSize = 16.sp,
                fontWeight = FontWeight.Medium, modifier = Modifier.padding(bottom = 36.dp))

            // Card
            Surface(shape = RoundedCornerShape(28.dp), color = CardWhite,
                shadowElevation = 24.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(horizontal = 26.dp, vertical = 30.dp)) {

                    Text("สร้างบัญชีใหม่", fontSize = 22.sp, fontWeight = FontWeight.Bold,
                        color = BrandRed, modifier = Modifier.padding(bottom = 22.dp))

                    // ── ชื่อ ──────────────────────────────────────────────
                    FieldLabel("ชื่อ-นามสกุล")
                    OutlinedTextField(
                        value = name, onValueChange = { name = it },
                        placeholder = { Text("กรอกชื่อของคุณ", color = SubtleGray, fontSize = 15.sp) },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                        shape = RoundedCornerShape(14.dp), singleLine = true,
                        textStyle = LocalTextStyle.current.copy(fontSize = 15.sp),
                        colors = fieldColors()
                    )

                    // ── Email ─────────────────────────────────────────────
                    FieldLabel("อีเมล")
                    OutlinedTextField(
                        value = email, onValueChange = { email = it },
                        placeholder = { Text("example@email.com", color = SubtleGray, fontSize = 15.sp) },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                        shape = RoundedCornerShape(14.dp), singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        textStyle = LocalTextStyle.current.copy(fontSize = 15.sp),
                        colors = fieldColors()
                    )

                    // ── Password ──────────────────────────────────────────
                    FieldLabel("รหัสผ่าน")
                    OutlinedTextField(
                        value = password, onValueChange = { password = it },
                        placeholder = { Text("อย่างน้อย 6 ตัวอักษร", color = SubtleGray, fontSize = 15.sp) },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                        shape = RoundedCornerShape(14.dp), singleLine = true,
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        textStyle = LocalTextStyle.current.copy(fontSize = 15.sp),
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(if (passwordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                    null, tint = Color(0xFF888888))
                            }
                        },
                        colors = fieldColors()
                    )

                    // ── Confirm Password ──────────────────────────────────
                    FieldLabel("ยืนยันรหัสผ่าน")
                    OutlinedTextField(
                        value = confirmPassword, onValueChange = { confirmPassword = it },
                        placeholder = { Text("กรอกรหัสผ่านอีกครั้ง", color = SubtleGray, fontSize = 15.sp) },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 26.dp),
                        shape = RoundedCornerShape(14.dp), singleLine = true,
                        visualTransformation = if (confirmVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        textStyle = LocalTextStyle.current.copy(fontSize = 15.sp),
                        trailingIcon = {
                            IconButton(onClick = { confirmVisible = !confirmVisible }) {
                                Icon(if (confirmVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                    null, tint = Color(0xFF888888))
                            }
                        },
                        // แดงถ้า password ไม่ตรงกัน
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor   = if (confirmPassword.isNotEmpty() && confirmPassword != password) Color.Red else BrandRed,
                            unfocusedBorderColor = if (confirmPassword.isNotEmpty() && confirmPassword != password) Color.Red.copy(0.5f) else Color(0xFFDDDDDD),
                            cursorColor          = BrandRed
                        )
                    )
                    if (confirmPassword.isNotEmpty() && confirmPassword != password) {
                        Text("รหัสผ่านไม่ตรงกัน", color = Color.Red, fontSize = 12.sp,
                            modifier = Modifier.padding(bottom = 12.dp, start = 4.dp))
                    }

                    // ── ปุ่มสมัคร ─────────────────────────────────────────
                    Button(
                        onClick = {
                            when {
                                name.isBlank() ->
                                    Toast.makeText(context, "กรุณากรอกชื่อ", Toast.LENGTH_SHORT).show()
                                email.isBlank() ->
                                    Toast.makeText(context, "กรุณากรอกอีเมล", Toast.LENGTH_SHORT).show()
                                password.length < 6 ->
                                    Toast.makeText(context, "รหัสผ่านต้องมีอย่างน้อย 6 ตัวอักษร", Toast.LENGTH_SHORT).show()
                                password != confirmPassword ->
                                    Toast.makeText(context, "รหัสผ่านไม่ตรงกัน", Toast.LENGTH_SHORT).show()
                                else -> {
                                    isLoading = true
                                    // 1. สร้าง account ใน Firebase Auth
                                    auth.createUserWithEmailAndPassword(email.trim(), password.trim())
                                        .addOnCompleteListener { task ->
                                            if (task.isSuccessful) {
                                                val uid = auth.currentUser?.uid ?: return@addOnCompleteListener
                                                // 2. บันทึกชื่อลง Realtime Database
                                                db.child(uid).setValue(
                                                    mapOf(
                                                        "name"        to name.trim(),
                                                        "email"       to email.trim(),
                                                        "bloodType"   to "",
                                                        "medicalInfo" to ""
                                                    )
                                                ).addOnCompleteListener {
                                                    isLoading = false
                                                    Toast.makeText(context, "สมัครสมาชิกสำเร็จ!", Toast.LENGTH_SHORT).show()
                                                    onRegisterSuccess()
                                                }
                                            } else {
                                                isLoading = false
                                                val msg = when {
                                                    task.exception?.message?.contains("email address is already in use") == true ->
                                                        "อีเมลนี้ถูกใช้งานแล้ว"
                                                    task.exception?.message?.contains("badly formatted") == true ->
                                                        "รูปแบบอีเมลไม่ถูกต้อง"
                                                    else -> "สมัครไม่สำเร็จ: ${task.exception?.message}"
                                                }
                                                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                            }
                                        }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(54.dp),
                        shape  = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandRed),
                        enabled = !isLoading
                    ) {
                        if (isLoading)
                            CircularProgressIndicator(color = Color.White,
                                modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                        else
                            Text("สมัครสมาชิก", color = Color.White,
                                fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(Modifier.height(28.dp))

            // กลับไป Login
            Row(verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 40.dp)) {
                Text("มีบัญชีแล้ว?", color = Color.White.copy(0.78f), fontSize = 15.sp)
                Spacer(Modifier.width(4.dp))
                Text("เข้าสู่ระบบ", color = Color.White, fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { onBackToLogin() })
            }
        }
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
        color = Color(0xFF444444), modifier = Modifier.padding(bottom = 6.dp))
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor   = Color(0xFF7B0000),
    unfocusedBorderColor = Color(0xFFDDDDDD),
    cursorColor          = Color(0xFF7B0000)
)