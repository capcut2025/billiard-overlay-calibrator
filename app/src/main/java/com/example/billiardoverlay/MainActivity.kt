package com.example.billiardoverlay

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val clipboard = LocalClipboardManager.current
            var exportedJson by remember { mutableStateOf("") }
            var solutionInput by remember { mutableStateOf("") }
            var status by remember { mutableStateOf("فعّل صلاحية الظهور فوق التطبيقات ثم شغّل الطبقة.") }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("معايرة الطاولة والخط العائم", style = MaterialTheme.typography.titleLarge)

                Button(onClick = {
                    if (!Settings.canDrawOverlays(this@MainActivity)) {
                        val intent = Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:$packageName")
                        )
                        startActivity(intent)
                    } else {
                        startService(Intent(this@MainActivity, OverlayService::class.java))
                        status = "الطبقة الشفافة تعمل الآن."
                    }
                }) { Text("تشغيل الطبقة العائمة الشفافة") }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { OverlayStore.mode = OverlayStore.Mode.TABLE_CORNERS }) { Text("4 زوايا") }
                    Button(onClick = { OverlayStore.mode = OverlayStore.Mode.CUE_BALL }) { Text("البيضاء") }
                    Button(onClick = { OverlayStore.mode = OverlayStore.Mode.TARGET_BALLS }) { Text("الأهداف") }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        OverlayStore.mode = OverlayStore.Mode.VIEW_ONLY
                        exportedJson = OverlayStore.exportPayloadJson()
                        clipboard.setText(AnnotatedString(exportedJson))
                        status = "تم نسخ كود الإحداثيات إلى الحافظة."
                    }) { Text("تصدير ونسخ الإحداثيات") }

                    OutlinedButton(onClick = {
                        OverlayStore.tableCorners.clear()
                        OverlayStore.balls.clear()
                        OverlayStore.shotLine = null
                        OverlayStore.onUpdate?.invoke()
                    }) { Text("مسح") }
                }

                OutlinedTextField(
                    value = exportedJson,
                    onValueChange = { exportedJson = it },
                    label = { Text("كود الإحداثيات المصدر لـ Gemini") },
                    modifier = Modifier.fillMaxWidth().height(150.dp)
                )

                OutlinedTextField(
                    value = solutionInput,
                    onValueChange = { solutionInput = it },
                    label = { Text("الصق JSON الحل النهائي من Gemini") },
                    modifier = Modifier.fillMaxWidth().height(130.dp)
                )

                Button(onClick = {
                    val ok = OverlayStore.importSolutionJson(solutionInput)
                    status = if (ok) "تم رسم خط الحل فوق اللعبة." else "JSON غير صالح."
                }) { Text("تطبيق خط الحل على الشاشة") }

                Text(status)
            }
        }
    }
}
