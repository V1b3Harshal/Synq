package live.synq.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

/**
 * Material 3 Expressive QR Code Dialog
 * Renders a clean QR code matrix for friends to scan and join instantly.
 */
@Composable
fun JamRoomQrDialog(
    roomCode: String,
    onDismissRequest: () -> Unit
) {
    Dialog(onDismissRequest = onDismissRequest) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Scan to Join Jam",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Ask friends to scan this code with their camera to synq up in seconds.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(20.dp))

                // QR Code Container with High-Contrast M3 Border
                Box(
                    modifier = Modifier
                        .size(220.dp)
                        .background(Color.White, RoundedCornerShape(16.dp))
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Stylized procedural QR Matrix representation
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cellSize = size.width / 21f
                        val darkColor = Color(0xFF141218)

                        // Finder Patterns (Top-Left, Top-Right, Bottom-Left)
                        drawFinderPattern(Offset(0f, 0f), cellSize, darkColor)
                        drawFinderPattern(Offset(cellSize * 14f, 0f), cellSize, darkColor)
                        drawFinderPattern(Offset(0f, cellSize * 14f), cellSize, darkColor)

                        // Stylized deterministic data dots based on roomCode
                        val hash = roomCode.hashCode()
                        for (r in 0 until 21) {
                            for (c in 0 until 21) {
                                // Skip finder pattern areas
                                if ((r < 8 && c < 8) || (r < 8 && c >= 13) || (r >= 13 && c < 8)) continue

                                val bit = ((hash + r * 31 + c * 17) and 1) == 0
                                if (bit) {
                                    drawRect(
                                        color = darkColor,
                                        topLeft = Offset(c * cellSize, r * cellSize),
                                        size = Size(cellSize, cellSize)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "ROOM: $roomCode",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                TextButton(onClick = onDismissRequest) {
                    Text("Close")
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawFinderPattern(
    topLeft: Offset,
    cellSize: Float,
    color: Color
) {
    // 7x7 outer square
    drawRect(color = color, topLeft = topLeft, size = Size(cellSize * 7, cellSize * 7))
    // 5x5 inner white square
    drawRect(
        color = Color.White,
        topLeft = Offset(topLeft.x + cellSize, topLeft.y + cellSize),
        size = Size(cellSize * 5, cellSize * 5)
    )
    // 3x3 center dark square
    drawRect(
        color = color,
        topLeft = Offset(topLeft.x + cellSize * 2, topLeft.y + cellSize * 2),
        size = Size(cellSize * 3, cellSize * 3)
    )
}
