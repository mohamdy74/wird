package com.wird.quran.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wird.quran.ui.theme.GoldBrushed
import com.wird.quran.ui.theme.GoldSoft

/**
 * Minimal geometric Rub el Hizb emblem with subtle open-Mushaf motif drawn crisply in Compose Canvas.
 */
@Composable
fun WirdEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 72.dp,
    goldColor: Color = GoldBrushed,
    accentColor: Color = GoldSoft
) {
    Canvas(modifier = modifier.size(size)) {
        val side = this.size.minDimension * 0.56f
        val topLeft = Offset((this.size.width - side) / 2f, (this.size.height - side) / 2f)
        val stroke = Stroke(width = this.size.minDimension * 0.048f)

        drawRect(
            color = goldColor,
            topLeft = topLeft,
            size = Size(side, side),
            style = stroke
        )
        rotate(45f, pivot = center) {
            drawRect(
                color = goldColor,
                topLeft = topLeft,
                size = Size(side, side),
                style = stroke
            )
        }

        val w = this.size.width
        val h = this.size.height
        val bookPath = Path().apply {
            moveTo(w * 0.5f, h * 0.65f)
            cubicTo(w * 0.42f, h * 0.58f, w * 0.34f, h * 0.58f, w * 0.27f, h * 0.61f)
            lineTo(w * 0.27f, h * 0.51f)
            cubicTo(w * 0.34f, h * 0.48f, w * 0.42f, h * 0.49f, w * 0.5f, h * 0.55f)
            cubicTo(w * 0.58f, h * 0.49f, w * 0.66f, h * 0.48f, w * 0.73f, h * 0.51f)
            lineTo(w * 0.73f, h * 0.61f)
            cubicTo(w * 0.66f, h * 0.58f, w * 0.58f, h * 0.58f, w * 0.5f, h * 0.65f)
            close()
        }
        drawPath(path = bookPath, color = accentColor, style = Stroke(width = this.size.minDimension * 0.036f))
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
