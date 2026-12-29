package com.anurag.activestudent.ui.inbox

import android.text.format.DateUtils
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AssignmentInd
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.anurag.activestudent.ui.components.AvatarOrImage

/** "5m ago", "Yesterday", "12 Dec". */
fun relativeTime(millis: Long): String =
    if (millis <= 0) "" else if (System.currentTimeMillis() - millis < 60_000) "now" else DateUtils.getRelativeTimeSpanString(millis, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS, DateUtils.FORMAT_ABBREV_RELATIVE).toString()

/** Header icon with a red count badge (0 hides it). */
@Composable
fun BadgedIconButton(icon: ImageVector, label: String, count: Int, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        BadgedBox(badge = { if (count > 0) Badge { Text(if (count > 99) "99+" else "$count") } }) {
            Icon(icon, contentDescription = if (count > 0) "$label, $count unread" else label, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Full-screen sheet with a back arrow and title. */
@Composable
private fun FullScreen(title: String, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDismiss) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                    Text(title, style = MaterialTheme.typography.titleLarge)
                }
                content()
            }
        }
    }
}

@Composable
private fun Empty(icon: ImageVector, text: String) {
    Column(Modifier.fillMaxWidth().padding(top = 80.dp, start = 32.dp, end = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(40.dp))
        Spacer(Modifier.size(12.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** All conversations, newest first; unread ones in bold with a dot. */
@Composable
fun MessagesListDialog(chats: List<ChatSummary>, onOpen: (ChatSummary) -> Unit, onDismiss: () -> Unit) {
    FullScreen("Messages", onDismiss) {
        if (chats.isEmpty()) return@FullScreen Empty(Icons.Outlined.ChatBubbleOutline, "No conversations yet. A chat opens when a post author accepts an application.")
        LazyColumn {
            items(chats, key = { it.id }) { c ->
                ListItem(
                    headlineContent = { Text(c.otherName, fontWeight = if (c.unread) FontWeight.Bold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    supportingContent = {
                        Text(
                            (if (c.lastFromMe) "You: " else "") + c.lastMessage.ifBlank { "Say hi — ${c.postTitle}" },
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                            fontWeight = if (c.unread) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (c.unread) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    leadingContent = { AvatarOrImage(url = c.otherPhoto, name = c.otherName, modifier = Modifier.size(44.dp), isCircle = true) },
                    trailingContent = {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(relativeTime(c.lastAtMillis), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (c.unread) Badge(containerColor = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 6.dp))
                        }
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable { onOpen(c) }
                )
                HorizontalDivider(Modifier.padding(start = 76.dp))
            }
        }
    }
}

private fun iconFor(type: String) = when (type) {
    "follow" -> Icons.Outlined.PersonAdd
    "apply" -> Icons.Outlined.AssignmentInd
    "decision" -> Icons.Outlined.TaskAlt
    "order_ready" -> Icons.Outlined.Restaurant
    else -> Icons.Outlined.NotificationsNone
}

/** Notification inbox behind the bell; opening it marks everything read. */
@Composable
fun NotificationsDialog(items: List<AppNotification>, onOpened: () -> Unit, onDismiss: () -> Unit) {
    LaunchedEffect(Unit) { onOpened() }
    FullScreen("Notifications", onDismiss) {
        if (items.isEmpty()) return@FullScreen Empty(Icons.Outlined.NotificationsNone, "Nothing yet. New followers, applications and order updates show up here.")
        LazyColumn {
            items(items, key = { it.id }) { n ->
                ListItem(
                    headlineContent = { Text(n.title, fontWeight = if (n.read) FontWeight.Normal else FontWeight.Bold) },
                    supportingContent = { if (n.body.isNotBlank()) Text(n.body, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                    leadingContent = { Icon(iconFor(n.type), contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    trailingContent = { Text(relativeTime(n.createdAtMillis), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    colors = ListItemDefaults.colors(
                        containerColor = if (n.read) Color.Transparent else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                    )
                )
                HorizontalDivider(Modifier.padding(start = 56.dp))
            }
        }
    }
}
