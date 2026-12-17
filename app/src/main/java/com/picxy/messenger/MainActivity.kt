package com.picxy.messenger

import android.Manifest
import android.content.Intent
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.ContactsContract
import android.provider.Telephony
import android.telephony.SmsManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.picxy.messenger.ui.theme.PicxyColors
import com.picxy.messenger.ui.theme.PicxyMessengerTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SmsMsg(
    val address: String,
    val body: String,
    val date: Long,
    val outgoing: Boolean,
    val id: Long = 0L,
    val read: Boolean = true
)
data class Conversation(
    val address: String,
    val snippet: String,
    val date: Long,
    val count: Int,
    val unread: Int = 0
)

private fun hasPerm(context: Context, p: String) =
    ContextCompat.checkSelfPermission(context, p) == PackageManager.PERMISSION_GRANTED

private fun loadMessages(context: Context): List<SmsMsg> {
    val out = mutableListOf<SmsMsg>()
    val hidden = context.getSharedPreferences("messenger_state", Context.MODE_PRIVATE)
        .getStringSet("hidden", emptySet()) ?: emptySet()
    fun read(uri: android.net.Uri, outgoing: Boolean) {
        context.contentResolver.query(
            uri,
            arrayOf(Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE, Telephony.Sms._ID, Telephony.Sms.READ),
            null, null, "${Telephony.Sms.DATE} DESC"
        )?.use { c ->
            val a = c.getColumnIndex(Telephony.Sms.ADDRESS)
            val b = c.getColumnIndex(Telephony.Sms.BODY)
            val d = c.getColumnIndex(Telephony.Sms.DATE)
            val i = c.getColumnIndex(Telephony.Sms._ID)
            val r = c.getColumnIndex(Telephony.Sms.READ)
            while (c.moveToNext()) {
                val msgId = if (i >= 0) c.getLong(i) else 0L
                if (hidden.contains(msgId.toString())) continue
                out += SmsMsg(
                    address = c.getString(a) ?: "?",
                    body = c.getString(b) ?: "",
                    date = c.getLong(d),
                    outgoing = outgoing,
                    id = msgId,
                    read = if (r >= 0) c.getInt(r) == 1 else true
                )
            }
        }
    }
    read(Telephony.Sms.Inbox.CONTENT_URI, outgoing = false)
    read(Telephony.Sms.Sent.CONTENT_URI, outgoing = true)
    return out.sortedByDescending { it.date }
}

private fun contactName(context: Context, address: String): String? {
    val n = MessengerLogic.normalizeAddress(address)
    if (n.length < 4) return null
    context.contentResolver.query(
        ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
        arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME),
        "${ContactsContract.CommonDataKinds.Phone.NUMBER} LIKE ?",
        arrayOf("%$n"),
        null
    )?.use { c -> if (c.moveToFirst()) return c.getString(0) }
    return null
}

class MainActivity : ComponentActivity() {

