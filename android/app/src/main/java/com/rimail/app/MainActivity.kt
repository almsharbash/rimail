package com.rimail.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.result.contract.ActivityResultContract
import android.os.Bundle
import android.view.WindowManager
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {
    private val vm: MailVm by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        createChannel(this)
        setContent {
            RimailTheme(vm.themeMode) {
                // الواجهة عربية: نفرض اتجاه اليمين لليسار
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Root(vm)
                }
            }
        }
    }

    private var stoppedAt = 0L

    override fun onStop() {
        super.onStop()
        stoppedAt = System.currentTimeMillis()
    }

    override fun onStart() {
        super.onStart()
        if (stoppedAt > 0 && System.currentTimeMillis() - stoppedAt > 30_000) vm.lockNow()
    }

    override fun onResume() {
        super.onResume()
        if (vm.pinOn) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE) else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        if (vm.session != null && vm.screen == Screen.Mail) vm.refresh()
    }
}

@Composable
fun Root(vm: MailVm) {
    val ctx = LocalContext.current
    val snack = remember { SnackbarHostState() }

    LaunchedEffect(vm.message) {
        val m = vm.message
        if (m != null) { snack.showSnackbar(m); vm.message = null }
    }

    LaunchedEffect(vm.undo) {
        val u = vm.undo
        if (u != null) {
            val r = snack.showSnackbar(u.text, actionLabel = "تراجع", duration = SnackbarDuration.Long)
            if (r == SnackbarResult.ActionPerformed && vm.undo === u) vm.performUndo()
            else if (vm.undo === u) vm.undo = null
        }
    }

    LaunchedEffect(vm.session?.handle) {
        if (vm.session != null) {
            try {
                if (FirebaseApp.getApps(ctx).isNotEmpty()) FirebaseMessaging.getInstance().token.addOnSuccessListener { t -> vm.onFcmToken(t) }
            } catch (e: Exception) { }
        }
    }

    BackHandler(enabled = vm.addingAccount && vm.session != null) { vm.addingAccount = false }

    val notifPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris -> uris.forEach { vm.addAttachment(it) } }
    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> if (uri != null) vm.setAvatar(uri) }
    val saver = rememberLauncherForActivityResult(CreateAnyDocument()) { uri -> if (uri != null) vm.saveAttachment(uri) }

    LaunchedEffect(vm.session != null) {
        if (vm.session != null) {
            val req = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(ctx).enqueueUniquePeriodicWork("rimail-sync", ExistingPeriodicWorkPolicy.KEEP, req)
            if (Build.VERSION.SDK_INT >= 33) notifPerm.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize()) {
            if (vm.session == null || vm.addingAccount) {
                AuthScreen(vm)
            } else if (vm.locked) {
                LockScreen(vm)
            } else {
                when (val s = vm.screen) {
                    is Screen.Mail -> MailScreen(vm)
                    is Screen.ThreadView -> {
                        BackHandler { vm.screen = Screen.Mail }
                        ThreadScreen(vm) { a -> vm.pendingAtt = a; saver.launch(Pair(a.name, a.mime.ifBlank { "application/octet-stream" })) }
                    }
                    is Screen.Compose -> {
                        BackHandler { vm.closeCompose() }
                        ComposeScreen(vm) { k -> picker.launch(if (k == 1) arrayOf("image/*") else arrayOf("*/*")) }
                    }
                    is Screen.Settings -> {
                        BackHandler { vm.screen = Screen.Mail }
                        SettingsScreen(vm)
                    }
                    is Screen.Contacts -> {
                        BackHandler { vm.screen = Screen.Mail }
                        ContactsScreen(vm)
                    }
                    is Screen.Admin -> {
                        BackHandler { vm.screen = Screen.Settings }
                        AdminScreen(vm)
                    }
                    is Screen.Profile -> {
                        BackHandler { vm.screen = Screen.Settings }
                        ProfileScreen(vm) { avatarPicker.launch("image/*") }
                    }
                }
            }
            SnackbarHost(snack, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 72.dp))
        }
    }
}

// حفظ بأي نوع ملف (صور، نصوص، PDF …) مع اسم ونوع الملف الأصلي؛ تظهر فيه Drive وكل مصادر التخزين
class CreateAnyDocument : ActivityResultContract<Pair<String, String>, Uri?>() {
    override fun createIntent(context: Context, input: Pair<String, String>): Intent =
        Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(input.second).putExtra(Intent.EXTRA_TITLE, input.first)
    override fun parseResult(resultCode: Int, intent: Intent?): Uri? = if (resultCode == android.app.Activity.RESULT_OK) intent?.data else null
}
