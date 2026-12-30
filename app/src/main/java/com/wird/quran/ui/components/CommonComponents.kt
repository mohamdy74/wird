package com.wird.quran.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wird.quran.ui.theme.GoldBrushed

/**
 * Flat scalloped Islamic arch + warm ivory open Mushaf emblem matching the v2 adaptive icon.
 */
@Composable
fun WirdEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 84.dp,
    archColor: Color = GoldBrushed,
    bookColor: Color = Color(0xFFFAF7F2),
    spineColor: Color = Color(0xFF0B3B2A)
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        val arch = Path().apply {
            moveTo(w * 0.22f, h * 0.80f)
            lineTo(w * 0.22f, h * 0.50f)
            cubicTo(w * 0.22f, h * 0.42f, w * 0.27f, h * 0.39f, w * 0.29f, h * 0.35f)
            cubicTo(w * 0.29f, h * 0.29f, w * 0.34f, h * 0.24f, w * 0.39f, h * 0.21f)
            cubicTo(w * 0.44f, h * 0.17f, w * 0.48f, h * 0.14f, w * 0.50f, h * 0.09f)
            cubicTo(w * 0.52f, h * 0.14f, w * 0.56f, h * 0.17f, w * 0.61f, h * 0.21f)
            cubicTo(w * 0.66f, h * 0.24f, w * 0.71f, h * 0.29f, w * 0.71f, h * 0.35f)
            cubicTo(w * 0.73f, h * 0.39f, w * 0.78f, h * 0.42f, w * 0.78f, h * 0.50f)
            lineTo(w * 0.78f, h * 0.80f)
            close()
        }
        drawPath(arch, color = archColor, style = Stroke(width = w * 0.042f, join = StrokeJoin.Round))

        val book = Path().apply {
            moveTo(w * 0.50f, h * 0.66f)
            cubicTo(w * 0.43f, h * 0.59f, w * 0.35f, h * 0.58f, w * 0.29f, h * 0.60f)
            lineTo(w * 0.34f, h * 0.42f)
            cubicTo(w * 0.40f, h * 0.40f, w * 0.46f, h * 0.42f, w * 0.50f, h * 0.48f)
            cubicTo(w * 0.54f, h * 0.42f, w * 0.60f, h * 0.40f, w * 0.66f, h * 0.42f)
            lineTo(w * 0.71f, h * 0.60f)
            cubicTo(w * 0.65f, h * 0.58f, w * 0.57f, h * 0.59f, w * 0.50f, h * 0.66f)
            close()
        }
        drawPath(book, color = bookColor)
        drawLine(
            color = spineColor,
            start = androidx.compose.ui.geometry.Offset(w * 0.50f, h * 0.48f),
            end = androidx.compose.ui.geometry.Offset(w * 0.50f, h * 0.66f),
            strokeWidth = w * 0.025f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun PermissionRationaleDialog(
    title: String,
    message: String,
    confirmText: String = "موافق",
    dismissText: String = "لاحقًا",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmText) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(dismissText) } }
    )
}