    internal val pendingThread = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        pendingThread.value = intent.getStringExtra(EXTRA_THREAD_ADDR)
        val nm = getSystemService(android.app.NotificationManager::class.java)
        if (nm.getNotificationChannel(SmsReceiver.CHANNEL_ID) == null) {
            nm.createNotificationChannel(
                android.app.NotificationChannel(
                    SmsReceiver.CHANNEL_ID,
                    "Incoming messages",
                    android.app.NotificationManager.IMPORTANCE_HIGH
                )
            )
        }
        val mainActivity = this
        setContent {
            PicxyMessengerTheme {
                MessengerApp(activity = mainActivity)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingThread.value = intent.getStringExtra(EXTRA_THREAD_ADDR)
    }

    companion object {
        const val EXTRA_THREAD_ADDR = "thread_addr"
    }
}

@Composable
fun MessengerApp(activity: MainActivity) {
    val context = LocalContext.current
    var openAddr by remember { mutableStateOf(activity.intent?.getStringExtra(MainActivity.EXTRA_THREAD_ADDR)) }
    val pending = activity.pendingThread.value
    LaunchedEffect(pending) {
        if (pending != null) {
            openAddr = pending
            activity.pendingThread.value = null
        }
    }
    var showNew by remember { mutableStateOf(false) }
    var granted by remember {
        mutableStateOf(
            hasPerm(context, Manifest.permission.READ_SMS) &&
                hasPerm(context, Manifest.permission.SEND_SMS) &&
                hasPerm(context, Manifest.permission.READ_CONTACTS)
        )
    }
    fun corePerms(): Array<String> =
        if (Build.VERSION.SDK_INT >= 33) {
            arrayOf(
                Manifest.permission.READ_SMS,
                Manifest.permission.SEND_SMS,
                Manifest.permission.READ_CONTACTS,
                Manifest.permission.POST_NOTIFICATIONS
            )
        } else {
            arrayOf(
                Manifest.permission.READ_SMS,
                Manifest.permission.SEND_SMS,
                Manifest.permission.READ_CONTACTS,
                Manifest.permission.READ_PHONE_STATE
            )
        }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        granted = res[Manifest.permission.READ_SMS] == true &&
            res[Manifest.permission.SEND_SMS] == true &&
            res[Manifest.permission.READ_CONTACTS] == true
    }
    LaunchedEffect(Unit) {
        if (!granted) {
            permLauncher.launch(corePerms())
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(PicxyColors.PureBlack)) {
        if (!granted) {
            Column(
                modifier = Modifier.fillMaxSize().statusBarsPadding().padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("PICXY MESSENGER", style = MaterialTheme.typography.labelMedium, color = PicxyColors.TextSecondary)
                Spacer(modifier = Modifier.height(10.dp))
                Text("SMS Access", style = MaterialTheme.typography.headlineMedium, color = PicxyColors.PureWhite)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Allow SMS & contacts access to read conversations and send messages.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PicxyColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(18.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(PicxyColors.PureWhite)
                        .clickable {
                            permLauncher.launch(corePerms())
                        }
                        .padding(horizontal = 26.dp, vertical = 12.dp)
                ) {
                    Text("Allow Access", color = PicxyColors.PureBlack, style = MaterialTheme.typography.labelLarge)
                }
            }
            return@Box
        }

        when {
            showNew -> NewMessage(
                onBack = { showNew = false },
                onSent = {
                    showNew = false
                    Toast.makeText(context, "Message sent", Toast.LENGTH_SHORT).show()
                }
            )
            openAddr != null -> ThreadView(
                address = openAddr!!,
                onBack = { openAddr = null },
                onSent = { Toast.makeText(context, "Message sent", Toast.LENGTH_SHORT).show() }
            )
            else -> ConversationList(
                onOpen = { openAddr = it },
                onNew = { showNew = true }
            )
        }
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun ConversationList(onOpen: (String) -> Unit, onNew: () -> Unit) {
    val context = LocalContext.current
    var messages by remember { mutableStateOf<List<SmsMsg>>(emptyList()) }
    var version by remember { mutableStateOf(0) }
    val prefs = remember { context.getSharedPreferences("messenger_state", Context.MODE_PRIVATE) }
    var confirmDelete by remember { mutableStateOf<Conversation?>(null) }

    fun refresh() {
        messages = loadMessages(context)
    }

    LaunchedEffect(version) { refresh() }
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) { refresh() }

    val lastSeen = remember(prefs, version) { loadLastSeen(prefs) }
    val conversations = remember(messages, lastSeen) { MessengerLogic.groupConversations(messages, lastSeen) }

    fun doDelete(conv: Conversation) {
        val ids = messages
            .filter { MessengerLogic.belongsToThread(it.address, conv.address) }
            .map { it.id }
            .filter { it > 0 }
        val hidden = (prefs.getStringSet("hidden", emptySet()) ?: emptySet()).toMutableSet()
        for (id in ids) {
            try {
                context.contentResolver.delete(
                    android.net.Uri.parse("content://sms"),
                    "_id=?",
                    arrayOf(id.toString())
                )
            } catch (_: Exception) {
                hidden.add(id.toString())
            }
        }
        prefs.edit().putStringSet("hidden", hidden).apply()
        refresh()
    }

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("PICXY MESSENGER", style = MaterialTheme.typography.labelMedium, color = PicxyColors.TextSecondary)
                Text("Conversations", style = MaterialTheme.typography.headlineMedium, color = PicxyColors.PureWhite)
            }
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(PicxyColors.SurfaceElevated)
                    .clickable { onNew() },
                contentAlignment = Alignment.Center
            ) {
                Text("+", style = MaterialTheme.typography.titleLarge, color = PicxyColors.PureWhite)
            }
        }

        if (conversations.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No conversations", color = PicxyColors.TextMuted, style = MaterialTheme.typography.bodyLarge)
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(conversations, key = { MessengerLogic.normalizeAddress(it.address) }) { conv ->
                    val name = remember(conv.address) { contactName(context, conv.address) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = { onOpen(conv.address) },
                                onLongClick = { confirmDelete = conv }
                            )
                            .padding(horizontal = 24.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(44.dp).clip(CircleShape).background(PicxyColors.SurfaceElevated),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                (name ?: conv.address).firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                                style = MaterialTheme.typography.titleMedium,
                                color = PicxyColors.PureWhite
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    name ?: conv.address,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PicxyColors.PureWhite,
                                    maxLines = 1,
                                    modifier = Modifier.weight(1f)
                                )
                                val time = remember(conv.date) {
                                    SimpleDateFormat("HH:mm", Locale.US).format(Date(conv.date))
                                }
                                Text(time, style = MaterialTheme.typography.labelSmall, color = PicxyColors.TextMuted)
                                if (conv.unread > 0) {
                                    Box(
                                        modifier = Modifier
                                            .padding(start = 6.dp)
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(PicxyColors.PureWhite),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            conv.unread.coerceAtMost(9).toString(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PicxyColors.PureBlack
                                        )
                                    }
                                }
                            }
                            Text(
                                conv.snippet,
                                style = MaterialTheme.typography.bodyMedium,
                                color = PicxyColors.TextSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        confirmDelete?.let { conv ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(androidx.compose.ui.graphics.Color(0x99000000))
                    .clickable { confirmDelete = null },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .padding(horizontal = 32.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(PicxyColors.SurfaceDark)
                        .padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Delete conversation?", style = MaterialTheme.typography.titleMedium, color = PicxyColors.PureWhite)
                    Text(
                        "Removes every message in this thread from your inbox.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PicxyColors.TextSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(PicxyColors.PureWhite)
                                .clickable {
                                    doDelete(conv)
                                    confirmDelete = null
                                }
                                .padding(horizontal = 16.dp, vertical = 9.dp)
                        ) {
                            Text("Delete", style = MaterialTheme.typography.labelMedium, color = PicxyColors.PureBlack)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(PicxyColors.SurfaceElevated)
                                .clickable { confirmDelete = null }
                                .padding(horizontal = 16.dp, vertical = 9.dp)
                        ) {
                            Text("Cancel", style = MaterialTheme.typography.labelMedium, color = PicxyColors.TextSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThreadView(address: String, onBack: () -> Unit, onSent: () -> Unit) {
    val context = LocalContext.current
    var stored by remember { mutableStateOf<List<SmsMsg>>(emptyList()) }
    var pending by remember { mutableStateOf<List<SmsMsg>>(emptyList()) }
    var draft by remember { mutableStateOf("") }

    val prefs = remember { context.getSharedPreferences("messenger_state", Context.MODE_PRIVATE) }
    var simId by remember { mutableStateOf<Int?>(null) }
    var sims by remember { mutableStateOf<List<Pair<Int, String>>>(emptyList()) }

    LaunchedEffect(address) {
        stored = withContext(Dispatchers.IO) {
            if (hasPerm(context, Manifest.permission.READ_SMS)) {
                loadMessages(context).filter { MessengerLogic.belongsToThread(it.address, address) }
            } else emptyList()
        }
        markSeen(prefs, address)
        if (hasPerm(context, Manifest.permission.READ_PHONE_STATE)) {
            runCatching {
                val sm = context.getSystemService(android.telephony.SubscriptionManager::class.java)
                val list = sm.activeSubscriptionInfoList ?: emptyList()
                sims = list.map { it.subscriptionId to (it.carrierName?.toString() ?: "SIM") }
                if (list.size > 1 && simId == null) simId = list[0].subscriptionId
            }
        }
    }

    val name = remember(address) { contactName(context, address) }
    val thread = remember(stored, pending) {
        (stored + pending).sortedBy { it.date }
    }

    fun send() {
        val text = draft.trim()
        if (text.isEmpty()) return
        runCatching {
            val sms = if (simId != null) {
                android.telephony.SmsManager.getSmsManagerForSubscriptionId(simId!!)
            } else {
                SmsManager.getDefault()
            }
            val parts = sms.divideMessage(text)
            if (parts.size > 1) {
                sms.sendMultipartTextMessage(address, null, parts, null, null)
            } else {
                sms.sendTextMessage(address, null, text, null, null)
            }
        }.onSuccess {
            pending = pending + SmsMsg(address, text, System.currentTimeMillis(), true)
            draft = ""
            onSent()
        }.onFailure {
            Toast.makeText(context, "Send failed: ${it.message}", Toast.LENGTH_SHORT).show()
        }
    }

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier.size(38.dp).clip(CircleShape).background(PicxyColors.SurfaceElevated)
                    .clickable { onBack() },
                contentAlignment = Alignment.Center
            ) {
                Text("‹", style = MaterialTheme.typography.titleLarge, color = PicxyColors.PureWhite)
            }
            Column {
                Text(name ?: address, style = MaterialTheme.typography.titleMedium, color = PicxyColors.PureWhite, maxLines = 1)
                Text("SMS", style = MaterialTheme.typography.labelSmall, color = PicxyColors.TextSecondary)
            }
        }

        if (sims.size > 1) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                sims.forEach { (subId, label) ->
                    val active = simId == subId
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) PicxyColors.PureWhite else PicxyColors.SurfaceElevated)
                            .clickable { simId = subId }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) PicxyColors.PureBlack else PicxyColors.TextSecondary
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(thread) { msg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.outgoing) Arrangement.End else Arrangement.Start
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.82f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (msg.outgoing) PicxyColors.PureWhite else PicxyColors.SurfaceElevated)
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            msg.body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (msg.outgoing) PicxyColors.PureBlack else PicxyColors.PureWhite
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text("Message…", color = PicxyColors.TextMuted) },
                maxLines = 3,
                modifier = Modifier.weight(1f),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { send() }),
                colors = messengerFieldColors()
            )
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(PicxyColors.PureWhite)
                    .clickable { send() },
                contentAlignment = Alignment.Center
            ) {
                Text("➤", color = PicxyColors.PureBlack, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun NewMessage(onBack: () -> Unit, onSent: () -> Unit) {
    val context = LocalContext.current
    var address by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier.size(38.dp).clip(CircleShape).background(PicxyColors.SurfaceElevated)
                    .clickable { onBack() },
                contentAlignment = Alignment.Center
            ) {
                Text("‹", style = MaterialTheme.typography.titleLarge, color = PicxyColors.PureWhite)
            }
            Text("New message", style = MaterialTheme.typography.titleMedium, color = PicxyColors.PureWhite)
        }

        Column(modifier = Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text("Phone number", color = PicxyColors.TextSecondary) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = messengerFieldColors()
            )
            OutlinedTextField(
                value = body,
                onValueChange = { body = it },
                label = { Text("Message", color = PicxyColors.TextSecondary) },
                minLines = 3,
                modifier = Modifier.fillMaxWidth(),
                colors = messengerFieldColors()
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(PicxyColors.PureWhite)
                    .clickable {
                        if (address.isNotBlank() && body.isNotBlank()) {
                            runCatching {
                                SmsManager.getDefault().sendTextMessage(address.trim(), null, body.trim(), null, null)
                            }.onSuccess { onSent() }
                        }
                    }
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Send SMS", color = PicxyColors.PureBlack, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun messengerFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = PicxyColors.PureWhite,
    unfocusedTextColor = PicxyColors.PureWhite,
    focusedBorderColor = PicxyColors.OffWhite,
    unfocusedBorderColor = PicxyColors.Hairline,
    cursorColor = PicxyColors.PureWhite,
    focusedLabelColor = PicxyColors.OffWhite,
    unfocusedLabelColor = PicxyColors.TextMuted,
    focusedContainerColor = PicxyColors.SurfaceDark,
    unfocusedContainerColor = PicxyColors.SurfaceDark
)

@Suppress("unused")
private val keepUri = Uri.EMPTY


private fun loadLastSeen(prefs: android.content.SharedPreferences): Map<String, Long> =
    (prefs.getStringSet("lastSeen", emptySet()) ?: emptySet()).mapNotNull { e ->
        val i = e.lastIndexOf('=')
        if (i > 0) e.substring(0, i) to (e.substring(i + 1).toLongOrNull() ?: 0L) else null
    }.toMap()

private fun markSeen(prefs: android.content.SharedPreferences, address: String) {
    val key = MessengerLogic.normalizeAddress(address)
    val at = System.currentTimeMillis()
    val set = (prefs.getStringSet("lastSeen", emptySet()) ?: emptySet())
        .filter { !it.startsWith("$key=") }
        .toMutableSet()
    set.add("$key=$at")
    prefs.edit().putStringSet("lastSeen", set).apply()
}
