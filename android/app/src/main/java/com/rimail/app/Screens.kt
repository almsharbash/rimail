package com.rimail.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AllInbox
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Drafts
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.Report
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.material3.LocalTextStyle
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// ---------- أدوات ----------
private val AVATAR_COLORS = listOf(0xFF1A73E8, 0xFFD93025, 0xFF188038, 0xFFE37400, 0xFF9334E6, 0xFF007B83, 0xFFC5221F, 0xFF3367D6)

@Composable
fun Avatar(name: String, size: Int = 40) {
    val ch = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
    val color = Color(AVATAR_COLORS[(name.hashCode() and 0x7fffffff) % AVATAR_COLORS.size])
    Box(Modifier.size(size.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
        Text(ch, color = Color.White, fontSize = (size * 0.45f).sp, fontWeight = FontWeight.Medium)
    }
}

fun fmtTime(ts: Long): String {
    val d = Date(ts * 1000)
    val now = Calendar.getInstance()
    val c = Calendar.getInstance().apply { time = d }
    val loc = Locale("ar")
    return when {
        now.get(Calendar.YEAR) == c.get(Calendar.YEAR) && now.get(Calendar.DAY_OF_YEAR) == c.get(Calendar.DAY_OF_YEAR) -> SimpleDateFormat("h:mm a", loc).format(d)
        now.get(Calendar.YEAR) == c.get(Calendar.YEAR) -> SimpleDateFormat("d MMM", loc).format(d)
        else -> SimpleDateFormat("d/M/yyyy", loc).format(d)
    }
}

fun fmtSize(n: Long): String = if (n < 1024) "$n B" else if (n < 1024 * 1024) "${n / 1024} KB" else "%.1f MB".format(n / 1048576.0)

private val FOLDER_TITLES = mapOf(
    "inbox" to "الوارد", "starred" to "المميّزة بنجمة", "sent" to "المرسَل", "drafts" to "المسودّات",
    "all" to "كل البريد", "spam" to "غير المرغوب فيها", "trash" to "المهملات", "archive" to "الأرشيف"
)

// ---------- الدخول ----------
@Composable
fun AuthScreen(vm: MailVm) {
    var register by remember { mutableStateOf(false) }
    var base by remember { mutableStateOf(vm.store.base) }
    var handle by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    Scaffold { pad ->
        Column(
            Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = spacedBy(12.dp)
        ) {
            Spacer(Modifier.height(24.dp))
            Icon(Icons.Outlined.MailOutline, null, Modifier.size(56.dp), tint = MaterialTheme.colorScheme.primary)
            Text("Rimail", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(if (register) "إنشاء حساب جديد" else "تسجيل الدخول", fontSize = 18.sp)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(base, { base = it }, Modifier.fillMaxWidth(), singleLine = true,
                label = { Text("عنوان الخادم") }, placeholder = { Text("https://….workers.dev") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri))
            if (register) OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("الاسم") })
            OutlinedTextField(handle, { handle = it }, Modifier.fillMaxWidth(), singleLine = true,
                label = { Text("اسم المستخدم") }, supportingText = { Text("أحرف إنجليزية صغيرة وأرقام فقط") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
            OutlinedTextField(pass, { pass = it }, Modifier.fillMaxWidth(), singleLine = true,
                label = { Text("كلمة المرور (8 أحرف أو أكثر)") }, visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
            vm.authError?.let { Text(it, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center) }
            Button(onClick = { vm.auth(register, base, handle, name, pass) }, enabled = !vm.authBusy, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                if (vm.authBusy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) else Text(if (register) "إنشاء الحساب" else "دخول")
            }
            TextButton(onClick = { register = !register; vm.authError = null }) {
                Text(if (register) "لدي حساب بالفعل" else "إنشاء حساب جديد")
            }
        }
    }
}

// ---------- القائمة الرئيسية ----------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MailScreen(vm: MailVm) {
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    BackHandler(enabled = drawer.isOpen) { scope.launch { drawer.close() } }
    BackHandler(enabled = !drawer.isOpen && (vm.query.isNotBlank() || vm.folder != "inbox")) { vm.selectFolder("inbox") }

    val entries: List<Triple<String, String, ImageVector>> = listOf(
        Triple("inbox", "الوارد", Icons.Outlined.Inbox),
        Triple("starred", "المميّزة بنجمة", Icons.Outlined.StarBorder),
        Triple("sent", "المرسَل", Icons.AutoMirrored.Filled.Send),
        Triple("drafts", "المسودّات", Icons.Outlined.Drafts),
        Triple("all", "كل البريد", Icons.Outlined.AllInbox),
        Triple("spam", "غير المرغوب فيها", Icons.Outlined.Report),
        Triple("trash", "المهملات", Icons.Outlined.Delete)
    )

    ModalNavigationDrawer(
        drawerState = drawer,
        drawerContent = {
            ModalDrawerSheet {
                Text("Rimail", color = MaterialTheme.colorScheme.primary, fontSize = 24.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(28.dp, 24.dp, 16.dp, 12.dp))
                HorizontalDivider()
                Spacer(Modifier.height(8.dp))
                entries.forEach { (id, label, icon) ->
                    val n = vm.unread[id] ?: 0
                    NavigationDrawerItem(
                        label = { Text(label) },
                        icon = { Icon(icon, null) },
                        badge = { if (n > 0) Text(n.toString(), fontWeight = FontWeight.Bold) },
                        selected = vm.folder == id && vm.query.isBlank(),
                        onClick = { scope.launch { drawer.close() }; vm.selectFolder(id) },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )
                }
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                NavigationDrawerItem(
                    label = { Text("الإعدادات") }, icon = { Icon(Icons.Outlined.Settings, null) },
                    selected = false, onClick = { scope.launch { drawer.close() }; vm.screen = Screen.Settings },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )
            }
        }
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = { vm.newCompose() },
                    icon = { Icon(Icons.Filled.Edit, null) },
                    text = { Text("إنشاء") }
                )
            }
        ) { pad ->
            Column(Modifier.padding(pad).fillMaxSize()) {
                SearchPill(vm) { scope.launch { drawer.open() } }
                if (vm.offline) {
                    Text("لا يوجد اتصال بالإنترنت — تُعرض آخر نسخة محفوظة",
                        modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.errorContainer).padding(8.dp),
                        textAlign = TextAlign.Center, fontSize = 13.sp)
                }
                Text(if (vm.query.isNotBlank()) "نتائج البحث" else (FOLDER_TITLES[vm.folder] ?: ""),
                    fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(20.dp, 6.dp))
                PullToRefreshBox(isRefreshing = vm.refreshing, onRefresh = { vm.refresh() }, modifier = Modifier.fillMaxSize()) {
                    if (vm.items.isEmpty() && !vm.refreshing) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(if (vm.query.isNotBlank()) "لا نتائج" else "لا توجد رسائل هنا", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    LazyColumn(Modifier.fillMaxSize()) {
                        items(vm.items, key = { it.id }) { item ->
                            val state = rememberSwipeToDismissBoxState(confirmValueChange = { v ->
                                if (v == SwipeToDismissBoxValue.Settled) false else { vm.swipe(item); true }
                            })
                            SwipeToDismissBox(state = state, backgroundContent = {
                                val danger = vm.folder != "inbox" && vm.folder != "trash"
                                Box(Modifier.fillMaxSize().background(if (danger) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer).padding(horizontal = 24.dp),
                                    contentAlignment = Alignment.CenterStart) {
                                    Icon(if (vm.folder == "inbox") Icons.Outlined.Archive else if (vm.folder == "trash") Icons.Outlined.Inbox else Icons.Outlined.Delete, null)
                                }
                            }) {
                                MailRow(item, vm)
                            }
                            LaunchedEffect(item.id) { if (item == vm.items.lastOrNull()) vm.loadMore() }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SearchPill(vm: MailVm, openDrawer: () -> Unit) {
    var text by remember(vm.query) { mutableStateOf(vm.query) }
    Surface(
        shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp).height(56.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = openDrawer) { Icon(Icons.Filled.Menu, "القائمة") }
            BasicTextField(
                value = text, onValueChange = { text = it }, singleLine = true,
                textStyle = LocalTextStyle.current.copy(color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { vm.search(text) }),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (text.isEmpty()) Text("البحث في البريد", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 16.sp)
                        inner()
                    }
                }
            )
            if (text.isNotEmpty()) IconButton(onClick = { text = ""; if (vm.query.isNotBlank()) vm.selectFolder(vm.folder) }) { Icon(Icons.Filled.Close, "مسح") }
            Box(Modifier.padding(horizontal = 8.dp).clickable { vm.screen = Screen.Settings }) {
                Avatar(vm.session?.name ?: "?", 36)
            }
        }
    }
}

@Composable
fun MailRow(m: MailItem, vm: MailVm) {
    val bold = if (m.unread) FontWeight.Bold else FontWeight.Normal
    val who = when (vm.folder) {
        "sent" -> "إلى: " + (m.to.firstOrNull()?.substringBefore('@') ?: "")
        "drafts" -> "مسودة"
        else -> if (m.fromName.isNotBlank()) m.fromName else m.from
    }
    Row(
        Modifier.fillMaxWidth()
            .background(if (m.unread) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.background)
            .clickable { if (vm.folder == "drafts") vm.editDraft(m) else vm.openThread(m) }
            .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Avatar(if (m.fromName.isNotBlank()) m.fromName else m.from)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(who + (if (m.count > 1) "  (${m.count})" else ""), Modifier.weight(1f), fontWeight = bold, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 15.sp)
                Text(fmtTime(m.ts), fontSize = 12.sp, fontWeight = bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(m.subject.ifBlank { "(بدون موضوع)" }, fontWeight = bold, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 14.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(m.snippet, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (m.attachments > 0) Icon(Icons.Filled.AttachFile, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                IconButton(onClick = { vm.toggleStar(m) }, Modifier.size(32.dp)) {
                    Icon(if (m.starred) Icons.Filled.Star else Icons.Outlined.StarBorder, "نجمة",
                        tint = if (m.starred) Color(0xFFF4B400) else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

// ---------- المحادثة ----------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThreadScreen(vm: MailVm, onSaveAtt: (Att) -> Unit) {
    val msgs = vm.thread
    val title = (vm.screen as? Screen.ThreadView)?.subject ?: ""
    val starred = msgs.isNotEmpty() && msgs.all { it.starred }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = { IconButton(onClick = { vm.screen = Screen.Mail }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "رجوع") } },
                actions = {
                    IconButton(onClick = { vm.threadAct("archive") }) { Icon(Icons.Outlined.Archive, "أرشفة") }
                    IconButton(onClick = { vm.threadAct("trash") }) { Icon(Icons.Outlined.Delete, "حذف") }
                    IconButton(onClick = { vm.threadAct("unread") }) { Icon(Icons.Outlined.MailOutline, "غير مقروءة") }
                    IconButton(onClick = { vm.threadAct("spam") }) { Icon(Icons.Outlined.Report, "غير مرغوب فيها") }
                }
            )
        }
    ) { pad ->
        if (vm.threadLoading) {
            Box(Modifier.padding(pad).fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            LazyColumn(Modifier.padding(pad).fillMaxSize()) {
                item {
                    Row(Modifier.fillMaxWidth().padding(16.dp, 4.dp, 8.dp, 12.dp), verticalAlignment = Alignment.Top) {
                        Text((msgs.firstOrNull()?.subject ?: title).ifBlank { "(بدون موضوع)" }, Modifier.weight(1f), fontSize = 22.sp)
                        IconButton(onClick = { vm.threadAct(if (starred) "unstar" else "star") }) {
                            Icon(if (starred) Icons.Filled.Star else Icons.Outlined.StarBorder, "نجمة",
                                tint = if (starred) Color(0xFFF4B400) else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    HorizontalDivider()
                }
                items(msgs, key = { it.id }) { m ->
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Avatar(if (m.fromName.isNotBlank()) m.fromName else m.from)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(if (m.fromName.isNotBlank()) m.fromName else m.from, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text("إلى: " + (m.to + m.cc).joinToString("، ") { it.substringBefore('@') }, fontSize = 12.sp,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(fmtTime(m.ts), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(12.dp))
                        SelectionContainer { Text(m.body, fontSize = 16.sp, lineHeight = 24.sp) }
                        m.atts.forEach { a ->
                            Spacer(Modifier.height(8.dp))
                            AssistChip(onClick = { onSaveAtt(a) }, label = { Text(a.name + "  (" + fmtSize(a.size) + ")") },
                                leadingIcon = { Icon(Icons.Filled.AttachFile, null, Modifier.size(18.dp)) })
                        }
                    }
                    HorizontalDivider()
                }
                item {
                    val last = msgs.lastOrNull()
                    if (last != null) Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = spacedBy(8.dp)) {
                        OutlinedButton(onClick = { vm.reply(last, false) }, Modifier.weight(1f)) {
                            Icon(Icons.AutoMirrored.Filled.Reply, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("رد")
                        }
                        if ((last.to + last.cc).size > 1) OutlinedButton(onClick = { vm.reply(last, true) }, Modifier.weight(1f)) { Text("رد للجميع") }
                        OutlinedButton(onClick = { vm.forward(last) }, Modifier.weight(1f)) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("توجيه")
                        }
                    }
                }
            }
        }
    }
}

// ---------- الإنشاء ----------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComposeScreen(vm: MailVm, onAttach: () -> Unit) {
    val d = vm.draft
    val plain = TextFieldDefaults.colors(
        focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
        focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent
    )
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = { Text("إنشاء") },
                navigationIcon = { IconButton(onClick = { vm.closeCompose() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "رجوع") } },
                actions = {
                    IconButton(onClick = onAttach) { Icon(Icons.Filled.AttachFile, "إرفاق") }
                    IconButton(onClick = { vm.send() }, enabled = !vm.sending) {
                        if (vm.sending) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                        else Icon(Icons.AutoMirrored.Filled.Send, "إرسال", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            )
        }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState())) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text("من", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(48.dp))
                Text(vm.session?.address ?: "")
            }
            HorizontalDivider()
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextField(d.to, { d.to = it; vm.suggest(it) }, Modifier.weight(1f), singleLine = true, colors = plain,
                    label = { Text("إلى") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
                TextButton(onClick = { d.showCc = !d.showCc }) { Text("Cc") }
            }
            vm.suggestions.forEach { s ->
                Text(s, Modifier.fillMaxWidth().clickable { vm.pickSuggestion(s) }.padding(horizontal = 20.dp, vertical = 10.dp),
                    color = MaterialTheme.colorScheme.primary)
            }
            if (d.showCc) {
                HorizontalDivider()
                TextField(d.cc, { d.cc = it }, Modifier.fillMaxWidth(), singleLine = true, colors = plain, label = { Text("نسخة (Cc)") })
            }
            HorizontalDivider()
            TextField(d.subject, { d.subject = it }, Modifier.fillMaxWidth(), singleLine = true, colors = plain, label = { Text("الموضوع") })
            HorizontalDivider()
            TextField(d.body, { d.body = it }, Modifier.fillMaxWidth().height(320.dp), colors = plain, label = { Text("اكتب رسالتك") })
            Row(Modifier.padding(horizontal = 12.dp), horizontalArrangement = spacedBy(8.dp)) {
                d.atts.forEach { a ->
                    InputChip(selected = false, onClick = { d.atts.remove(a) },
                        label = { Text(a.name, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(110.dp)) },
                        trailingIcon = { Icon(Icons.Filled.Close, "إزالة", Modifier.size(16.dp)) })
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

// ---------- الإعدادات ----------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(vm: MailVm) {
    var confirmDelete by remember { mutableStateOf(false) }
    var pw by remember { mutableStateOf("") }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(title = { Text("الإعدادات") },
                navigationIcon = { IconButton(onClick = { vm.screen = Screen.Mail }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "رجوع") } })
        }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(vm.session?.name ?: "?", 56)
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(vm.session?.name ?: "", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(vm.session?.address ?: "", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            HorizontalDivider()
            Text("الخادم", fontWeight = FontWeight.Bold)
            Text(vm.session?.base ?: "", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            Text("الإشعارات: يفحص التطبيق صندوق الوارد في الخلفية كل 15 دقيقة تقريباً.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("البريد حالياً بين مستخدمي Rimail فقط. المراسلة مع Gmail وHotmail تحتاج نطاقاً خاصاً (انظر README).", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            HorizontalDivider()
            OutlinedButton(onClick = { vm.logout() }, Modifier.fillMaxWidth()) { Text("تسجيل الخروج") }
            TextButton(onClick = { confirmDelete = true }, Modifier.fillMaxWidth()) { Text("حذف الحساب نهائياً", color = MaterialTheme.colorScheme.error) }
            Text("Rimail 0.1.0", Modifier.fillMaxWidth(), textAlign = TextAlign.Center, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("حذف الحساب") },
            text = {
                Column(verticalArrangement = spacedBy(8.dp)) {
                    Text("سيُحذف حسابك وكل رسائلك ولا يمكن التراجع. أدخل كلمة المرور للتأكيد.")
                    OutlinedTextField(pw, { pw = it }, singleLine = true, visualTransformation = PasswordVisualTransformation(), label = { Text("كلمة المرور") })
                }
            },
            confirmButton = { TextButton(onClick = { vm.deleteAccount(pw); confirmDelete = false }) { Text("حذف", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("إلغاء") } }
        )
    }
}
