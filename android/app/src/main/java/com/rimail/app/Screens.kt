package com.rimail.app

import android.app.DatePickerDialog
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.text.ClickableText
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.material.icons.outlined.Person
import android.app.TimePickerDialog
import android.content.Context
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material.icons.outlined.MarkEmailUnread
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Snooze
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.PaddingValues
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

@Composable
fun UserAvatar(vm: MailVm, handle: String, name: String, size: Int = 40) {
    val h = handle.substringBefore('@').lowercase()
    LaunchedEffect(h) { vm.requestAvatar(h) }
    val bmp = vm.avatars[h]
    if (bmp != null) Image(bitmap = bmp, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(size.dp).clip(CircleShape))
    else Avatar(name.ifBlank { handle }, size)
}

val LABEL_COLORS = listOf("#1A73E8", "#D93025", "#188038", "#E37400", "#9334E6", "#007B83", "#C5221F", "#5F6368")

fun labelColor(hex: String): Color = try { Color(android.graphics.Color.parseColor(hex)) } catch (e: Exception) { Color(0xFF1A73E8) }

fun quickTimes(): List<Pair<String, Long>> {
    fun at(addDays: Int, hour: Int): Long {
        val c = Calendar.getInstance()
        c.add(Calendar.DAY_OF_YEAR, addDays)
        c.set(Calendar.HOUR_OF_DAY, hour); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis / 1000
    }
    val t = System.currentTimeMillis() / 1000
    val out = ArrayList<Pair<String, Long>>()
    out.add("بعد ساعة" to t + 3600)
    if (Calendar.getInstance().get(Calendar.HOUR_OF_DAY) < 18) out.add("هذا المساء (6 م)" to at(0, 18))
    out.add("غداً صباحاً (8 ص)" to at(1, 8))
    out.add("بعد أسبوع (8 ص)" to at(7, 8))
    return out
}

