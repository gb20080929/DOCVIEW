package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DocumentCategory
import com.example.ui.components.FormatIconTile
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.LockedBadge
import com.example.ui.components.OfflineGlassBadge
import com.example.ui.icons.IosIcons

data class FormatGroupSpec(
    val title: String,
    val extensions: String,
    val description: String,
    val category: DocumentCategory,
    val supportsPassword: Boolean,
    val mimeTypes: Array<String>,
)

private val FORMAT_GROUPS = listOf(
    FormatGroupSpec(
        title = "PDF Documents",
        extensions = ".pdf",
        description = "Smooth page rendering, pinch zoom, night invert & full password decryption.",
        category = DocumentCategory.PDF,
        supportsPassword = true,
        mimeTypes = arrayOf("application/pdf"),
    ),
    FormatGroupSpec(
        title = "Word & Rich Text",
        extensions = ".docx · .doc · .odt · .rtf",
        description = "Headings, styled text, lists, tables, inline images & encrypted .docx files.",
        category = DocumentCategory.WORD,
        supportsPassword = true,
        mimeTypes = arrayOf(
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "application/msword",
            "application/vnd.oasis.opendocument.text",
            "application/rtf",
            "text/rtf",
        ),
    ),
    FormatGroupSpec(
        title = "Presentations",
        extensions = ".pptx · .ppt · .odp",
        description = "Slide deck view with swipe navigation, images, tables, speaker notes & encrypted .pptx.",
        category = DocumentCategory.PRESENTATION,
        supportsPassword = true,
        mimeTypes = arrayOf(
            "application/vnd.openxmlformats-officedocument.presentationml.presentation",
            "application/vnd.ms-powerpoint",
            "application/vnd.oasis.opendocument.presentation",
        ),
    ),
    FormatGroupSpec(
        title = "Spreadsheets",
        extensions = ".xlsx · .xls · .ods · .csv · .tsv",
        description = "Multi-sheet grid tabs, sticky headers, horizontal scroll & encrypted .xlsx.",
        category = DocumentCategory.SPREADSHEET,
        supportsPassword = true,
        mimeTypes = arrayOf(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            "application/vnd.ms-excel",
            "application/vnd.oasis.opendocument.spreadsheet",
            "text/csv",
        ),
    ),
    FormatGroupSpec(
        title = "Markdown, Text & Code",
        extensions = ".md · .txt · .json · .xml · .kt · .py · .html",
        description = "Rendered Markdown, offline HTML preview, monospace code with line numbers & search.",
        category = DocumentCategory.CODE,
        supportsPassword = false,
        mimeTypes = arrayOf("text/*", "application/json", "application/xml"),
    ),
    FormatGroupSpec(
        title = "eBooks",
        extensions = ".epub",
        description = "Chapter-by-chapter distraction-free reading with adjustable serif typography.",
        category = DocumentCategory.EPUB,
        supportsPassword = false,
        mimeTypes = arrayOf("application/epub+zip"),
    ),
    FormatGroupSpec(
        title = "Archives & Locked ZIP",
        extensions = ".zip · .cbz · .jar",
        description = "Browse inside archives and open AES-256 / ZipCrypto password-protected files directly.",
        category = DocumentCategory.ARCHIVE,
        supportsPassword = true,
        mimeTypes = arrayOf("application/zip", "application/x-zip-compressed"),
    ),
    FormatGroupSpec(
        title = "Images",
        extensions = ".png · .jpg · .webp · .gif · .bmp",
        description = "High-resolution pinch-to-zoom viewer for standalone images and scans.",
        category = DocumentCategory.IMAGE,
        supportsPassword = false,
        mimeTypes = arrayOf("image/*"),
    ),
)

@Composable
fun FormatsScreen(
    onPickMimeTypes: (Array<String>) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 18.dp, bottom = 10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.formats_title),
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                OfflineGlassBadge()
            }
            Text(
                text = stringResource(R.string.formats_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                LiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    tintColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f),
                    elevation = 4.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = IosIcons.LockFill,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "Tap any category to pick files offline. Password-protected files open the secure unlock sheet automatically.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            items(FORMAT_GROUPS, key = { it.title }) { spec ->
                LiquidGlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("format_group_${spec.category.name.lowercase()}"),
                    shape = RoundedCornerShape(22.dp),
                    elevation = 4.dp,
                    onClick = { onPickMimeTypes(spec.mimeTypes) },
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FormatIconTile(
                            category = spec.category,
                            extension = "",
                            isEncrypted = spec.supportsPassword,
                            size = 48.dp,
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = spec.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                if (spec.supportsPassword) {
                                    LockedBadge(label = "Unlock")
                                }
                            }
                            Text(
                                text = spec.extensions,
                                style = MaterialTheme.typography.labelSmall,
                                color = spec.category.badgeColor,
                            )
                            Text(
                                text = spec.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = IosIcons.ChevronRight,
                            contentDescription = "Open ${spec.title}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(112.dp)) }
        }
    }
}
