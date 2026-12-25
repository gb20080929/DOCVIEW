package com.example.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Custom SF Symbols-inspired iOS vector icon library.
 * Uses delicate uniform rounded strokes, balanced optical geometry,
 * and crisp filled variants for active tab states.
 */
object IosIcons {

    private fun sfIcon(
        name: String,
        strokeWidth: Float = 1.75f,
        block: ImageVector.Builder.(Float) -> Unit,
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply { block(strokeWidth) }.build()

    private fun ImageVector.Builder.sfStroke(
        width: Float = 1.75f,
        builder: PathBuilder.() -> Unit,
    ) {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = width,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = builder,
        )
    }

    private fun ImageVector.Builder.sfFill(
        builder: PathBuilder.() -> Unit,
    ) {
        path(
            fill = SolidColor(Color.Black),
            pathBuilder = builder,
        )
    }

    // --- Navigation Tabs ---

    val Folder: ImageVector by lazy {
        sfIcon("ios_folder") { w ->
            sfStroke(w) {
                moveTo(3.5f, 7.2f)
                curveTo(3.5f, 5.7f, 4.7f, 4.5f, 6.2f, 4.5f)
                lineTo(9.1f, 4.5f)
                curveTo(9.7f, 4.5f, 10.2f, 4.75f, 10.6f, 5.2f)
                lineTo(11.9f, 6.7f)
                curveTo(12.2f, 7.05f, 12.65f, 7.25f, 13.1f, 7.25f)
                lineTo(17.8f, 7.25f)
                curveTo(19.3f, 7.25f, 20.5f, 8.45f, 20.5f, 9.95f)
                lineTo(20.5f, 16.8f)
                curveTo(20.5f, 18.3f, 19.3f, 19.5f, 17.8f, 19.5f)
                lineTo(6.2f, 19.5f)
                curveTo(4.7f, 19.5f, 3.5f, 18.3f, 3.5f, 16.8f)
                close()
                moveTo(3.5f, 10.2f)
                lineTo(20.5f, 10.2f)
            }
        }
    }

    val FolderFill: ImageVector by lazy {
        sfIcon("ios_folder_fill") {
            sfFill {
                moveTo(6.2f, 4.2f)
                lineTo(9.2f, 4.2f)
                curveTo(9.9f, 4.2f, 10.55f, 4.5f, 11.0f, 5.05f)
                lineTo(12.2f, 6.5f)
                curveTo(12.45f, 6.8f, 12.8f, 6.95f, 13.2f, 6.95f)
                lineTo(17.8f, 6.95f)
                curveTo(19.45f, 6.95f, 20.8f, 8.3f, 20.8f, 9.95f)
                lineTo(20.8f, 16.8f)
                curveTo(20.8f, 18.45f, 19.45f, 19.8f, 17.8f, 19.8f)
                lineTo(6.2f, 19.8f)
                curveTo(4.55f, 19.8f, 3.2f, 18.45f, 3.2f, 16.8f)
                lineTo(3.2f, 7.2f)
                curveTo(3.2f, 5.55f, 4.55f, 4.2f, 6.2f, 4.2f)
                close()
            }
        }
    }

    val DocText: ImageVector by lazy {
        sfIcon("ios_doc_text") { w ->
            sfStroke(w) {
                moveTo(7.2f, 3.2f)
                lineTo(13.6f, 3.2f)
                lineTo(18.5f, 8.1f)
                lineTo(18.5f, 18.3f)
                curveTo(18.5f, 19.7f, 17.4f, 20.8f, 16.0f, 20.8f)
                lineTo(7.2f, 20.8f)
                curveTo(5.8f, 20.8f, 4.7f, 19.7f, 4.7f, 18.3f)
                lineTo(4.7f, 5.7f)
                curveTo(4.7f, 4.3f, 5.8f, 3.2f, 7.2f, 3.2f)
                close()
                moveTo(13.5f, 3.2f)
                lineTo(13.5f, 8.2f)
                lineTo(18.5f, 8.2f)
                moveTo(8.1f, 12.2f)
                lineTo(15.1f, 12.2f)
                moveTo(8.1f, 15.2f)
                lineTo(15.1f, 15.2f)
                moveTo(8.1f, 18.0f)
                lineTo(12.2f, 18.0f)
            }
        }
    }