fun pickDateTime(ctx: Context, onPicked: (Long) -> Unit) {
    val c = Calendar.getInstance()
    DatePickerDialog(ctx, { _, y, m, d ->
        TimePickerDialog(ctx, { _, h, mi ->
            val t = Calendar.getInstance()
            t.set(y, m, d, h, mi, 0); t.set(Calendar.MILLISECOND, 0)
            onPicked(t.timeInMillis / 1000)
        }, 9, 0, false).show()
    }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
}

@Composable
fun TimeChoiceDialog(title: String, onDismiss: () -> Unit, onPick: (Long) -> Unit) {
    val ctx = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                quickTimes().forEach { (label, ts) ->
                    Text(label, Modifier.fillMaxWidth().clickable { onPick(ts); onDismiss() }.padding(vertical = 12.dp), fontSize = 16.sp)
                }
                Text("اختيار تاريخ ووقت…", Modifier.fillMaxWidth().clickable { onDismiss(); pickDateTime(ctx) { onPick(it) } }.padding(vertical = 12.dp),
                    fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
fun LabelEditDialog(initName: String, initColor: String, onSave: (String, String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(initName) }
    var color by remember { mutableStateOf(initColor) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initName.isBlank()) "تصنيف جديد" else "تعديل التصنيف") },
        text = {
            Column(verticalArrangement = spacedBy(12.dp)) {
                OutlinedTextField(name, { name = it.take(30) }, singleLine = true, label = { Text("اسم التصنيف") })
                Row(horizontalArrangement = spacedBy(8.dp)) {
                    LABEL_COLORS.forEach { c ->
                        Box(Modifier.size(30.dp).clip(CircleShape).background(labelColor(c)).clickable { color = c }, contentAlignment = Alignment.Center) {
                            if (c == color) Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { if (name.isNotBlank()) { onSave(name.trim(), color); onDismiss() } }) { Text("حفظ") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
fun ApplyLabelsDialog(vm: MailVm, threads: List<String>, initial: Set<Long>, onDismiss: () -> Unit) {
    var checked by remember { mutableStateOf(initial) }
    var creating by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تصنيف المحادثة") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (vm.labels.isEmpty()) Text("لا توجد تصنيفات بعد. أنشئ أول تصنيف.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                vm.labels.forEach { l ->
                    Row(Modifier.fillMaxWidth().clickable { checked = if (l.id in checked) checked - l.id else checked + l.id }, verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = l.id in checked, onCheckedChange = { on -> checked = if (on) checked + l.id else checked - l.id })
                        Box(Modifier.size(12.dp).clip(CircleShape).background(labelColor(l.color)))
                        Spacer(Modifier.width(8.dp))
                        Text(l.name)
                    }
                }
                TextButton(onClick = { creating = true }) { Icon(Icons.Filled.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("تصنيف جديد") }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val add = (checked - initial).toList()
                val rem = (initial - checked).toList()
                vm.applyLabels(threads, add, rem)
                onDismiss()
            }) { Text("تطبيق") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
    if (creating) LabelEditDialog("", LABEL_COLORS[0], { n, c -> vm.saveLabel(null, n, c) { id -> checked = checked + id } }, { creating = false })
}

@Composable
fun ManageLabelsDialog(vm: MailVm, onDismiss: () -> Unit) {
    var editing by remember { mutableStateOf<Label?>(null) }
    var creating by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إدارة التصنيفات") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (vm.labels.isEmpty()) Text("لا توجد تصنيفات.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                vm.labels.forEach { l ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(14.dp).clip(CircleShape).background(labelColor(l.color)))
                        Spacer(Modifier.width(10.dp))
                        Text(l.name, Modifier.weight(1f))
                        IconButton(onClick = { editing = l }) { Icon(Icons.Filled.Edit, "تعديل") }
                        IconButton(onClick = { vm.deleteLabel(l.id) }) { Icon(Icons.Outlined.Delete, "حذف") }
                    }
                }
                TextButton(onClick = { creating = true }) { Icon(Icons.Filled.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("تصنيف جديد") }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("تم") } }
    )
    editing?.let { l -> LabelEditDialog(l.name, l.color, { n, c -> vm.saveLabel(l.id, n, c) }, { editing = null }) }
    if (creating) LabelEditDialog("", LABEL_COLORS[0], { n, c -> vm.saveLabel(null, n, c) }, { creating = false })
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
    "all" to "كل البريد", "spam" to "غير المرغوب فيها", "trash" to "المهملات", "archive" to "الأرشيف",
    "snoozed" to "المؤجّلة", "scheduled" to "المجدولة"
)

// ---------- القائمة الرئيسية ----------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MailScreen(vm: MailVm) {
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var showLabelDialog by remember { mutableStateOf(false) }
    var showSnooze by remember { mutableStateOf(false) }
    var showManage by remember { mutableStateOf(false) }
    var showEmpty by remember { mutableStateOf(false) }
    val selecting = vm.selected.isNotEmpty()
    BackHandler(enabled = drawer.isOpen) { scope.launch { drawer.close() } }
    BackHandler(enabled = selecting) { vm.clearSelection() }
    BackHandler(enabled = !drawer.isOpen && !selecting && (vm.query.isNotBlank() || vm.folder != "inbox")) { vm.selectFolder("inbox") }

    val entries: List<Triple<String, String, ImageVector>> = listOf(
        Triple("inbox", "الوارد", Icons.Outlined.Inbox),
        Triple("starred", "المميّزة بنجمة", Icons.Outlined.StarBorder),
        Triple("snoozed", "المؤجّلة", Icons.Outlined.Snooze),
        Triple("sent", "المرسَل", Icons.AutoMirrored.Filled.Send),
        Triple("scheduled", "المجدولة", Icons.Outlined.Schedule),
        Triple("drafts", "المسودّات", Icons.Outlined.Drafts),
        Triple("all", "كل البريد", Icons.Outlined.AllInbox),
        Triple("spam", "غير المرغوب فيها", Icons.Outlined.Report),
        Triple("trash", "المهملات", Icons.Outlined.Delete)
    )

    ModalNavigationDrawer(
        drawerState = drawer,
        drawerContent = {
            ModalDrawerSheet {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text("Rimail", color = MaterialTheme.colorScheme.primary, fontSize = 24.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(28.dp, 24.dp, 16.dp, 4.dp))
                    AccountSwitcher(vm) { scope.launch { drawer.close() } }
                    HorizontalDivider()
                    Spacer(Modifier.height(8.dp))
                    entries.forEach { (id, label, icon) ->
                        val n = if (id == "drafts" || id == "scheduled" || id == "snoozed") (vm.totals[id] ?: 0) else (vm.unread[id] ?: 0)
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
                    Text("التصنيفات", Modifier.padding(28.dp, 4.dp), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    vm.labels.forEach { l ->
                        NavigationDrawerItem(
                            label = { Text(l.name) },
                            icon = { Icon(Icons.Outlined.LocalOffer, null, tint = labelColor(l.color)) },
                            badge = { if (l.unread > 0) Text(l.unread.toString(), fontWeight = FontWeight.Bold) },
                            selected = vm.folder == "label:" + l.id && vm.query.isBlank(),
                            onClick = { scope.launch { drawer.close() }; vm.selectFolder("label:" + l.id) },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                        )
                    }
                    NavigationDrawerItem(
                        label = { Text("إنشاء / إدارة التصنيفات") }, icon = { Icon(Icons.Filled.Add, null) },
                        selected = false, onClick = { scope.launch { drawer.close() }; showManage = true },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    NavigationDrawerItem(
                        label = { Text("جهات الاتصال") }, icon = { Icon(Icons.Outlined.Person, null) },
                        selected = false, onClick = { scope.launch { drawer.close() }; vm.screen = Screen.Contacts },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )
                    NavigationDrawerItem(
                        label = { Text("الإعدادات") }, icon = { Icon(Icons.Outlined.Settings, null) },
                        selected = false, onClick = { scope.launch { drawer.close() }; vm.screen = Screen.Settings },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            floatingActionButton = {
                if (!selecting) ExtendedFloatingActionButton(
                    onClick = { vm.newCompose() },
                    icon = { Icon(Icons.Filled.Edit, null) },
                    text = { Text("إنشاء") }
                )
            }
        ) { pad ->
            Column(Modifier.padding(pad).fillMaxSize()) {
                if (selecting) SelectionBar(vm, onLabel = { showLabelDialog = true }, onSnooze = { showSnooze = true })
                else SearchPill(vm) { scope.launch { drawer.open() } }
                if (vm.offline) {
                    Text("لا يوجد اتصال بالإنترنت — تُعرض آخر نسخة محفوظة",
                        modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.errorContainer).padding(8.dp),
                        textAlign = TextAlign.Center, fontSize = 13.sp)
                }
                if (!selecting) SearchChips(vm)
                val title = if (vm.query.isNotBlank()) "نتائج البحث" else (FOLDER_TITLES[vm.folder] ?: vm.labelTitle(vm.folder) ?: "")
                Text(title, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(20.dp, 6.dp))
                if ((vm.folder == "trash" || vm.folder == "spam") && vm.items.isNotEmpty() && vm.query.isBlank()) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("تبقى الرسائل هنا حتى تفرّغها يدوياً.", Modifier.weight(1f), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(onClick = { showEmpty = true }) { Text(if (vm.folder == "trash") "إفراغ المهملات الآن" else "إفراغ غير المرغوب", color = MaterialTheme.colorScheme.error) }
                    }
                }
                PullToRefreshBox(isRefreshing = vm.refreshing, onRefresh = { vm.refresh() }, modifier = Modifier.fillMaxSize()) {
                    if (vm.items.isEmpty() && !vm.refreshing) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(if (vm.query.isNotBlank()) "لا نتائج" else "لا توجد رسائل هنا", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    LazyColumn(Modifier.fillMaxSize()) {
                        items(vm.items, key = { it.id }) { item ->
                            val state = rememberSwipeToDismissBoxState(confirmValueChange = { v ->
                                if (v == SwipeToDismissBoxValue.Settled || vm.selected.isNotEmpty()) false else { vm.swipe(item); true }
                            })
                            SwipeToDismissBox(state = state, backgroundContent = {
                                val archiveLike = vm.folder == "inbox" && vm.swipeArchive
                                val danger = !(archiveLike || vm.folder == "trash" || vm.folder == "snoozed")
                                Box(Modifier.fillMaxSize().background(if (danger) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer).padding(horizontal = 24.dp),
                                    contentAlignment = Alignment.CenterStart) {
                                    Icon(if (archiveLike) Icons.Outlined.Archive else if (vm.folder == "trash" || vm.folder == "snoozed") Icons.Outlined.Inbox else Icons.Outlined.Delete, null)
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
    if (showLabelDialog) {
        val sel = vm.selectedItems()
        val initial = if (sel.isEmpty()) emptySet() else sel.map { it.labels.toSet() }.reduce { a, b -> a.intersect(b) }
        ApplyLabelsDialog(vm, vm.selected.toList(), initial) { showLabelDialog = false }
    }
    if (showSnooze) TimeChoiceDialog("تأجيل حتى…", { showSnooze = false }) { ts -> vm.snooze(vm.selected.toList(), ts) }
    if (showManage) ManageLabelsDialog(vm) { showManage = false }
    if (showEmpty) AlertDialog(
        onDismissRequest = { showEmpty = false },
        title = { Text("إفراغ نهائي؟") },
        text = { Text("ستُحذف كل الرسائل في هذا المجلد نهائياً ولا يمكن استرجاعها.") },
        confirmButton = { TextButton(onClick = { showEmpty = false; vm.emptyCurrent() }) { Text("إفراغ", color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = { showEmpty = false }) { Text("إلغاء") } }
    )
}

@Composable
fun SelectionBar(vm: MailVm, onLabel: () -> Unit, onSnooze: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    val sel = vm.selectedItems()
    val anyUnread = sel.any { it.unread }
    Surface(color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.height(56.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { vm.clearSelection() }) { Icon(Icons.Filled.Close, "إلغاء التحديد") }
            Text(vm.selected.size.toString(), Modifier.weight(1f), fontSize = 18.sp, fontWeight = FontWeight.Bold)
            if (vm.folder != "archive" && vm.folder != "trash") IconButton(onClick = { vm.bulk("archive") }) { Icon(Icons.Outlined.Archive, "أرشفة") }
            IconButton(onClick = { vm.bulk(if (vm.folder == "trash" || vm.folder == "spam" || vm.folder == "drafts" || vm.folder == "scheduled") "delete" else "trash") }) { Icon(Icons.Outlined.Delete, "حذف") }
            IconButton(onClick = { vm.bulk(if (anyUnread) "read" else "unread") }) {
                Icon(if (anyUnread) Icons.Outlined.MarkEmailRead else Icons.Outlined.MarkEmailUnread, "قراءة")
            }
            IconButton(onClick = onLabel) { Icon(Icons.Outlined.LocalOffer, "تصنيف") }
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, "المزيد") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("تأجيل") }, onClick = { menu = false; onSnooze() })
                    DropdownMenuItem(text = { Text("إضافة نجمة") }, onClick = { menu = false; vm.bulk("star") })
                    DropdownMenuItem(text = { Text("إزالة النجمة") }, onClick = { menu = false; vm.bulk("unstar") })
                    if (vm.folder != "spam") DropdownMenuItem(text = { Text("إبلاغ عن رسائل مزعجة") }, onClick = { menu = false; vm.bulk("spam") })
                    if (vm.folder == "trash" || vm.folder == "spam" || vm.folder == "archive") DropdownMenuItem(text = { Text("نقل إلى الوارد") }, onClick = { menu = false; vm.bulk("inbox") })
                }
            }
        }
    }
}

@Composable
fun SearchChips(vm: MailVm) {
    val chips = listOf("غير مقروءة" to "is:unread", "بنجمة" to "is:starred", "مع مرفق" to "has:attachment", "في كل البريد" to "in:all")
    LazyRow(contentPadding = PaddingValues(horizontal = 12.dp), horizontalArrangement = spacedBy(8.dp)) {
        items(chips) { (label, q) ->
            AssistChip(onClick = { vm.search(q) }, label = { Text(label, fontSize = 13.sp) })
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
                        if (text.isEmpty()) Text("البحث في البريد  (from: to: subject: has:attachment …)", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp, maxLines = 1)
                        inner()
                    }
                }
            )
            if (text.isNotEmpty()) IconButton(onClick = { text = ""; if (vm.query.isNotBlank()) vm.selectFolder(vm.folder) }) { Icon(Icons.Filled.Close, "مسح") }
            Box(Modifier.padding(horizontal = 8.dp).clickable { vm.screen = Screen.Settings }) {
                UserAvatar(vm, vm.session?.handle ?: "", vm.session?.name ?: "?", 36)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MailRow(m: MailItem, vm: MailVm) {
    val bold = if (m.unread) FontWeight.Bold else FontWeight.Normal
    val isSel = m.thread in vm.selected
    val who = when (vm.folder) {
        "sent", "scheduled" -> "إلى: " + (m.to.firstOrNull()?.substringBefore('@') ?: "")
        "drafts" -> "مسودة"
        else -> if (m.fromName.isNotBlank()) m.fromName else m.from
    }
    val bg = if (isSel) MaterialTheme.colorScheme.secondaryContainer else if (m.unread) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.background
    Row(
        Modifier.fillMaxWidth().background(bg)
            .combinedClickable(
                onClick = {
                    if (vm.selected.isNotEmpty()) vm.toggleSelect(m)
                    else if (vm.folder == "drafts") vm.editDraft(m) else vm.openThread(m)
                },
                onLongClick = { vm.toggleSelect(m) }
            )
            .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.Top
    ) {
        if (isSel) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Check, null, tint = MaterialTheme.colorScheme.onPrimary)
            }
        } else {
            Box(Modifier.clickable { vm.toggleSelect(m) }) { UserAvatar(vm, m.from, if (m.fromName.isNotBlank()) m.fromName else m.from) }
        }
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
            if (m.snooze > 0) Text("مؤجّلة حتى " + fmtTime(m.snooze), fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
            if (m.labels.isNotEmpty()) Row(horizontalArrangement = spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
                m.labels.mapNotNull { id -> vm.labels.firstOrNull { l -> l.id == id } }.take(3).forEach { l ->
                    Text(l.name, color = Color.White, fontSize = 11.sp, maxLines = 1,
                        modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(labelColor(l.color)).padding(horizontal = 6.dp, vertical = 2.dp))
                }
            }
        }
    }
}

// ---------- الروابط ----------
private val LINK_RE = Regex("(https?://[^\\s<>\"']+|www\\.[^\\s<>\"']+|[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}|[A-Za-z0-9._-]{3,30}@rimail)")
private const val TRAIL = ".,;:!?)]}،؛؟\"'"

fun linkify(text: String, color: Color): AnnotatedString = buildAnnotatedString {
    var last = 0
    for (m in LINK_RE.findAll(text)) {
        var v = m.value
        while (v.isNotEmpty() && v.last() in TRAIL) v = v.dropLast(1)
        if (v.length < 4) continue
        val start = m.range.first
        append(text.substring(last, start))
        val from = length
        append(v)
        addStyle(SpanStyle(color = color, textDecoration = TextDecoration.Underline), from, length)
        addStringAnnotation("URL", v, from, length)
        last = start + v.length
    }
    append(text.substring(last))
}

val SHORTENERS = listOf("bit.ly", "t.co", "tinyurl.com", "goo.gl", "is.gd", "cutt.ly", "ow.ly", "rb.gy", "shorturl.at")

fun linkWarnings(url: String): List<String> {
    val out = ArrayList<String>()
    val u = try { Uri.parse(url) } catch (e: Exception) { return listOf("رابط غير صالح") }
    val host = (u.host ?: "").lowercase()
    if (u.scheme == "http") out.add("الاتصال غير مشفّر (http)")
    if (host.startsWith("xn--") || host.contains(".xn--")) out.add("العنوان يحوي أحرفاً دولية قد تُستخدم للتمويه")
    if (Regex("^[0-9.]+$").matches(host) || host.contains(':')) out.add("العنوان رقمي وليس اسم موقع")
    if (u.userInfo != null) out.add("يحوي اسماً قبل الموقع — أسلوب تضليل شائع")
    if (SHORTENERS.any { host == it }) out.add("رابط مختصر: وجهته الحقيقية مخفية")
    if (host.count { it == '.' } >= 4) out.add("اسم الموقع طويل بشكل مريب")
    return out
}

@Composable
fun LinkDialog(url: String, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val host = try { Uri.parse(url).host ?: url } catch (e: Exception) { url }
    val warns = linkWarnings(url)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("فتح الرابط؟") },
        text = {
            Column(verticalArrangement = spacedBy(8.dp)) {
                Text("الموقع: $host", fontWeight = FontWeight.Bold)
                Text(url, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 4, overflow = TextOverflow.Ellipsis)
                warns.forEach { Text("⚠ $it", color = MaterialTheme.colorScheme.error, fontSize = 13.sp) }
                if (warns.isEmpty()) Text("تأكد أنك تثق بمرسل الرسالة قبل المتابعة.", fontSize = 13.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                try { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } catch (e: Exception) { }
                onDismiss()
            }) { Text("فتح") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
fun BodyText(vm: MailVm, text: String) {
    val primary = MaterialTheme.colorScheme.primary
    val ann = remember(text, primary) { linkify(text, primary) }
    ClickableText(
        text = ann,
        style = TextStyle(fontSize = 16.sp, lineHeight = 24.sp, color = MaterialTheme.colorScheme.onSurface),
        onClick = { off -> ann.getStringAnnotations("URL", off, off).firstOrNull()?.let { vm.openLink(it.item) } }
    )
}

// ---------- المحادثة ----------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThreadScreen(vm: MailVm, onSaveAtt: (Att) -> Unit) {
    vm.attMenu?.let { a ->
        AlertDialog(
            onDismissRequest = { vm.attMenu = null },
            title = { Text(a.name, maxLines = 2, overflow = TextOverflow.Ellipsis) },
            text = {
                Column {
                    Text(fmtSize(a.size), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { vm.attMenu = null; vm.attExternal(a, 0) }, Modifier.fillMaxWidth()) { Text("فتح الملف", Modifier.fillMaxWidth()) }
                    TextButton(onClick = { vm.attMenu = null; onSaveAtt(a) }, Modifier.fillMaxWidth()) { Text("حفظ في Drive أو الجهاز", Modifier.fillMaxWidth()) }
                    TextButton(onClick = { vm.attMenu = null; vm.attExternal(a, 1) }, Modifier.fillMaxWidth()) { Text("مشاركة…", Modifier.fillMaxWidth()) }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { vm.attMenu = null }) { Text("إلغاء") } }
        )
    }
    val msgs = vm.thread
    val tid = (vm.screen as? Screen.ThreadView)?.tid ?: ""
    val title = (vm.screen as? Screen.ThreadView)?.subject ?: ""
    val starred = msgs.isNotEmpty() && msgs.all { it.starred }
    val me = vm.session?.handle ?: ""
    var showReport by remember { mutableStateOf(false) }
    if (showReport) {
        val rm = msgs.lastOrNull { it.from != me && it.from != "rimail" }
        if (rm != null) ReportDialog(vm, rm.id, if (rm.fromName.isNotBlank()) rm.fromName else rm.from) { showReport = false } else showReport = false
    }
    var menu by remember { mutableStateOf(false) }
    var showLabels by remember { mutableStateOf(false) }
    var showSnooze by remember { mutableStateOf(false) }
    val scheduled = msgs.isNotEmpty() && msgs.all { it.folder == "scheduled" }
    val shareCtx = LocalContext.current
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = { IconButton(onClick = { vm.screen = Screen.Mail }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "رجوع") } },
                actions = {
                    IconButton(onClick = { vm.threadAct("archive") }) { Icon(Icons.Outlined.Archive, "أرشفة") }
                    IconButton(onClick = { vm.threadAct("trash") }) { Icon(Icons.Outlined.Delete, "حذف") }
                    IconButton(onClick = { vm.threadAct("unread") }) { Icon(Icons.Outlined.MarkEmailUnread, "غير مقروءة") }
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, "المزيد") }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(text = { Text("تأجيل") }, onClick = { menu = false; showSnooze = true })
                            DropdownMenuItem(text = { Text("تصنيف") }, onClick = { menu = false; showLabels = true })
                            DropdownMenuItem(text = { Text("مشاركة النص") }, onClick = {
                                menu = false
                                val txt = msgs.joinToString("\n\n————\n\n") { (if (it.fromName.isNotBlank()) it.fromName else it.from) + " — " + fmtTime(it.ts) + "\n" + it.body }
                                val i = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_SUBJECT, msgs.firstOrNull()?.subject ?: "").putExtra(Intent.EXTRA_TEXT, txt)
                                try { shareCtx.startActivity(Intent.createChooser(i, "مشاركة")) } catch (e: Exception) { }
                            })
                            DropdownMenuItem(text = { Text("كتم المحادثة") }, onClick = { menu = false; vm.muteOpenThread() })
                            DropdownMenuItem(text = { Text("نقل إلى السبام") }, onClick = { menu = false; vm.threadAct("spam") })
                            if (msgs.any { it.from != me && it.from != "rimail" }) DropdownMenuItem(text = { Text("إبلاغ للإدارة…") }, onClick = { menu = false; showReport = true })
                            val other = msgs.firstOrNull { it.from != me }
                            if (other != null && other.from != "rimail" && vm.contacts.none { it.handle == other.from }) DropdownMenuItem(text = { Text("إضافة إلى جهات الاتصال") },
                                onClick = { menu = false; vm.saveContact(other.from, other.fromName, false, "أُضيف إلى جهات الاتصال") })
                            if (other != null) DropdownMenuItem(text = { Text("حظر " + (if (other.fromName.isNotBlank()) other.fromName else other.from)) },
                                onClick = { menu = false; vm.blockSender(other.from) })
                        }
                    }
                }
            )
        }
    ) { pad ->
        if (vm.threadLoading) {
            Box(Modifier.padding(pad).fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            LazyColumn(Modifier.padding(pad).fillMaxSize()) {
                item {
                    Row(Modifier.fillMaxWidth().padding(16.dp, 4.dp, 8.dp, 4.dp), verticalAlignment = Alignment.Top) {
                        Text((msgs.firstOrNull()?.subject ?: title).ifBlank { "(بدون موضوع)" }, Modifier.weight(1f), fontSize = 22.sp)
                        IconButton(onClick = { vm.threadAct(if (starred) "unstar" else "star") }) {
                            Icon(if (starred) Icons.Filled.Star else Icons.Outlined.StarBorder, "نجمة",
                                tint = if (starred) Color(0xFFF4B400) else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (scheduled) Text("رسالة مجدولة — ستُرسل " + fmtTime(msgs.first().ts), Modifier.padding(16.dp, 0.dp, 16.dp, 8.dp),
                        color = MaterialTheme.colorScheme.primary, fontSize = 14.sp)
                    val ls = vm.threadLabels.mapNotNull { id -> vm.labels.firstOrNull { l -> l.id == id } }
                    if (ls.isNotEmpty()) Row(Modifier.padding(16.dp, 0.dp, 16.dp, 10.dp), horizontalArrangement = spacedBy(6.dp)) {
                        ls.forEach { l ->
                            Text(l.name, color = Color.White, fontSize = 12.sp,
                                modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(labelColor(l.color)).padding(horizontal = 8.dp, vertical = 3.dp))
                        }
                    }
                    HorizontalDivider()
                }
                items(msgs, key = { it.id }) { m ->
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            UserAvatar(vm, m.from, if (m.fromName.isNotBlank()) m.fromName else m.from)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(if (m.fromName.isNotBlank()) m.fromName else m.from, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text("إلى: " + (m.to + m.cc).joinToString("، ") { it.substringBefore('@') }, fontSize = 12.sp,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(fmtTime(m.ts), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(12.dp))
                        BodyText(vm, m.body)
                        m.atts.forEach { a ->
                            Spacer(Modifier.height(8.dp))
                            AssistChip(onClick = { vm.attMenu = a }, label = { Text(a.name + "  (" + fmtSize(a.size) + ")") },
                                leadingIcon = { Icon(Icons.Filled.AttachFile, null, Modifier.size(18.dp)) })
                        }
                    }
                    HorizontalDivider()
                }
                item {
                    val last = msgs.lastOrNull()
                    if (last != null && !scheduled && last.from != me) Row(Modifier.fillMaxWidth().padding(16.dp, 8.dp, 16.dp, 0.dp), horizontalArrangement = spacedBy(8.dp)) {
                        listOf("شكراً!", "تمام 👍", "سأرد عليك قريباً").forEach { q ->
                            AssistChip(onClick = { vm.quickReply(last, q) }, label = { Text(q, fontSize = 13.sp) })
                        }
                    }
                    if (last != null && !scheduled) Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = spacedBy(8.dp)) {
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
    vm.linkPrompt?.let { u -> LinkDialog(u) { vm.linkPrompt = null } }
    if (showLabels) ApplyLabelsDialog(vm, listOf(tid), vm.threadLabels.toSet()) { showLabels = false }
    if (showSnooze) TimeChoiceDialog("تأجيل حتى…", { showSnooze = false }) { ts -> vm.snoozeOpenThread(ts) }
}

// ---------- الإنشاء ----------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComposeScreen(vm: MailVm, onAttach: (Int) -> Unit) {
    var attOpen by remember { mutableStateOf(false) }
    val d = vm.draft
    var showSchedule by remember { mutableStateOf(false) }
    var cMenu by remember { mutableStateOf(false) }
    var showTpl by remember { mutableStateOf(false) }
    var saveTpl by remember { mutableStateOf(false) }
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
                    Box {
                        IconButton(onClick = { attOpen = true }) { Icon(Icons.Filled.AttachFile, "إرفاق") }
                        DropdownMenu(expanded = attOpen, onDismissRequest = { attOpen = false }) {
                            DropdownMenuItem(text = { Text("ملف من Google Drive أو الجهاز") }, onClick = { attOpen = false; onAttach(0) })
                            DropdownMenuItem(text = { Text("صورة من المعرض") }, onClick = { attOpen = false; onAttach(1) })
                        }
                    }
                    IconButton(onClick = { vm.send() }) {
                        Icon(Icons.AutoMirrored.Filled.Send, "إرسال", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { showSchedule = true }) { Icon(Icons.Outlined.Schedule, "جدولة الإرسال") }
                    Box {
                        IconButton(onClick = { cMenu = true }) { Icon(Icons.Filled.MoreVert, "المزيد") }
                        DropdownMenu(expanded = cMenu, onDismissRequest = { cMenu = false }) {
                            DropdownMenuItem(text = { Text("إدراج قالب…") }, onClick = { cMenu = false; showTpl = true })
                            DropdownMenuItem(text = { Text("حفظ النص كقالب") }, onClick = { cMenu = false; saveTpl = true })
                        }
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
    if (showSchedule) TimeChoiceDialog("جدولة الإرسال", { showSchedule = false }) { ts -> vm.send(ts) }
    if (showTpl) AlertDialog(
        onDismissRequest = { showTpl = false },
        title = { Text("القوالب") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (vm.templates.isEmpty()) Text("لا توجد قوالب. اكتب نصاً ثم اختر «حفظ النص كقالب».", color = MaterialTheme.colorScheme.onSurfaceVariant)
                vm.templates.forEachIndexed { i, t ->
                    Column(Modifier.fillMaxWidth().clickable { vm.insertTemplate(i); showTpl = false }.padding(vertical = 8.dp)) {
                        Text(t.first, fontWeight = FontWeight.Bold)
                        Text(t.second, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    HorizontalDivider()
                }
            }
        },
        confirmButton = { TextButton(onClick = { showTpl = false }) { Text("إغلاق") } }
    )
    if (saveTpl) {
        var title by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { saveTpl = false },
            title = { Text("حفظ كقالب") },
            text = { OutlinedTextField(title, { title = it }, singleLine = true, label = { Text("اسم القالب") }) },
            confirmButton = { TextButton(onClick = { vm.addTemplate(title, d.body); saveTpl = false }) { Text("حفظ") } },
            dismissButton = { TextButton(onClick = { saveTpl = false }) { Text("إلغاء") } }
        )
    }
}


// ---------- الإعدادات ----------
@Composable
fun SectionTitle(t: String) {
    Text(t, Modifier.padding(top = 8.dp), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 14.sp)
}

@Composable
fun SettingRow(title: String, sub: String? = null, onClick: (() -> Unit)? = null, trailing: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable { onClick() } else Modifier).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp)
            if (sub != null) Text(sub, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        trailing()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(vm: MailVm) {
    var confirmDelete by remember { mutableStateOf(false) }
    var showPw by remember { mutableStateOf(false) }
    var showApps by remember { mutableStateOf(false) }
    if (showApps) RimailAppsDialog { showApps = false }
    var showAbout by remember { mutableStateOf(false) }
    if (showAbout) AboutDialog { showAbout = false }
    var showPrivacy by remember { mutableStateOf(false) }
    if (showPrivacy) PrivacyDialog { showPrivacy = false }
    var showVac by remember { mutableStateOf(false) }
    var showBlocked by remember { mutableStateOf(false) }
    var showLabels by remember { mutableStateOf(false) }
    var showFilters by remember { mutableStateOf(false) }
    var showTpls by remember { mutableStateOf(false) }
    var showPin by remember { mutableStateOf(false) }
    var pw by remember { mutableStateOf("") }
    val p = vm.profile
    val ctxS = LocalContext.current
    val scopeS = rememberCoroutineScope()
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(title = { Text("الإعدادات") },
                navigationIcon = { IconButton(onClick = { vm.screen = Screen.Mail }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "رجوع") } })
        }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth().clickable { vm.screen = Screen.Profile }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                UserAvatar(vm, vm.session?.handle ?: "", vm.session?.name ?: "?", 64)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(vm.session?.name ?: "", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(vm.session?.address ?: "", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (!p?.about.isNullOrBlank()) Text(p?.about ?: "", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text("تعديل", color = MaterialTheme.colorScheme.primary)
            }
            HorizontalDivider()

            SectionTitle("المظهر")
            Row(horizontalArrangement = spacedBy(8.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                listOf(0 to "حسب النظام", 1 to "فاتح", 2 to "داكن").forEach { (m, label) ->
                    FilterChip(selected = vm.themeMode == m, onClick = { vm.setTheme(m) }, label = { Text(label) })
                }
            }
            SettingRow("إجراء السحب في الوارد", if (vm.swipeArchive) "أرشفة" else "حذف") {
                Row(horizontalArrangement = spacedBy(8.dp)) {
                    FilterChip(selected = vm.swipeArchive, onClick = { vm.setSwipe(true) }, label = { Text("أرشفة") })
                    FilterChip(selected = !vm.swipeArchive, onClick = { vm.setSwipe(false) }, label = { Text("حذف") })
                }
            }
            HorizontalDivider()

            SectionTitle("البريد")
            SettingRow("الإشعارات", "فحص الوارد في الخلفية كل 15 دقيقة تقريباً") {
                Switch(checked = vm.notifyOn, onCheckedChange = { vm.setNotify(it) })
            }
            SettingRow("قوالب الرسائل", "${vm.templates.size} قالب", onClick = { showTpls = true })
            SettingRow("الرد التلقائي (أنا في إجازة)", if (p?.vacation?.on == true) "مفعّل" else "غير مفعّل", onClick = { showVac = true })
            SettingRow("التصنيفات", "${vm.labels.size} تصنيف", onClick = { showLabels = true })
            SettingRow("المرشّحات التلقائية", "${vm.filters.size} مرشّح — تنظيم الرسائل الواردة تلقائياً", onClick = { showFilters = true })
            SettingRow("جهات الاتصال", "${vm.contacts.size} جهة", onClick = { vm.screen = Screen.Contacts })
            if (vm.isAdmin) SettingRow("لوحة المشرف", "البلاغات والمستخدمون والإحصائيات والإعلانات", onClick = { vm.screen = Screen.Admin })
            SettingRow("مشاركة Rimail مع أصدقائك", "أرسل رابط التثبيت عبر واتساب أو أي تطبيق", onClick = {
                val i = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, "جرّب Rimail \u2014 بريد سريع وآمن بالعربية \uD83D\uDCEC\nحمّل التطبيق من هنا:\nhttps://almsharbash.github.io/rimail/")
                }
                ctxS.startActivity(Intent.createChooser(i, "مشاركة Rimail").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            })
            SettingRow("تطبيقات Rimail", "اكتشف تطبيقاتنا الأخرى", onClick = { showApps = true })
            SettingRow("سياسة الخصوصية", null, onClick = { showPrivacy = true })
            SettingRow("حول Rimail", "النسخة والتواصل والمطوّر", onClick = { showAbout = true })
            SettingRow("المرسلون المحظورون", "${p?.blocked?.size ?: 0}", onClick = { showBlocked = true })
            HorizontalDivider()

            SectionTitle("التخزين")
            if (p != null) {
                val frac = if (p.quota > 0) (p.used.toFloat() / p.quota.toFloat()).coerceIn(0f, 1f) else 0f
                LinearProgressIndicator(progress = { frac }, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
                Text("استخدمت ${fmtSize(p.used)} من ${fmtSize(p.quota)}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            HorizontalDivider(Modifier.padding(top = 8.dp))

            SectionTitle("الحساب والأمان")
            SettingRow("قفل التطبيق برمز PIN", if (vm.pinOn) "مفعّل — يُطلب الرمز بعد 30 ثانية في الخلفية" else "غير مفعّل", onClick = { showPin = true }) {
                Switch(checked = vm.pinOn, onCheckedChange = { showPin = true })
            }
            SettingRow("حساب Google المرتبط", if (!p?.google.isNullOrBlank()) (p?.google ?: "") + " — اضغط لفك الربط" else "غير مرتبط — اربطه لاستعادة كلمة المرور بسهولة", onClick = {
                if (!p?.google.isNullOrBlank()) vm.unlinkGoogle()
                else scopeS.launch {
                    val (tok, err) = GoogleAuth.idToken(ctxS)
                    if (tok != null) vm.onGoogleToken(tok, 2) else if (err.isNotEmpty()) vm.message = err
                }
            })
            SettingRow("تغيير كلمة المرور", "تُنهي الجلسات على الأجهزة الأخرى", onClick = { showPw = true })
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = { vm.logout() }, Modifier.fillMaxWidth()) { Text("تسجيل الخروج") }
            TextButton(onClick = { confirmDelete = true }, Modifier.fillMaxWidth()) { Text("حذف الحساب نهائياً", color = MaterialTheme.colorScheme.error) }
            Text("Rimail 0.8.0", Modifier.fillMaxWidth(), textAlign = TextAlign.Center, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (showLabels) ManageLabelsDialog(vm) { showLabels = false }
    if (showFilters) FiltersDialog(vm) { showFilters = false }
    if (showTpls) TemplatesDialog(vm) { showTpls = false }
    if (showPin) PinDialog(vm) { showPin = false }
    if (showVac) VacationDialog(vm) { showVac = false }
    if (showPw) PasswordDialog(vm) { showPw = false }
    if (showBlocked) {
        AlertDialog(
            onDismissRequest = { showBlocked = false },
            title = { Text("المرسلون المحظورون") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    val list = p?.blocked ?: emptyList()
                    if (list.isEmpty()) Text("لا أحد محظور.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    list.forEach { h ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text(vm.fullAddr(h), Modifier.weight(1f))
                            TextButton(onClick = { vm.unblock(h) }) { Text("إلغاء الحظر") }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showBlocked = false }) { Text("تم") } }
        )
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

@Composable
fun VacationDialog(vm: MailVm, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val cur = vm.profile?.vacation
    var on by remember { mutableStateOf(cur?.on ?: false) }
    var subject by remember { mutableStateOf(cur?.subject ?: "") }
    var body by remember { mutableStateOf(cur?.body ?: "") }
    var until by remember { mutableStateOf(cur?.until ?: 0L) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("الرد التلقائي") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("تفعيل الرد التلقائي", Modifier.weight(1f))
                    Switch(checked = on, onCheckedChange = { on = it })
                }
                OutlinedTextField(subject, { subject = it.take(200) }, singleLine = true, label = { Text("الموضوع") })
                OutlinedTextField(body, { body = it.take(1000) }, label = { Text("نص الرد") }, minLines = 3)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (until > 0) "ينتهي " + fmtTime(until) else "بدون تاريخ انتهاء", Modifier.weight(1f), fontSize = 14.sp)
                    TextButton(onClick = { pickDateTime(ctx) { until = it } }) { Text("تحديد") }
                    if (until > 0) TextButton(onClick = { until = 0L }) { Text("مسح") }
                }
                Text("يُرسل الرد مرة واحدة لكل مرسل كل 4 أيام.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { TextButton(onClick = { vm.saveVacation(Vacation(on, subject, body, until)); onDismiss() }) { Text("حفظ") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
fun PasswordDialog(vm: MailVm, onDismiss: () -> Unit) {
    var old by remember { mutableStateOf("") }
    var n1 by remember { mutableStateOf("") }
    var n2 by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }
    val pwv = PasswordVisualTransformation()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تغيير كلمة المرور") },
        text = {
            Column(verticalArrangement = spacedBy(8.dp)) {
                OutlinedTextField(old, { old = it }, singleLine = true, visualTransformation = pwv, label = { Text("الحالية") })
                OutlinedTextField(n1, { n1 = it }, singleLine = true, visualTransformation = pwv, label = { Text("الجديدة (8 أحرف فأكثر)") })
                OutlinedTextField(n2, { n2 = it }, singleLine = true, visualTransformation = pwv, label = { Text("أعد كتابة الجديدة") })
                err?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (n1 != n2) err = "الكلمتان غير متطابقتين"
                else if (n1.length < 8) err = "8 أحرف على الأقل"
                else vm.changePassword(old, n1) { onDismiss() }
            }) { Text("تغيير") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

// ---------- الملف الشخصي ----------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(vm: MailVm, onPickAvatar: () -> Unit) {
    val p = vm.profile
    var name by remember(p?.name) { mutableStateOf(p?.name ?: vm.session?.name ?: "") }
    var about by remember(p?.about) { mutableStateOf(p?.about ?: "") }
    var sig by remember(p?.signature) { mutableStateOf(p?.signature ?: "") }
    var rec by remember(p?.recovery) { mutableStateOf(p?.recovery ?: "") }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(title = { Text("الملف الشخصي") },
                navigationIcon = { IconButton(onClick = { vm.screen = Screen.Settings }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "رجوع") } },
                actions = { TextButton(onClick = { vm.saveProfile(name, about, sig, rec) }) { Text("حفظ") } })
        }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = spacedBy(12.dp)) {
            Box(Modifier.clickable { onPickAvatar() }) {
                UserAvatar(vm, vm.session?.handle ?: "", name.ifBlank { vm.session?.name ?: "?" }, 112)
                Box(Modifier.align(Alignment.BottomEnd).size(36.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.CameraAlt, "تغيير الصورة", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(20.dp))
                }
            }
            Row(horizontalArrangement = spacedBy(8.dp)) {
                TextButton(onClick = onPickAvatar) { Text("تغيير الصورة") }
                if (p?.hasAvatar == true) TextButton(onClick = { vm.removeAvatar() }) { Text("إزالة الصورة", color = MaterialTheme.colorScheme.error) }
            }
            Text(vm.session?.address ?: "", color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (p != null && p.created > 0) Text("عضو منذ " + SimpleDateFormat("d MMMM yyyy", Locale("ar")).format(Date(p.created * 1000)), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(name, { name = it.take(60) }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("الاسم الظاهر") })
            OutlinedTextField(about, { about = it.take(200) }, Modifier.fillMaxWidth(), label = { Text("نبذة عنك") }, minLines = 2,
                supportingText = { Text("${about.length}/200") })
            OutlinedTextField(rec, { rec = it.take(100) }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("بريد الاستعادة (اختياري)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
            OutlinedTextField(sig, { sig = it.take(500) }, Modifier.fillMaxWidth(), label = { Text("التوقيع (يُضاف إلى رسائلك)") }, minLines = 3,
                supportingText = { Text("${sig.length}/500") })
            Button(onClick = { vm.saveProfile(name, about, sig, rec) }, Modifier.fillMaxWidth().height(48.dp)) { Text("حفظ التغييرات") }
        }
    }
}


// ---------- المرشّحات ----------
private val FILTER_ACTIONS = listOf("archive" to "أرشفة", "trash" to "حذف", "spam" to "غير مرغوب", "read" to "تعليم كمقروءة", "star" to "نجمة", "label" to "تصنيف")

@Composable
fun FiltersDialog(vm: MailVm, onDismiss: () -> Unit) {
    var adding by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("المرشّحات التلقائية") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("تُطبّق على الرسائل الواردة الجديدة فقط.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (vm.filters.isEmpty()) Text("لا توجد مرشّحات.", Modifier.padding(top = 8.dp))
                vm.filters.forEach { f ->
                    val cond = listOfNotNull(if (f.from.isNotBlank()) "من ${f.from}" else null, if (f.word.isNotBlank()) "تحوي «${f.word}»" else null).joinToString(" و ")
                    val act = (FILTER_ACTIONS.firstOrNull { it.first == f.action }?.second ?: f.action) +
                        (if (f.action == "label") " (" + (vm.labels.firstOrNull { it.id == f.label }?.name ?: "؟") + ")" else "")
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { Text("إذا $cond", fontSize = 14.sp); Text("← $act", fontSize = 13.sp, color = MaterialTheme.colorScheme.primary) }
                        IconButton(onClick = { vm.deleteFilter(f.id) }) { Icon(Icons.Outlined.Delete, "حذف") }
                    }
                    HorizontalDivider()
                }
                TextButton(onClick = { adding = true }) { Icon(Icons.Filled.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("مرشّح جديد") }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("تم") } }
    )
    if (adding) {
        var from by remember { mutableStateOf("") }
        var word by remember { mutableStateOf("") }
        var action by remember { mutableStateOf("archive") }
        var label by remember { mutableStateOf(0L) }
        AlertDialog(
            onDismissRequest = { adding = false },
            title = { Text("مرشّح جديد") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = spacedBy(8.dp)) {
                    OutlinedTextField(from, { from = it }, singleLine = true, label = { Text("من مرسل (اختياري)") }, placeholder = { Text("username") })
                    OutlinedTextField(word, { word = it }, singleLine = true, label = { Text("تحوي كلمة (اختياري)") })
                    Text("الإجراء", fontWeight = FontWeight.Bold)
                    FILTER_ACTIONS.chunked(3).forEach { row ->
                        Row(horizontalArrangement = spacedBy(6.dp)) {
                            row.forEach { (k, t) -> FilterChip(selected = action == k, onClick = { action = k }, label = { Text(t, fontSize = 12.sp) }) }
                        }
                    }
                    if (action == "label") {
                        if (vm.labels.isEmpty()) Text("أنشئ تصنيفاً أولاً من القائمة الجانبية.", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                        vm.labels.forEach { l ->
                            Row(Modifier.fillMaxWidth().clickable { label = l.id }, verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = label == l.id, onCheckedChange = { label = l.id })
                                Text(l.name)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { vm.addFilter(from.trim(), word.trim(), action, label); adding = false }) { Text("إضافة") } },
            dismissButton = { TextButton(onClick = { adding = false }) { Text("إلغاء") } }
        )
    }
}

// ---------- جهات الاتصال ----------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactsScreen(vm: MailVm) {
    var adding by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { vm.loadContacts() }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(title = { Text("جهات الاتصال") },
                navigationIcon = { IconButton(onClick = { vm.screen = Screen.Mail }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "رجوع") } },
                actions = { IconButton(onClick = { adding = true }) { Icon(Icons.Filled.Add, "إضافة") } })
        }
    ) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize()) {
            if (vm.contacts.isEmpty() && vm.suggested.isEmpty()) item {
                Text("لا توجد جهات اتصال بعد. اضغط + لإضافة شخص.", Modifier.padding(24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            items(vm.contacts, key = { "c" + it.handle }) { c ->
                Row(Modifier.fillMaxWidth().clickable { vm.composeTo(c.address) }.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    UserAvatar(vm, c.handle, c.name)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) { Text(c.name, fontWeight = FontWeight.Bold); Text(c.address, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    IconButton(onClick = { vm.saveContact(c.handle, c.name, !c.fav) }) {
                        Icon(if (c.fav) Icons.Filled.Star else Icons.Outlined.StarBorder, "مفضّل", tint = if (c.fav) Color(0xFFF4B400) else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { vm.deleteContact(c.handle) }) { Icon(Icons.Outlined.Delete, "حذف") }
                }
            }
            if (vm.suggested.isNotEmpty()) {
                item { Text("مقترحة من مراسلاتك", Modifier.padding(16.dp, 16.dp, 16.dp, 4.dp), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 14.sp) }
                items(vm.suggested, key = { "s" + it.handle }) { c ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        UserAvatar(vm, c.handle, c.name)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) { Text(c.name.ifBlank { c.handle }); Text(c.address, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        TextButton(onClick = { vm.saveContact(c.handle, c.name, false, "أُضيفت جهة الاتصال") }) { Text("إضافة") }
                    }
                }
            }
        }
    }
    if (adding) {
        var h by remember { mutableStateOf("") }
        var n by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { adding = false },
            title = { Text("إضافة جهة اتصال") },
            text = {
                Column(verticalArrangement = spacedBy(8.dp)) {
                    OutlinedTextField(h, { h = it }, singleLine = true, label = { Text("اسم المستخدم أو العنوان") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
                    OutlinedTextField(n, { n = it }, singleLine = true, label = { Text("الاسم (اختياري)") })
                }
            },
            confirmButton = { TextButton(onClick = { vm.saveContact(h.trim().lowercase().substringBefore('@'), n.trim(), false, "أُضيفت جهة الاتصال"); adding = false }) { Text("إضافة") } },
            dismissButton = { TextButton(onClick = { adding = false }) { Text("إلغاء") } }
        )
    }
}


// ---------- الحسابات ----------
@Composable
fun AccountSwitcher(vm: MailVm, closeDrawer: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    val cur = vm.session
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().clickable { open = !open }.padding(horizontal = 28.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            UserAvatar(vm, cur?.handle ?: "", cur?.name ?: "?", 36)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(cur?.name ?: "", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(cur?.address ?: "", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(if (open) "▲" else "▼", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (open) {
            vm.accounts.filter { it.handle != cur?.handle }.forEach { a ->
                Row(Modifier.fillMaxWidth().clickable { closeDrawer(); vm.switchTo(a) }.padding(horizontal = 28.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Avatar(a.name.ifBlank { a.handle }, 32)
                    Spacer(Modifier.width(12.dp))
                    Column { Text(a.name, maxLines = 1); Text(a.address, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
            Row(Modifier.fillMaxWidth().clickable { closeDrawer(); vm.startAddAccount() }.padding(horizontal = 28.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Add, null, Modifier.size(24.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(12.dp))
                Text("إضافة حساب آخر", color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

// ---------- القفل ----------
@Composable
fun LockScreen(vm: MailVm) {
    var pin by remember { mutableStateOf("") }
    var err by remember { mutableStateOf(false) }
    var confirmForgot by remember { mutableStateOf(false) }
    Scaffold { pad ->
        Column(Modifier.padding(pad).fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(Icons.Outlined.MailOutline, null, Modifier.size(56.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(12.dp))
            Text("Rimail مقفل", fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(pin, { pin = it.filter { c -> c.isDigit() }.take(12); err = false }, singleLine = true, label = { Text("الرمز") },
                visualTransformation = PasswordVisualTransformation(), isError = err,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { if (!vm.unlock(pin)) { err = true; pin = "" } }))
            if (err) Text("الرمز غير صحيح", color = MaterialTheme.colorScheme.error)
            Spacer(Modifier.height(12.dp))
            Button(onClick = { if (!vm.unlock(pin)) { err = true; pin = "" } }, Modifier.fillMaxWidth().height(48.dp)) { Text("فتح") }
            TextButton(onClick = { confirmForgot = true }) { Text("نسيت الرمز؟", color = MaterialTheme.colorScheme.error) }
        }
    }
    if (confirmForgot) AlertDialog(
        onDismissRequest = { confirmForgot = false },
        title = { Text("نسيت الرمز") },
        text = { Text("الحل الوحيد هو تسجيل الخروج من كل الحسابات على هذا الجهاز ثم الدخول من جديد. رسائلك محفوظة في الخادم ولن تضيع.") },
        confirmButton = { TextButton(onClick = { confirmForgot = false; vm.forgotPin() }) { Text("تسجيل الخروج", color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = { confirmForgot = false }) { Text("إلغاء") } }
    )
}

@Composable
fun PinDialog(vm: MailVm, onDismiss: () -> Unit) {
    var p1 by remember { mutableStateOf("") }
    var p2 by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }
    if (vm.pinOn) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("قفل التطبيق") },
            text = { Text("هل تريد إلغاء القفل؟") },
            confirmButton = { TextButton(onClick = { vm.disablePin(); onDismiss() }) { Text("إلغاء القفل", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = onDismiss) { Text("إبقاء") } }
        )
    } else {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("تفعيل قفل التطبيق") },
            text = {
                Column(verticalArrangement = spacedBy(8.dp)) {
                    Text("اختر رمزاً من 4 أرقام أو أكثر. سيُطلب بعد 30 ثانية من مغادرة التطبيق، وتُخفى معاينته في قائمة التطبيقات الأخيرة.", fontSize = 13.sp)
                    val kb = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                    OutlinedTextField(p1, { p1 = it.filter { c -> c.isDigit() }.take(12) }, singleLine = true, label = { Text("الرمز") }, visualTransformation = PasswordVisualTransformation(), keyboardOptions = kb)
                    OutlinedTextField(p2, { p2 = it.filter { c -> c.isDigit() }.take(12) }, singleLine = true, label = { Text("أعد كتابة الرمز") }, visualTransformation = PasswordVisualTransformation(), keyboardOptions = kb)
                    err?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (p1.length < 4) err = "4 أرقام على الأقل" else if (p1 != p2) err = "الرمزان غير متطابقين" else { vm.enablePin(p1); onDismiss() }
                }) { Text("تفعيل") }
            },
            dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
        )
    }
}

// ---------- القوالب ----------
@Composable
fun TemplatesDialog(vm: MailVm, onDismiss: () -> Unit) {
    var t by remember { mutableStateOf("") }
    var b by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("قوالب الرسائل") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = spacedBy(6.dp)) {
                vm.templates.forEachIndexed { i, tp ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { Text(tp.first, fontWeight = FontWeight.Bold); Text(tp.second, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        IconButton(onClick = { vm.deleteTemplate(i) }) { Icon(Icons.Outlined.Delete, "حذف") }
                    }
                }
                HorizontalDivider()
                Text("قالب جديد", fontWeight = FontWeight.Bold)
                OutlinedTextField(t, { t = it.take(40) }, singleLine = true, label = { Text("الاسم") })
                OutlinedTextField(b, { b = it.take(5000) }, label = { Text("النص") }, minLines = 3)
                TextButton(onClick = { vm.addTemplate(t, b); if (t.isNotBlank() && b.isNotBlank()) { t = ""; b = "" } }) { Text("إضافة القالب") }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("تم") } }
    )
}
