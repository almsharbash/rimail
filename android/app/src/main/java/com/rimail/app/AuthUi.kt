package com.rimail.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private enum class AuthMode { LOGIN, REGISTER, FORGOT }

@Composable
private fun GoogleButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(26.dp)) {
        Text("G", color = Color(0xFF4285F4), fontWeight = FontWeight.Bold, fontSize = 20.sp)
        Spacer(Modifier.width(10.dp))
        Text(label)
    }
}

@Composable
private fun OrDivider() {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        HorizontalDivider(Modifier.weight(1f))
        Text("  أو  ", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
        HorizontalDivider(Modifier.weight(1f))
    }
}

/** شاشة الدخول والتسجيل: تسجيل بالاسم الأول والعائلة، أو بحساب Google، أو دخول، أو استعادة كلمة المرور */
@Composable
fun AuthScreen(vm: MailVm) {
    var mode by remember { mutableStateOf(AuthMode.LOGIN) }
    var first by remember { mutableStateOf("") }
    var last by remember { mutableStateOf("") }
    var handle by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var pass2 by remember { mutableStateOf("") }
    var recovery by remember { mutableStateOf("") }
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val pw = PasswordVisualTransformation()
    LaunchedEffect(Unit) { vm.loadServerInfo() }

    fun google(afterToken: (String) -> Unit) {
        vm.authError = null
        scope.launch {
            val (tok, err) = GoogleAuth.idToken(ctx)
            if (tok != null) afterToken(tok) else if (err.isNotEmpty()) vm.authError = err
        }
    }

    val setup = vm.googleSetup
    Scaffold { pad ->
        Column(
            Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(8.dp))
            Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(28.dp))) {
                Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = spacedBy(10.dp)) {
                    Image(painterResource(R.drawable.logo), null, Modifier.size(84.dp), contentScale = ContentScale.Fit)
                    Text("Rimail", fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    Text(
                        when {
                            setup != null -> "إكمال حسابك"
                            mode == AuthMode.REGISTER -> "إنشاء حساب جديد"
                            mode == AuthMode.FORGOT -> "استعادة كلمة المرور"
                            else -> "تسجيل الدخول"
                        }, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 16.sp
                    )

                    if (setup != null) {
                        // ---- إكمال حساب Google جديد ----
                        var f by remember(setup) { mutableStateOf(setup.given) }
                        var l by remember(setup) { mutableStateOf(setup.family) }
                        var h by remember(setup) { mutableStateOf(setup.suggestions.firstOrNull() ?: "") }
                        Text("تم التحقق من " + setup.email + ". اختر اسم المستخدم لبريدك في Rimail.", fontSize = 13.sp, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = spacedBy(8.dp)) {
                            OutlinedTextField(f, { f = it }, Modifier.weight(1f), singleLine = true, label = { Text("الاسم الأول") })
                            OutlinedTextField(l, { l = it }, Modifier.weight(1f), singleLine = true, label = { Text("اسم العائلة") })
                        }
                        OutlinedTextField(h, { h = it.lowercase().filter { c -> c.isLetterOrDigit() || c in "._-" } }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("اسم المستخدم") },
                            suffix = { Text("@" + vm.serverDomain) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
                        SuggestionRow(vm.authSuggestions.ifEmpty { setup.suggestions }) { h = it }
                        ErrorText(vm)
                        Button(onClick = { vm.googleFinish(h, f, l) }, enabled = !vm.authBusy, modifier = Modifier.fillMaxWidth().height(52.dp)) { BusyText(vm, "إنشاء الحساب") }
                        TextButton(onClick = { vm.googleSetup = null; vm.authError = null }) { Text("رجوع") }
                    } else if (mode == AuthMode.LOGIN) {
                        GoogleButton("المتابعة باستخدام Google", !vm.authBusy) { google { vm.onGoogleToken(it, 0) } }
                        OrDivider()
                        OutlinedTextField(handle, { handle = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("اسم المستخدم أو البريد") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
                        OutlinedTextField(pass, { pass = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("كلمة المرور") },
                            visualTransformation = pw, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
                        ErrorText(vm)
                        Button(onClick = { vm.login(handle, pass) }, enabled = !vm.authBusy, modifier = Modifier.fillMaxWidth().height(52.dp)) { BusyText(vm, "تسجيل الدخول") }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween) {
                            TextButton(onClick = { mode = AuthMode.REGISTER; vm.authError = null }) { Text("إنشاء حساب") }
                            TextButton(onClick = { mode = AuthMode.FORGOT; vm.authError = null }) { Text("نسيت كلمة المرور؟") }
                        }
                    } else if (mode == AuthMode.REGISTER) {
                        GoogleButton("المتابعة باستخدام Google", !vm.authBusy) { google { vm.onGoogleToken(it, 0) } }
                        OrDivider()
                        Row(horizontalArrangement = spacedBy(8.dp)) {
                            OutlinedTextField(first, { first = it }, Modifier.weight(1f), singleLine = true, label = { Text("الاسم الأول") })
                            OutlinedTextField(last, { last = it }, Modifier.weight(1f), singleLine = true, label = { Text("اسم العائلة") })
                        }
                        OutlinedTextField(handle, { handle = it.lowercase().filter { c -> c.isLetterOrDigit() || c in "._-" } }, Modifier.fillMaxWidth(), singleLine = true,
                            label = { Text("اسم المستخدم") }, suffix = { Text("@" + vm.serverDomain) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            supportingText = { Text("أحرف إنجليزية وأرقام ونقاط") })
                        SuggestionRow(vm.authSuggestions) { handle = it }
                        OutlinedTextField(pass, { pass = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("كلمة المرور (8 أحرف على الأقل)") },
                            visualTransformation = pw, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
                        OutlinedTextField(pass2, { pass2 = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("تأكيد كلمة المرور") },
                            visualTransformation = pw, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
                        OutlinedTextField(recovery, { recovery = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("بريد حقيقي للاستعادة (اختياري)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
                        ErrorText(vm)
                        Button(onClick = { vm.register(first, last, handle, pass, pass2, recovery) }, enabled = !vm.authBusy, modifier = Modifier.fillMaxWidth().height(52.dp)) { BusyText(vm, "إنشاء الحساب") }
                        TextButton(onClick = { mode = AuthMode.LOGIN; vm.authError = null }) { Text("لدي حساب بالفعل") }
                    } else {
                        // ---- نسيت كلمة المرور: التحقق بحساب Google المرتبط ----
                        Text("إن كنت قد ربطت حساب Google بحسابك (عند التسجيل به أو من الإعدادات) فاكتب اسم المستخدم وكلمة المرور الجديدة ثم تحقّق بحساب Google.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedTextField(handle, { handle = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("اسم المستخدم") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
                        OutlinedTextField(pass, { pass = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("كلمة المرور الجديدة") }, visualTransformation = pw, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
                        OutlinedTextField(pass2, { pass2 = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("تأكيد كلمة المرور الجديدة") }, visualTransformation = pw, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
                        ErrorText(vm)
                        GoogleButton("التحقق بحساب Google وتعيين الكلمة", !vm.authBusy) {
                            if (vm.validateReset(handle, pass, pass2)) google { vm.googleReset(it, handle, pass) }
                        }
                        Text("إن لم يكن حسابك مرتبطاً بـ Google فلا يمكن استعادته حالياً، لأن الإرسال إلى بريدك الحقيقي يحتاج خدمة مدفوعة.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(onClick = { mode = AuthMode.LOGIN; vm.authError = null }) { Text("رجوع إلى الدخول") }
                    }
                    if (vm.addingAccount && vm.session != null && setup == null) TextButton(onClick = { vm.addingAccount = false }) { Text("إلغاء والعودة") }
                }
            }
        }
    }
}

@Composable
private fun ErrorText(vm: MailVm) {
    vm.authError?.let { Text(it, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center, fontSize = 14.sp) }
}

@Composable
private fun BusyText(vm: MailVm, label: String) {
    if (vm.authBusy) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = Color.White) else Text(label, fontSize = 16.sp)
}

@Composable
private fun SuggestionRow(list: List<String>, onPick: (String) -> Unit) {
    if (list.isEmpty()) return
    Column(Modifier.fillMaxWidth(), verticalArrangement = spacedBy(4.dp)) {
        Text("جرّب:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = spacedBy(6.dp)) {
            list.take(3).forEach { s -> SuggestionChip(onClick = { onPick(s) }, label = { Text(s, fontSize = 12.sp) }) }
        }
    }
}
