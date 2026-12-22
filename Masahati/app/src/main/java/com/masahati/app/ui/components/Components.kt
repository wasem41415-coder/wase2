package com.masahati.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.masahati.app.data.local.NoteEntity
import com.masahati.app.ui.theme.MasahatiTheme
import com.masahati.app.ui.theme.statusColor

@Composable
fun cardShape(): RoundedCornerShape = RoundedCornerShape(MasahatiTheme.colors.corner.dp)

@Composable
fun smallShape(): RoundedCornerShape = RoundedCornerShape(MasahatiTheme.colors.cornerSm.dp)

@Composable
fun MasahatiCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val c = MasahatiTheme.colors
    val shape = cardShape()
    Card(
        modifier = modifier
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = c.surface),
        border = BorderStroke(1.dp, c.line),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Box(modifier = Modifier.padding(14.dp)) { content() }
    }
}

@Composable
fun Chip(
    text: String,
    color: Color = MasahatiTheme.colors.muted,
    bg: Color = MasahatiTheme.colors.surface2,
    onClick: (() -> Unit)? = null
) {
    val c = MasahatiTheme.colors
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(0.5.dp, c.line, RoundedCornerShape(50))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = color, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

@Composable
fun StatusChip(status: String) {
    val sc = statusColor(status)
    Chip(text = status, color = sc, bg = sc.copy(alpha = 0.13f))
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    val c = MasahatiTheme.colors
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(44.dp),
        shape = smallShape(),
        colors = ButtonDefaults.buttonColors(
            containerColor = c.primary, contentColor = c.onPrimary,
            disabledContainerColor = c.surface3, disabledContentColor = c.faint
        )
    ) {
        if (icon != null) { Icon(icon, null, Modifier.size(18.dp)); Spacer(Modifier.width(7.dp)) }
        Text(text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

@Composable
fun GhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    danger: Boolean = false
) {
    val c = MasahatiTheme.colors
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(44.dp),
        shape = smallShape(),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = if (danger) c.danger else c.text
        ),
        border = BorderStroke(1.dp, if (danger) c.danger.copy(alpha = 0.5f) else c.line)
    ) {
        if (icon != null) { Icon(icon, null, Modifier.size(18.dp)); Spacer(Modifier.width(7.dp)) }
        Text(text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

@Composable
fun EmptyState(icon: ImageVector, title: String, hint: String, action: @Composable (() -> Unit)? = null) {
    val c = MasahatiTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 36.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(c.primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) { Icon(icon, null, tint = c.primary, modifier = Modifier.size(30.dp)) }
        Spacer(Modifier.height(12.dp))
        Text(title, color = c.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(hint, color = c.muted, fontSize = 13.sp)
        if (action != null) { Spacer(Modifier.height(14.dp)); action() }
    }
}

@Composable
fun SectionTitle(title: String, count: Int? = null, action: @Composable (() -> Unit)? = null) {
    val c = MasahatiTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(title, color = c.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        if (count != null) {
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(c.primary.copy(alpha = 0.14f))
                    .padding(horizontal = 9.dp, vertical = 2.dp)
            ) { Text("$count", color = c.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
        }
        Spacer(Modifier.weight(1f))
        action?.invoke()
    }
}

/** Note card matching the reference: title, excerpt, meta chips, tags, footer counts. */
@Composable
fun NoteCard(
    note: NoteEntity,
    folderName: String?,
    folderColor: Color?,
    taskDone: Int,
    taskTotal: Int,
    attachmentCount: Int,
    linkCount: Int,
    onClick: () -> Unit,
    onMenu: (() -> Unit)? = null
) {
    val c = MasahatiTheme.colors
    val excerpt = plainText(note.content).take(150)
    MasahatiCard(onClick = onClick) {
        Column {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(
                        note.title.ifBlank { "ملاحظة بدون عنوان" },
                        color = c.text, fontSize = 15.5.sp, fontWeight = FontWeight.Bold,
                        maxLines = 2, overflow = TextOverflow.Ellipsis
                    )
                    if (excerpt.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            excerpt, color = c.muted, fontSize = 13.sp,
                            maxLines = 2, overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (onMenu != null) {
                    IconButton(onClick = onMenu, modifier = Modifier.size(34.dp)) {
                        Icon(
                            Icons.Filled.MoreVert,
                            "خيارات", tint = c.muted, modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StatusChip(note.status)
                if (note.category.isNotBlank()) Chip(note.category)
                if (folderName != null) Chip("▤ $folderName", color = folderColor ?: c.muted)
                if (note.reminderOn) Chip("⏰ تذكير", color = c.warn, bg = c.warn.copy(alpha = 0.13f))
            }
            val tags = note.tags.take(3)
            if (tags.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    tags.forEach { Chip("#$it", color = c.accent, bg = c.accent.copy(alpha = 0.11f)) }
                    if (note.tags.size > 3) Chip("+${note.tags.size - 3}")
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(relTime(note.updatedAt), color = c.faint, fontSize = 11.5.sp)
                Spacer(Modifier.weight(1f))
                if (taskTotal > 0) Text("☑ $taskDone/$taskTotal", color = c.muted, fontSize = 11.5.sp)
                if (attachmentCount > 0) {
                    Spacer(Modifier.width(10.dp))
                    Text("⎘ $attachmentCount", color = c.muted, fontSize = 11.5.sp)
                }
                if (linkCount > 0) {
                    Spacer(Modifier.width(10.dp))
                    Text("🔗 $linkCount", color = c.muted, fontSize = 11.5.sp)
                }
            }
        }
    }
}

/** Hero header used on the home screen (gradient + stats + quick actions). */
@Composable
fun HeroCard(
    notesCount: Int,
    foldersCount: Int,
    onNew: () -> Unit,
    onSearch: () -> Unit,
    onRandom: () -> Unit
) {
    val c = MasahatiTheme.colors
    Card(
        shape = cardShape(),
        colors = CardDefaults.cardColors(containerColor = c.surface),
        border = BorderStroke(1.dp, c.line2),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(c.primary.copy(alpha = 0.16f), c.accent.copy(alpha = 0.10f), c.surface)
                    )
                )
                .padding(18.dp)
        ) {
            Column {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Chip("دفتر الأفكار والملاحظات", color = c.primary, bg = c.primary.copy(alpha = 0.14f))
                    Chip("تطبيق أندرويد أصلي", color = c.muted)
                }
                Spacer(Modifier.height(10.dp))
                Text("مساحة عملك الشخصية", color = c.text, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(
                    "مساحة لتنظيم الأفكار والملاحظات. أنشئ ملاحظاتك، رتّبها، وأضف إليها ما تحتاجه من تفاصيل ومرفقات.",
                    color = c.muted, fontSize = 13.sp
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(smallShape())
                            .background(c.surface2)
                            .border(1.dp, c.line, smallShape())
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$notesCount", color = c.primary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text("ملاحظة محفوظة", color = c.muted, fontSize = 11.sp)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(smallShape())
                            .background(c.surface2)
                            .border(1.dp, c.line, smallShape())
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$foldersCount", color = c.primary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text("مجلد", color = c.muted, fontSize = 11.sp)
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryButton("＋ إضافة ملاحظة", onNew, Modifier.weight(1f))
                    GhostButton("⌕ بحث", onSearch)
                    GhostButton("✦ عشوائية", onRandom)
                }
            }
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    body: String,
    confirmText: String = "تأكيد",
    danger: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val c = MasahatiTheme.colors
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, color = c.text, fontWeight = FontWeight.Bold) },
        text = { Text(body, color = c.muted, fontSize = 13.5.sp) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmText, color = if (danger) c.danger else c.primary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء", color = c.muted) }
        },
        containerColor = c.surface,
        shape = cardShape()
    )
}