    val DocTextFill: ImageVector by lazy {
        sfIcon("ios_doc_text_fill") {
            sfFill {
                moveTo(7.2f, 2.8f)
                lineTo(13.0f, 2.8f)
                lineTo(13.0f, 7.5f)
                curveTo(13.0f, 8.6f, 13.9f, 9.5f, 15.0f, 9.5f)
                lineTo(18.8f, 9.5f)
                lineTo(18.8f, 18.3f)
                curveTo(18.8f, 19.9f, 17.5f, 21.2f, 15.9f, 21.2f)
                lineTo(7.2f, 21.2f)
                curveTo(5.6f, 21.2f, 4.3f, 19.9f, 4.3f, 18.3f)
                lineTo(4.3f, 5.7f)
                curveTo(4.3f, 4.1f, 5.6f, 2.8f, 7.2f, 2.8f)
                close()
                moveTo(14.5f, 3.2f)
                lineTo(18.5f, 7.2f)
                lineTo(18.5f, 8.0f)
                lineTo(15.2f, 8.0f)
                curveTo(14.8f, 8.0f, 14.5f, 7.7f, 14.5f, 7.3f)
                close()
            }
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(7.8f, 12.6f); lineTo(15.3f, 12.6f)
                moveTo(7.8f, 15.6f); lineTo(15.3f, 15.6f)
                moveTo(7.8f, 18.3f); lineTo(11.8f, 18.3f)
            }
        }
    }

    val Gear: ImageVector by lazy {
        sfIcon("ios_gear") { w ->
            sfStroke(w) {
                // Outer crisp gear ring (iOS style 8-lobe simplified)
                moveTo(12f, 8.6f)
                curveTo(10.1f, 8.6f, 8.6f, 10.1f, 8.6f, 12f)
                curveTo(8.6f, 13.9f, 10.1f, 15.4f, 12f, 15.4f)
                curveTo(13.9f, 15.4f, 15.4f, 13.9f, 15.4f, 12f)
                curveTo(15.4f, 10.1f, 13.9f, 8.6f, 12f, 8.6f)
                close()
                // Clean 8-tooth contour
                moveTo(10.8f, 3.2f); lineTo(13.2f, 3.2f); lineTo(13.6f, 5.4f)
                lineTo(15.5f, 6.2f); lineTo(17.4f, 4.9f); lineTo(19.1f, 6.6f)
                lineTo(17.8f, 8.5f); lineTo(18.6f, 10.4f); lineTo(20.8f, 10.8f)
                lineTo(20.8f, 13.2f); lineTo(18.6f, 13.6f); lineTo(17.8f, 15.5f)
                lineTo(19.1f, 17.4f); lineTo(17.4f, 19.1f); lineTo(15.5f, 17.8f)
                lineTo(13.6f, 18.6f); lineTo(13.2f, 20.8f); lineTo(10.8f, 20.8f)
                lineTo(10.4f, 18.6f); lineTo(8.5f, 17.8f); lineTo(6.6f, 19.1f)
                lineTo(4.9f, 17.4f); lineTo(6.2f, 15.5f); lineTo(5.4f, 13.6f)
                lineTo(3.2f, 13.2f); lineTo(3.2f, 10.8f); lineTo(5.4f, 10.4f)
                lineTo(6.2f, 8.5f); lineTo(4.9f, 6.6f); lineTo(6.6f, 4.9f)
                lineTo(8.5f, 6.2f); lineTo(10.4f, 5.4f)
                close()
            }
        }
    }

    val GearFill: ImageVector by lazy {
        sfIcon("ios_gear_fill") {
            sfFill {
                moveTo(10.7f, 2.9f); lineTo(13.3f, 2.9f); lineTo(13.7f, 5.2f)
                lineTo(15.6f, 6.0f); lineTo(17.6f, 4.7f); lineTo(19.3f, 6.4f)
                lineTo(18.0f, 8.4f); lineTo(18.8f, 10.3f); lineTo(21.1f, 10.7f)
                lineTo(21.1f, 13.3f); lineTo(18.8f, 13.7f); lineTo(18.0f, 15.6f)
                lineTo(19.3f, 17.6f); lineTo(17.6f, 19.3f); lineTo(15.6f, 18.0f)
                lineTo(13.7f, 18.8f); lineTo(13.3f, 21.1f); lineTo(10.7f, 21.1f)
                lineTo(10.3f, 18.8f); lineTo(8.4f, 18.0f); lineTo(6.4f, 19.3f)
                lineTo(4.7f, 17.6f); lineTo(6.0f, 15.6f); lineTo(5.2f, 13.7f)
                lineTo(2.9f, 13.3f); lineTo(2.9f, 10.7f); lineTo(5.2f, 10.3f)
                lineTo(6.0f, 8.4f); lineTo(4.7f, 6.4f); lineTo(6.4f, 4.7f)
                lineTo(8.4f, 6.0f); lineTo(10.3f, 5.2f)
                close()
                moveTo(12f, 8.5f)
                curveTo(10.07f, 8.5f, 8.5f, 10.07f, 8.5f, 12f)
                curveTo(8.5f, 13.93f, 10.07f, 15.5f, 12f, 15.5f)
                curveTo(13.93f, 15.5f, 15.5f, 13.93f, 15.5f, 12f)
                curveTo(15.5f, 10.07f, 13.93f, 8.5f, 12f, 8.5f)
                close()
            }
        }
    }

    // --- Core Actions ---

    val Plus: ImageVector by lazy {
        sfIcon("ios_plus", 2.0f) { w ->
            sfStroke(w) {
                moveTo(12f, 5f); lineTo(12f, 19f)
                moveTo(5f, 12f); lineTo(19f, 12f)
            }
        }
    }

    val Minus: ImageVector by lazy {
        sfIcon("ios_minus", 2.0f) { w ->
            sfStroke(w) {
                moveTo(5f, 12f); lineTo(19f, 12f)
            }
        }
    }

    val ChevronLeft: ImageVector by lazy {
        sfIcon("ios_chevron_left", 2.1f) { w ->
            sfStroke(w) {
                moveTo(14.5f, 5.2f)
                lineTo(7.8f, 12f)
                lineTo(14.5f, 18.8f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        sfIcon("ios_chevron_right", 2.0f) { w ->
            sfStroke(w) {
                moveTo(9.5f, 5.5f)
                lineTo(16f, 12f)
                lineTo(9.5f, 18.5f)
            }
        }
    }

    val ChevronUp: ImageVector by lazy {
        sfIcon("ios_chevron_up", 2.0f) { w ->
            sfStroke(w) {
                moveTo(6.2f, 14.8f); lineTo(12f, 9f); lineTo(17.8f, 14.8f)
            }
        }
    }

    val ChevronDown: ImageVector by lazy {
        sfIcon("ios_chevron_down", 2.0f) { w ->
            sfStroke(w) {
                moveTo(6.2f, 9.2f); lineTo(12f, 15f); lineTo(17.8f, 9.2f)
            }
        }
    }

    val MagnifyingGlass: ImageVector by lazy {
        sfIcon("ios_search", 1.85f) { w ->
            sfStroke(w) {
                moveTo(10.8f, 4.2f)
                curveTo(7.15f, 4.2f, 4.2f, 7.15f, 4.2f, 10.8f)
                curveTo(4.2f, 14.45f, 7.15f, 17.4f, 10.8f, 17.4f)
                curveTo(14.45f, 17.4f, 17.4f, 14.45f, 17.4f, 10.8f)
                curveTo(17.4f, 7.15f, 14.45f, 4.2f, 10.8f, 4.2f)
                close()
                moveTo(15.6f, 15.6f)
                lineTo(19.8f, 19.8f)
            }
        }
    }

    val XMark: ImageVector by lazy {
        sfIcon("ios_xmark", 1.95f) { w ->
            sfStroke(w) {
                moveTo(6.5f, 6.5f); lineTo(17.5f, 17.5f)
                moveTo(17.5f, 6.5f); lineTo(6.5f, 17.5f)
            }
        }
    }

    // Classic iOS Share Sheet icon (square + arrow up)
    val Share: ImageVector by lazy {
        sfIcon("ios_share", 1.8f) { w ->
            sfStroke(w) {
                moveTo(12f, 13.8f); lineTo(12f, 3.2f)
                moveTo(8.5f, 6.7f); lineTo(12f, 3.2f); lineTo(15.5f, 6.7f)
                moveTo(8.5f, 9.2f)
                lineTo(6.6f, 9.2f)
                curveTo(5.5f, 9.2f, 4.6f, 10.1f, 4.6f, 11.2f)
                lineTo(4.6f, 18.4f)
                curveTo(4.6f, 19.5f, 5.5f, 20.4f, 6.6f, 20.4f)
                lineTo(17.4f, 20.4f)
                curveTo(18.5f, 20.4f, 19.4f, 19.5f, 19.4f, 18.4f)
                lineTo(19.4f, 11.2f)
                curveTo(19.4f, 10.1f, 18.5f, 9.2f, 17.4f, 9.2f)
                lineTo(15.5f, 9.2f)
            }
        }
    }

    val InfoCircle: ImageVector by lazy {
        sfIcon("ios_info_circle", 1.75f) { w ->
            sfStroke(w) {
                moveTo(12f, 3.2f)
                curveTo(7.14f, 3.2f, 3.2f, 7.14f, 3.2f, 12f)
                curveTo(3.2f, 16.86f, 7.14f, 20.8f, 12f, 20.8f)
                curveTo(16.86f, 20.8f, 20.8f, 16.86f, 20.8f, 12f)
                curveTo(20.8f, 7.14f, 16.86f, 3.2f, 12f, 3.2f)
                close()
                moveTo(12f, 11.1f); lineTo(12f, 16.2f)
            }
            sfFill {
                moveTo(12f, 7.2f)
                curveTo(11.4f, 7.2f, 10.9f, 7.7f, 10.9f, 8.3f)
                curveTo(10.9f, 8.9f, 11.4f, 9.4f, 12f, 9.4f)
                curveTo(12.6f, 9.4f, 13.1f, 8.9f, 13.1f, 8.3f)
                curveTo(13.1f, 7.7f, 12.6f, 7.2f, 12f, 7.2f)
                close()
            }
        }
    }

    val Trash: ImageVector by lazy {
        sfIcon("ios_trash", 1.75f) { w ->
            sfStroke(w) {
                moveTo(4.5f, 6.8f); lineTo(19.5f, 6.8f)
                moveTo(9.2f, 6.8f); lineTo(9.2f, 4.9f)
                curveTo(9.2f, 4.2f, 9.8f, 3.6f, 10.5f, 3.6f)
                lineTo(13.5f, 3.6f)
                curveTo(14.2f, 3.6f, 14.8f, 4.2f, 14.8f, 4.9f)
                lineTo(14.8f, 6.8f)
                moveTo(6.6f, 6.8f); lineTo(7.4f, 18.6f)
                curveTo(7.5f, 19.7f, 8.4f, 20.6f, 9.5f, 20.6f)
                lineTo(14.5f, 20.6f)
                curveTo(15.6f, 20.6f, 16.5f, 19.7f, 16.6f, 18.6f)
                lineTo(17.4f, 6.8f)
                moveTo(10.3f, 10.8f); lineTo(10.3f, 16.8f)
                moveTo(13.7f, 10.8f); lineTo(13.7f, 16.8f)
            }
        }
    }

    val Star: ImageVector by lazy {
        sfIcon("ios_star", 1.75f) { w ->
            sfStroke(w) {
                moveTo(12f, 3.4f)
                lineTo(14.6f, 8.7f)
                lineTo(20.4f, 9.5f)
                lineTo(16.2f, 13.6f)
                lineTo(17.2f, 19.4f)
                lineTo(12f, 16.7f)
                lineTo(6.8f, 19.4f)
                lineTo(7.8f, 13.6f)
                lineTo(3.6f, 9.5f)
                lineTo(9.4f, 8.7f)
                close()
            }
        }
    }

    val StarFill: ImageVector by lazy {
        sfIcon("ios_star_fill") {
            sfFill {
                moveTo(12f, 3.1f)
                lineTo(14.7f, 8.6f)
                lineTo(20.8f, 9.5f)
                lineTo(16.4f, 13.8f)
                lineTo(17.4f, 19.9f)
                lineTo(12f, 17.0f)
                lineTo(6.6f, 19.9f)
                lineTo(7.6f, 13.8f)
                lineTo(3.2f, 9.5f)
                lineTo(9.3f, 8.6f)
                close()
            }
        }
    }

    val Copy: ImageVector by lazy {
        sfIcon("ios_copy", 1.75f) { w ->
            sfStroke(w) {
                moveTo(9.5f, 8.2f)
                lineTo(17.4f, 8.2f)
                curveTo(18.5f, 8.2f, 19.4f, 9.1f, 19.4f, 10.2f)
                lineTo(19.4f, 18.8f)
                curveTo(19.4f, 19.9f, 18.5f, 20.8f, 17.4f, 20.8f)
                lineTo(9.5f, 20.8f)
                curveTo(8.4f, 20.8f, 7.5f, 19.9f, 7.5f, 18.8f)
                lineTo(7.5f, 10.2f)
                curveTo(7.5f, 9.1f, 8.4f, 8.2f, 9.5f, 8.2f)
                close()
                moveTo(7.5f, 15.8f)
                lineTo(6.4f, 15.8f)
                curveTo(5.4f, 15.8f, 4.6f, 15.0f, 4.6f, 14.0f)
                lineTo(4.6f, 5.4f)
                curveTo(4.6f, 4.3f, 5.5f, 3.4f, 6.6f, 3.4f)
                lineTo(14.0f, 3.4f)
                curveTo(15.0f, 3.4f, 15.8f, 4.2f, 15.8f, 5.2f)
                lineTo(15.8f, 6.2f)
            }
        }
    }

    val TextFormat: ImageVector by lazy {
        sfIcon("ios_textformat", 1.8f) { w ->
            sfStroke(w) {
                moveTo(3.8f, 17.6f); lineTo(7.6f, 7.2f); lineTo(11.4f, 17.6f)
                moveTo(5.1f, 14.1f); lineTo(10.1f, 14.1f)
                moveTo(13.8f, 17.6f); lineTo(16.6f, 10.2f); lineTo(19.4f, 17.6f)
                moveTo(14.8f, 15.2f); lineTo(18.4f, 15.2f)
            }
        }
    }

    // --- Security / Lock / Offline ---

    val Lock: ImageVector by lazy {
        sfIcon("ios_lock", 1.8f) { w ->
            sfStroke(w) {
                moveTo(6.8f, 10.5f)
                lineTo(17.2f, 10.5f)
                curveTo(18.4f, 10.5f, 19.4f, 11.5f, 19.4f, 12.7f)
                lineTo(19.4f, 18.4f)
                curveTo(19.4f, 19.6f, 18.4f, 20.6f, 17.2f, 20.6f)
                lineTo(6.8f, 20.6f)
                curveTo(5.6f, 20.6f, 4.6f, 19.6f, 4.6f, 18.4f)
                lineTo(4.6f, 12.7f)
                curveTo(4.6f, 11.5f, 5.6f, 10.5f, 6.8f, 10.5f)
                close()
                moveTo(8.1f, 10.5f)
                lineTo(8.1f, 7.3f)
                curveTo(8.1f, 5.15f, 9.85f, 3.4f, 12f, 3.4f)
                curveTo(14.15f, 3.4f, 15.9f, 5.15f, 15.9f, 7.3f)
                lineTo(15.9f, 10.5f)
                moveTo(12f, 14.3f); lineTo(12f, 16.9f)
            }
        }
    }

    val LockFill: ImageVector by lazy {
        sfIcon("ios_lock_fill") {
            sfStroke(2.1f) {
                moveTo(8.1f, 10.6f)
                lineTo(8.1f, 7.3f)
                curveTo(8.1f, 5.15f, 9.85f, 3.4f, 12f, 3.4f)
                curveTo(14.15f, 3.4f, 15.9f, 5.15f, 15.9f, 7.3f)
                lineTo(15.9f, 10.6f)
            }
            sfFill {
                moveTo(6.8f, 10.0f)
                lineTo(17.2f, 10.0f)
                curveTo(18.6f, 10.0f, 19.8f, 11.2f, 19.8f, 12.6f)
                lineTo(19.8f, 18.2f)
                curveTo(19.8f, 19.6f, 18.6f, 20.8f, 17.2f, 20.8f)
                lineTo(6.8f, 20.8f)
                curveTo(5.4f, 20.8f, 4.2f, 19.6f, 4.2f, 18.2f)
                lineTo(4.2f, 12.6f)
                curveTo(4.2f, 11.2f, 5.4f, 10.0f, 6.8f, 10.0f)
                close()
            }
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(12f, 14.0f); lineTo(12f, 16.8f)
            }
        }
    }

    val LockOpen: ImageVector by lazy {
        sfIcon("ios_lock_open", 1.8f) { w ->
            sfStroke(w) {
                moveTo(6.8f, 10.5f)
                lineTo(17.2f, 10.5f)
                curveTo(18.4f, 10.5f, 19.4f, 11.5f, 19.4f, 12.7f)
                lineTo(19.4f, 18.4f)
                curveTo(19.4f, 19.6f, 18.4f, 20.6f, 17.2f, 20.6f)
                lineTo(6.8f, 20.6f)
                curveTo(5.6f, 20.6f, 4.6f, 19.6f, 4.6f, 18.4f)
                lineTo(4.6f, 12.7f)
                curveTo(4.6f, 11.5f, 5.6f, 10.5f, 6.8f, 10.5f)
                close()
                moveTo(15.6f, 10.5f)
                lineTo(15.6f, 7.1f)
                curveTo(15.6f, 5.0f, 13.9f, 3.3f, 11.8f, 3.3f)
                curveTo(10.0f, 3.3f, 8.5f, 4.5f, 8.1f, 6.2f)
                moveTo(12f, 14.3f); lineTo(12f, 16.9f)
            }
        }
    }

    val ShieldCheck: ImageVector by lazy {
        sfIcon("ios_shield_check", 1.75f) { w ->
            sfStroke(w) {
                moveTo(12f, 3.2f)
                lineTo(19.2f, 5.9f)
                lineTo(19.2f, 11.6f)
                curveTo(19.2f, 16.1f, 16.1f, 19.5f, 12f, 20.9f)
                curveTo(7.9f, 19.5f, 4.8f, 16.1f, 4.8f, 11.6f)
                lineTo(4.8f, 5.9f)
                close()
                moveTo(8.8f, 12.1f); lineTo(11.1f, 14.4f); lineTo(15.5f, 9.7f)
            }
        }
    }

    val WifiSlash: ImageVector by lazy {
        sfIcon("ios_wifi_slash", 1.8f) { w ->
            sfStroke(w) {
                moveTo(3.2f, 8.6f)
                curveTo(5.7f, 6.2f, 8.75f, 5.0f, 12f, 5.0f)
                curveTo(15.25f, 5.0f, 18.3f, 6.2f, 20.8f, 8.6f)
                moveTo(6.3f, 12.1f)
                curveTo(7.95f, 10.55f, 9.95f, 9.8f, 12f, 9.8f)
                curveTo(14.05f, 9.8f, 16.05f, 10.55f, 17.7f, 12.1f)
                moveTo(9.4f, 15.5f)
                curveTo(10.15f, 14.8f, 11.05f, 14.45f, 12f, 14.45f)
                curveTo(12.95f, 14.45f, 13.85f, 14.8f, 14.6f, 15.5f)
                moveTo(4.2f, 4.2f); lineTo(19.8f, 19.8f)
            }
            sfFill {
                moveTo(12f, 18.0f)
                curveTo(11.3f, 18.0f, 10.75f, 18.55f, 10.75f, 19.25f)
                curveTo(10.75f, 19.95f, 11.3f, 20.5f, 12f, 20.5f)
                curveTo(12.7f, 20.5f, 13.25f, 19.95f, 13.25f, 19.25f)
                curveTo(13.25f, 18.55f, 12.7f, 18.0f, 12f, 18.0f)
                close()
            }
        }
    }

    val Eye: ImageVector by lazy {
        sfIcon("ios_eye", 1.75f) { w ->
            sfStroke(w) {
                moveTo(2.8f, 12f)
                curveTo(4.8f, 7.8f, 8.2f, 5.7f, 12f, 5.7f)
                curveTo(15.8f, 5.7f, 19.2f, 7.8f, 21.2f, 12f)
                curveTo(19.2f, 16.2f, 15.8f, 18.3f, 12f, 18.3f)
                curveTo(8.2f, 18.3f, 4.8f, 16.2f, 2.8f, 12f)
                close()
                moveTo(12f, 9.1f)
                curveTo(10.4f, 9.1f, 9.1f, 10.4f, 9.1f, 12f)
                curveTo(9.1f, 13.6f, 10.4f, 14.9f, 12f, 14.9f)
                curveTo(13.6f, 14.9f, 14.9f, 13.6f, 14.9f, 12f)
                curveTo(14.9f, 10.4f, 13.6f, 9.1f, 12f, 9.1f)
                close()
            }
        }
    }

    val EyeSlash: ImageVector by lazy {
        sfIcon("ios_eye_slash", 1.75f) { w ->
            sfStroke(w) {
                moveTo(2.8f, 12f)
                curveTo(4.8f, 7.8f, 8.2f, 5.7f, 12f, 5.7f)
                curveTo(15.8f, 5.7f, 19.2f, 7.8f, 21.2f, 12f)
                curveTo(19.2f, 16.2f, 15.8f, 18.3f, 12f, 18.3f)
                curveTo(8.2f, 18.3f, 4.8f, 16.2f, 2.8f, 12f)
                close()
                moveTo(4.2f, 4.2f); lineTo(19.8f, 19.8f)
            }
        }
    }

    // --- Document Type Icons ---

    val Slideshow: ImageVector by lazy {
        sfIcon("ios_slideshow", 1.75f) { w ->
            sfStroke(w) {
                moveTo(3.6f, 6.2f)
                curveTo(3.6f, 5.1f, 4.5f, 4.2f, 5.6f, 4.2f)
                lineTo(18.4f, 4.2f)
                curveTo(19.5f, 4.2f, 20.4f, 5.1f, 20.4f, 6.2f)
                lineTo(20.4f, 14.8f)
                curveTo(20.4f, 15.9f, 19.5f, 16.8f, 18.4f, 16.8f)
                lineTo(5.6f, 16.8f)
                curveTo(4.5f, 16.8f, 3.6f, 15.9f, 3.6f, 14.8f)
                close()
                moveTo(12f, 16.8f); lineTo(12f, 20.2f)
                moveTo(8.4f, 20.2f); lineTo(15.6f, 20.2f)
                moveTo(8.2f, 12.6f); lineTo(8.2f, 10.2f)
                moveTo(12f, 12.6f); lineTo(12f, 8.2f)
                moveTo(15.8f, 12.6f); lineTo(15.8f, 9.6f)
            }
        }
    }

    val TableCells: ImageVector by lazy {
        sfIcon("ios_table_cells", 1.75f) { w ->
            sfStroke(w) {
                moveTo(4.0f, 5.6f)
                curveTo(4.0f, 4.5f, 4.9f, 3.6f, 6.0f, 3.6f)
                lineTo(18.0f, 3.6f)
                curveTo(19.1f, 3.6f, 20.0f, 4.5f, 20.0f, 5.6f)
                lineTo(20.0f, 18.4f)
                curveTo(20.0f, 19.5f, 19.1f, 20.4f, 18.0f, 20.4f)
                lineTo(6.0f, 20.4f)
                curveTo(4.9f, 20.4f, 4.0f, 19.5f, 4.0f, 18.4f)
                close()
                moveTo(4.0f, 9.2f); lineTo(20.0f, 9.2f)
                moveTo(4.0f, 14.8f); lineTo(20.0f, 14.8f)
                moveTo(9.8f, 3.6f); lineTo(9.8f, 20.4f)
            }
        }
    }

    val Code: ImageVector by lazy {
        sfIcon("ios_code", 1.8f) { w ->
            sfStroke(w) {
                moveTo(8.2f, 7.6f); lineTo(3.6f, 12f); lineTo(8.2f, 16.4f)
                moveTo(15.8f, 7.6f); lineTo(20.4f, 12f); lineTo(15.8f, 16.4f)
                moveTo(13.4f, 5.2f); lineTo(10.6f, 18.8f)
            }
        }
    }

    val BookClosed: ImageVector by lazy {
        sfIcon("ios_book", 1.75f) { w ->
            sfStroke(w) {
                moveTo(6.2f, 3.4f)
                lineTo(17.4f, 3.4f)
                curveTo(18.5f, 3.4f, 19.4f, 4.3f, 19.4f, 5.4f)
                lineTo(19.4f, 18.6f)
                curveTo(19.4f, 19.7f, 18.5f, 20.6f, 17.4f, 20.6f)
                lineTo(6.2f, 20.6f)
                curveTo(5.1f, 20.6f, 4.2f, 19.7f, 4.2f, 18.6f)
                lineTo(4.2f, 5.4f)
                curveTo(4.2f, 4.3f, 5.1f, 3.4f, 6.2f, 3.4f)
                close()
                moveTo(8.0f, 3.4f); lineTo(8.0f, 20.6f)
                moveTo(11.4f, 8.2f); lineTo(16.0f, 8.2f)
            }
        }
    }

    val ArchiveBox: ImageVector by lazy {
        sfIcon("ios_archivebox", 1.75f) { w ->
            sfStroke(w) {
                moveTo(4.2f, 4.4f)
                lineTo(19.8f, 4.4f)
                curveTo(20.5f, 4.4f, 21.0f, 4.9f, 21.0f, 5.6f)
                lineTo(21.0f, 7.8f)
                curveTo(21.0f, 8.5f, 20.5f, 9.0f, 19.8f, 9.0f)
                lineTo(4.2f, 9.0f)
                curveTo(3.5f, 9.0f, 3.0f, 8.5f, 3.0f, 7.8f)
                lineTo(3.0f, 5.6f)
                curveTo(3.0f, 4.9f, 3.5f, 4.4f, 4.2f, 4.4f)
                close()
                moveTo(4.8f, 9.0f); lineTo(4.8f, 18.2f)
                curveTo(4.8f, 19.4f, 5.8f, 20.4f, 7.0f, 20.4f)
                lineTo(17.0f, 20.4f)
                curveTo(18.2f, 20.4f, 19.2f, 19.4f, 19.2f, 18.2f)
                lineTo(19.2f, 9.0f)
                moveTo(9.6f, 12.8f); lineTo(14.4f, 12.8f)
            }
        }
    }

    val Photo: ImageVector by lazy {
        sfIcon("ios_photo", 1.75f) { w ->
            sfStroke(w) {
                moveTo(4.0f, 6.2f)
                curveTo(4.0f, 5.1f, 4.9f, 4.2f, 6.0f, 4.2f)
                lineTo(18.0f, 4.2f)
                curveTo(19.1f, 4.2f, 20.0f, 5.1f, 20.0f, 6.2f)
                lineTo(20.0f, 17.8f)
                curveTo(20.0f, 18.9f, 19.1f, 19.8f, 18.0f, 19.8f)
                lineTo(6.0f, 19.8f)
                curveTo(4.9f, 19.8f, 4.0f, 18.9f, 4.0f, 17.8f)
                close()
                moveTo(4.2f, 16.0f); lineTo(8.8f, 11.4f); lineTo(13.0f, 15.6f)
                lineTo(15.4f, 13.2f); lineTo(19.8f, 17.6f)
            }
            sfFill {
                moveTo(8.8f, 7.6f)
                curveTo(8.0f, 7.6f, 7.3f, 8.3f, 7.3f, 9.1f)
                curveTo(7.3f, 9.9f, 8.0f, 10.6f, 8.8f, 10.6f)
                curveTo(9.6f, 10.6f, 10.3f, 9.9f, 10.3f, 9.1f)
                curveTo(10.3f, 8.3f, 9.6f, 7.6f, 8.8f, 7.6f)
                close()
            }
        }
    }

    val DocPdf: ImageVector by lazy {
        sfIcon("ios_doc_pdf", 1.75f) { w ->
            sfStroke(w) {
                moveTo(7.2f, 3.2f)
                lineTo(13.6f, 3.2f)
                lineTo(18.5f, 8.1f)
                lineTo(18.5f, 18.3f)
                curveTo(18.5f, 19.7f, 17.4f, 20.8f, 16.0f, 20.8f)
                lineTo(7.2f, 20.8f)
                curveTo(5.8f, 20.8f, 4.7f, 19.7f, 4.7f, 18.3f)
                lineTo(4.7f, 5.7f)
                curveTo(4.7f, 4.3f, 5.8f, 3.2f, 7.2f, 3.2f)
                close()
                moveTo(13.5f, 3.2f); lineTo(13.5f, 8.2f); lineTo(18.5f, 8.2f)
                // Signature ribbon curve inside PDF icon
                moveTo(7.6f, 16.5f)
                curveTo(9.4f, 15.8f, 11.2f, 12.2f, 11.6f, 10.4f)
                curveTo(12.0f, 12.5f, 14.1f, 15.2f, 15.6f, 15.6f)
                curveTo(13.2f, 14.6f, 9.8f, 15.0f, 7.6f, 16.5f)
            }
        }
    }

    // --- Appearance / Settings ---

    val SunMax: ImageVector by lazy {
        sfIcon("ios_sun_max", 1.75f) { w ->
            sfStroke(w) {
                moveTo(12f, 8.2f)
                curveTo(9.9f, 8.2f, 8.2f, 9.9f, 8.2f, 12f)
                curveTo(8.2f, 14.1f, 9.9f, 15.8f, 12f, 15.8f)
                curveTo(14.1f, 15.8f, 15.8f, 14.1f, 15.8f, 12f)
                curveTo(15.8f, 9.9f, 14.1f, 8.2f, 12f, 8.2f)
                close()
                moveTo(12f, 3.2f); lineTo(12f, 5.3f)
                moveTo(12f, 18.7f); lineTo(12f, 20.8f)
                moveTo(3.2f, 12f); lineTo(5.3f, 12f)
                moveTo(18.7f, 12f); lineTo(20.8f, 12f)
                moveTo(5.8f, 5.8f); lineTo(7.3f, 7.3f)
                moveTo(16.7f, 16.7f); lineTo(18.2f, 18.2f)
                moveTo(18.2f, 5.8f); lineTo(16.7f, 7.3f)
                moveTo(7.3f, 16.7f); lineTo(5.8f, 18.2f)
            }
        }
    }

    val Moon: ImageVector by lazy {
        sfIcon("ios_moon", 1.75f) { w ->
            sfStroke(w) {
                moveTo(19.6f, 14.7f)
                curveTo(18.5f, 15.1f, 17.3f, 15.3f, 16.0f, 15.3f)
                curveTo(11.3f, 15.3f, 7.5f, 11.5f, 7.5f, 6.8f)
                curveTo(7.5f, 5.6f, 7.75f, 4.45f, 8.2f, 3.4f)
                curveTo(5.2f, 4.8f, 3.1f, 7.9f, 3.1f, 11.5f)
                curveTo(3.1f, 16.5f, 7.1f, 20.5f, 12.1f, 20.5f)
                curveTo(15.5f, 20.5f, 18.4f, 18.5f, 19.6f, 14.7f)
                close()
            }
        }
    }

    val CircleHalf: ImageVector by lazy {
        sfIcon("ios_circle_half", 1.75f) { w ->
            sfStroke(w) {
                moveTo(12f, 3.4f)
                curveTo(7.25f, 3.4f, 3.4f, 7.25f, 3.4f, 12f)
                curveTo(3.4f, 16.75f, 7.25f, 20.6f, 12f, 20.6f)
                curveTo(16.75f, 20.6f, 20.6f, 16.75f, 20.6f, 12f)
                curveTo(20.6f, 7.25f, 16.75f, 3.4f, 12f, 3.4f)
                close()
            }
            sfFill {
                moveTo(12f, 3.4f)
                curveTo(16.75f, 3.4f, 20.6f, 7.25f, 20.6f, 12f)
                curveTo(20.6f, 16.75f, 16.75f, 20.6f, 12f, 20.6f)
                close()
            }
        }
    }

    val ListNumber: ImageVector by lazy {
        sfIcon("ios_list_number", 1.8f) { w ->
            sfStroke(w) {
                moveTo(9.5f, 6.8f); lineTo(19.8f, 6.8f)
                moveTo(9.5f, 12.0f); lineTo(19.8f, 12.0f)
                moveTo(9.5f, 17.2f); lineTo(19.8f, 17.2f)
                moveTo(4.2f, 5.4f); lineTo(5.6f, 4.6f); lineTo(5.6f, 8.8f)
                moveTo(4.0f, 11.4f); lineTo(6.2f, 11.4f); lineTo(4.2f, 14.2f); lineTo(6.4f, 14.2f)
                moveTo(4.2f, 17.2f); lineTo(6.2f, 17.2f)
            }
        }
    }

    val TextWrap: ImageVector by lazy {
        sfIcon("ios_text_wrap", 1.8f) { w ->
            sfStroke(w) {
                moveTo(4.0f, 6.4f); lineTo(20.0f, 6.4f)
                moveTo(4.0f, 11.6f); lineTo(16.8f, 11.6f)
                curveTo(18.6f, 11.6f, 20.0f, 13.0f, 20.0f, 14.8f)
                curveTo(20.0f, 16.6f, 18.6f, 18.0f, 16.8f, 18.0f)
                lineTo(11.5f, 18.0f)
                moveTo(13.8f, 15.6f); lineTo(11.4f, 18.0f); lineTo(13.8f, 20.4f)
                moveTo(4.0f, 16.8f); lineTo(8.2f, 16.8f)
            }
        }
    }

    val Sparkles: ImageVector by lazy {
        sfIcon("ios_sparkles", 1.75f) { w ->
            sfStroke(w) {
                moveTo(11.2f, 3.6f)
                lineTo(12.6f, 8.2f)
                lineTo(17.2f, 9.6f)
                lineTo(12.6f, 11.0f)
                lineTo(11.2f, 15.6f)
                lineTo(9.8f, 11.0f)
                lineTo(5.2f, 9.6f)
                lineTo(9.8f, 8.2f)
                close()
                moveTo(17.5f, 14.5f); lineTo(18.2f, 16.6f); lineTo(20.3f, 17.3f)
                lineTo(18.2f, 18.0f); lineTo(17.5f, 20.1f); lineTo(16.8f, 18.0f)
                lineTo(14.7f, 17.3f); lineTo(16.8f, 16.6f)
                close()
            }
        }
    }

    val Notes: ImageVector by lazy {
        sfIcon("ios_notes", 1.75f) { w ->
            sfStroke(w) {
                moveTo(4.4f, 5.2f)
                curveTo(4.4f, 4.1f, 5.3f, 3.2f, 6.4f, 3.2f)
                lineTo(17.6f, 3.2f)
                curveTo(18.7f, 3.2f, 19.6f, 4.1f, 19.6f, 5.2f)
                lineTo(19.6f, 18.8f)
                curveTo(19.6f, 19.9f, 18.7f, 20.8f, 17.6f, 20.8f)
                lineTo(6.4f, 20.8f)
                curveTo(5.3f, 20.8f, 4.4f, 19.9f, 4.4f, 18.8f)
                close()
                moveTo(8.0f, 8.2f); lineTo(16.0f, 8.2f)
                moveTo(8.0f, 12.0f); lineTo(16.0f, 12.0f)
                moveTo(8.0f, 15.8f); lineTo(12.6f, 15.8f)
            }
        }
    }

    val ExclamationCircle: ImageVector by lazy {
        sfIcon("ios_exclamation_circle", 1.8f) { w ->
            sfStroke(w) {
                moveTo(12f, 3.2f)
                curveTo(7.14f, 3.2f, 3.2f, 7.14f, 3.2f, 12f)
                curveTo(3.2f, 16.86f, 7.14f, 20.8f, 12f, 20.8f)
                curveTo(16.86f, 20.8f, 20.8f, 16.86f, 20.8f, 12f)
                curveTo(20.8f, 7.14f, 16.86f, 3.2f, 12f, 3.2f)
                close()
                moveTo(12f, 7.6f); lineTo(12f, 13.0f)
            }
            sfFill {
                moveTo(12f, 15.2f)
                curveTo(11.35f, 15.2f, 10.85f, 15.7f, 10.85f, 16.35f)
                curveTo(10.85f, 17.0f, 11.35f, 17.5f, 12f, 17.5f)
                curveTo(12.65f, 17.5f, 13.15f, 17.0f, 13.15f, 16.35f)
                curveTo(13.15f, 15.7f, 12.65f, 15.2f, 12f, 15.2f)
                close()
            }
        }
    }
}
