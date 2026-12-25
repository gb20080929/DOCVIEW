package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.DocumentCategory
import com.example.ui.icons.IosIcons
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.VaultGold
import com.example.ui.theme.VaultGoldDark

fun categoryIcon(category: DocumentCategory): ImageVector = when (category) {
    DocumentCategory.PDF -> IosIcons.DocPdf
    DocumentCategory.WORD -> IosIcons.DocText
    DocumentCategory.PRESENTATION -> IosIcons.Slideshow
    DocumentCategory.SPREADSHEET -> IosIcons.TableCells
    DocumentCategory.MARKDOWN -> IosIcons.Notes
    DocumentCategory.HTML -> IosIcons.Code
    DocumentCategory.CODE -> IosIcons.Code
    DocumentCategory.TEXT -> IosIcons.DocText
    DocumentCategory.EPUB -> IosIcons.BookClosed
    DocumentCategory.ARCHIVE -> IosIcons.ArchiveBox
    DocumentCategory.IMAGE -> IosIcons.Photo
    DocumentCategory.OTHER -> IosIcons.DocText
}

@Composable
fun FormatIconTile(
    category: DocumentCategory,
    extension: String,
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
    isEncrypted: Boolean = false,
) {
    val dark = LocalIsDarkTheme.current
    val shape = RoundedCornerShape(size * 0.30f)
    val bgBrush = Brush.verticalGradient(
        listOf(
            category.badgeColor.copy(alpha = if (dark) 0.28f else 0.16f),
            category.badgeColor.copy(alpha = if (dark) 0.16f else 0.08f),
        )
    )
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(shape)
                .background(bgBrush)
                .border(
                    width = 1.dp,
                    color = category.badgeColor.copy(alpha = if (dark) 0.42f else 0.24f),
                    shape = shape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = categoryIcon(category),
                contentDescription = "${category.label} file",
                tint = category.badgeColor,
                modifier = Modifier.size(size * 0.50f),
            )
        }
        if (isEncrypted) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(if (dark) VaultGoldDark else VaultGold)
                    .border(1.5.dp, Color.White.copy(alpha = 0.9f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = IosIcons.LockFill,
                    contentDescription = "Password protected",
                    tint = Color.White,
                    modifier = Modifier.size(10.dp),
                )
            }
        }
    }
}

@Composable
fun ExtensionPill(
    extension: String,
    category: DocumentCategory,
    modifier: Modifier = Modifier,
) {
    val dark = LocalIsDarkTheme.current
    val label = extension.uppercase().ifBlank { category.label.uppercase() }.take(5)
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(category.badgeColor.copy(alpha = if (dark) 0.22f else 0.12f))
            .border(
                width = 0.75.dp,
                color = category.badgeColor.copy(alpha = if (dark) 0.40f else 0.22f),
                shape = CircleShape,
            )
            .padding(horizontal = 7.dp, vertical = 2.dp),
    ) {
        Text(
            text = label,
            fontFamily = JetBrainsMono,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.labelSmall,
            color = category.badgeColor,
        )
    }
}

@Composable
fun LockedBadge(
    label: String = "Locked",
    modifier: Modifier = Modifier,
) {
    val dark = LocalIsDarkTheme.current
    val accent = if (dark) VaultGoldDark else VaultGold
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(accent.copy(alpha = if (dark) 0.22f else 0.14f))
            .border(0.75.dp, accent.copy(alpha = 0.35f), CircleShape)
            .padding(horizontal = 7.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(
            imageVector = IosIcons.LockFill,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(10.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = accent,
        )
    }
}

fun formatRelativeTime(timestamp: Long): String {
    val diff = System.currentTimeMillis() - timestamp
    val minutes = diff / 60_000L
    val hours = diff / 3_600_000L
    val days = diff / 86_400_000L
    return when {
        minutes < 1 -> "Just now"
        minutes < 60 -> "${minutes}m ago"
        hours < 24 -> "${hours}h ago"
        days == 1L -> "Yesterday"
        days < 7 -> "${days}d ago"
        else -> {
            val sdf = java.text.SimpleDateFormat("MMM d", java.util.Locale.getDefault())
            sdf.format(java.util.Date(timestamp))
        }
    }
}

fun parseColorSafe(hex: String?): Color? {
    if (hex.isNullOrBlank()) return null
    return runCatching {
        val clean = hex.trim().removePrefix("#")
        val value = clean.toLong(16)
        when (clean.length) {
            6 -> Color(0xFF000000 or value)
            8 -> Color(value)
            else -> null
        }
    }.getOrNull()
}
