package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.RecentDocumentEntity
import com.example.data.model.DocumentCategory
import com.example.ui.LibraryFilter
import com.example.ui.components.ExtensionPill
import com.example.ui.components.FormatIconTile
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.LockedBadge
import com.example.ui.components.OfflineGlassBadge
import com.example.ui.components.formatRelativeTime
import com.example.ui.formatBytes
import com.example.ui.icons.IosIcons
import com.example.ui.theme.LocalIsDarkTheme

@Composable
fun LibraryScreen(
    recents: List<RecentDocumentEntity>,
    totalCount: Int,
    lockedCount: Int,
    searchQuery: String,
    selectedFilter: LibraryFilter,
    onSearchChange: (String) -> Unit,
    onFilterSelect: (LibraryFilter) -> Unit,
    onPickDocument: () -> Unit,
    onOpenRecent: (RecentDocumentEntity) -> Unit,
    onToggleStar: (RecentDocumentEntity) -> Unit,
    onRemoveRecent: (RecentDocumentEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dark = LocalIsDarkTheme.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
    ) {
        // Luminous Glass Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 18.dp, bottom = 10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        OfflineGlassBadge()
                    }
                    Text(
                        text = stringResource(R.string.library_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (totalCount > 0) {
                    LiquidGlassSurface(
                        shape = CircleShape,
                        elevation = 3.dp,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "$totalCount",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (lockedCount > 0) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Icon(
                                        imageVector = IosIcons.LockFill,
                                        contentDescription = "Protected files",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(11.dp),
                                    )
                                    Text(
                                        text = "$lockedCount",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Liquid Glass capsule search bar
            if (totalCount > 0) {
                Spacer(Modifier.height(14.dp))
                LiquidGlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = CircleShape,
                    elevation = 4.dp,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = IosIcons.MagnifyingGlass,
                            contentDescription = stringResource(R.string.action_search),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.library_search_hint),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = onSearchChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("library_search_input"),
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchChange("") },
                                modifier = Modifier.testTag("clear_search_button"),
                            ) {
                                Icon(
                                    imageVector = IosIcons.XMark,
                                    contentDescription = stringResource(R.string.action_clear),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Translucent floating filter capsules
        AnimatedVisibility(visible = totalCount > 0) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(LibraryFilter.entries) { filter ->
                    val selected = filter == selectedFilter
                    LiquidGlassSurface(
                        shape = CircleShape,
                        elevated = selected,
                        elevation = if (selected) 8.dp else 2.dp,
                        tintColor = if (selected) MaterialTheme.colorScheme.primary else null,
                        onClick = { onFilterSelect(filter) },
                        modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}"),
                    ) {
                        Row(
                            modifier = Modifier
                                .height(48.dp)
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            if (filter == LibraryFilter.LOCKED) {
                                Icon(
                                    imageVector = if (selected) IosIcons.LockFill else IosIcons.Lock,
                                    contentDescription = null,
                                    tint = if (selected) Color.White else MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                            Text(
                                text = filter.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }

        // Content body
        if (totalCount == 0) {
            EmptyVaultContent(
                onPickDocument = onPickDocument,
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
            )
        } else if (recents.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                LiquidGlassSurface(shape = RoundedCornerShape(28.dp)) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = IosIcons.MagnifyingGlass,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(34.dp),
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.library_no_results),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(recents, key = { it.uriString }) { doc ->
                    RecentDocumentGlassCard(
                        doc = doc,
                        dark = dark,
                        onOpen = { onOpenRecent(doc) },
                        onToggleStar = { onToggleStar(doc) },
                        onRemove = { onRemoveRecent(doc) },
                    )
                }
                item { Spacer(Modifier.height(112.dp)) }
            }
        }
    }
}

@Composable
private fun EmptyVaultContent(
    onPickDocument: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(32.dp),
                elevated = true,
                elevation = 12.dp,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val previewPainter = if (LocalInspectionMode.current) {
                        painterResource(R.drawable.img_empty_library)
                    } else null

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(24.dp)),
                    ) {
                        AsyncImage(
                            model = R.drawable.img_empty_library,
                            contentDescription = "Stacked documents and golden lock illustration",
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    Column(
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = stringResource(R.string.library_empty_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.library_empty_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(20.dp))
                        Button(
                            onClick = onPickDocument,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("empty_open_document_button"),
                        ) {
                            Icon(
                                imageVector = IosIcons.FolderFill,
                                contentDescription = null,
                                modifier = Modifier.size(19.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.action_open_document),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }

        // Translucent Format & Offline Guarantee Card
        item {
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                elevation = 5.dp,
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "SUPPORTED FORMATS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ExtensionPill("PDF", DocumentCategory.PDF)
                        ExtensionPill("DOCX", DocumentCategory.WORD)
                        ExtensionPill("PPTX", DocumentCategory.PRESENTATION)
                        ExtensionPill("XLSX", DocumentCategory.SPREADSHEET)
                        ExtensionPill("EPUB", DocumentCategory.EPUB)
                        ExtensionPill("ZIP", DocumentCategory.ARCHIVE)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f))
                            .border(
                                0.75.dp,
                                MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f),
                                RoundedCornerShape(16.dp),
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = IosIcons.LockFill,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Unlocks password-protected PDF, Word, PowerPoint, Excel, and ZIP files 100% offline.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(112.dp)) }
    }
}

@Composable
private fun RecentDocumentGlassCard(
    doc: RecentDocumentEntity,
    dark: Boolean,
    onOpen: () -> Unit,
    onToggleStar: () -> Unit,
    onRemove: () -> Unit,
) {
    val category = remember(doc.categoryName) {
        runCatching { DocumentCategory.valueOf(doc.categoryName) }.getOrDefault(DocumentCategory.OTHER)
    }
    var menuOpen by remember { mutableStateOf(false) }

    LiquidGlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("recent_doc_card"),
        shape = RoundedCornerShape(22.dp),
        elevation = 4.dp,
        onClick = onOpen,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FormatIconTile(
                category = category,
                extension = doc.extension,
                isEncrypted = doc.isEncrypted,
            )

            Spacer(Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = doc.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ExtensionPill(extension = doc.extension, category = category)
                    if (doc.isEncrypted) {
                        LockedBadge()
                    }
                    Text(
                        text = buildString {
                            if (doc.sizeBytes > 0) append(formatBytes(doc.sizeBytes))
                            if (isNotEmpty()) append(" · ")
                            append(formatRelativeTime(doc.lastOpenedAt))
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (doc.totalPages > 1) {
                    val progress = ((doc.lastPage + 1).toFloat() / doc.totalPages.toFloat()).coerceIn(0f, 1f)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(CircleShape),
                            color = category.badgeColor,
                            trackColor = if (dark) Color.White.copy(alpha = 0.12f) else Color(0x221E3A5F),
                        )
                        Text(
                            text = "${doc.lastPage + 1}/${doc.totalPages}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            IconButton(
                onClick = onToggleStar,
                modifier = Modifier.testTag("star_doc_button"),
            ) {
                Icon(
                    imageVector = if (doc.isStarred) IosIcons.StarFill else IosIcons.Star,
                    contentDescription = stringResource(R.string.action_bookmark),
                    tint = if (doc.isStarred) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp),
                )
            }

            Box {
                IconButton(
                    onClick = { menuOpen = true },
                    modifier = Modifier.testTag("doc_menu_button"),
                ) {
                    Icon(
                        imageVector = IosIcons.Trash,
                        contentDescription = stringResource(R.string.action_remove),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("Remove from recents") },
                        leadingIcon = { Icon(IosIcons.Trash, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        onClick = {
                            menuOpen = false
                            onRemove()
                        },
                    )
                }
            }
        }
    }
}
