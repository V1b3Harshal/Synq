package live.synq.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import live.synq.data.model.SduiTrack
import live.synq.ui.theme.YumaCanaryTokens
import live.synq.ui.theme.yumaBouncyClick
import live.synq.ui.theme.yumaGlassCard

data class YumaLibraryCategory(
    val title: String,
    val icon: ImageVector,
    val count: String
)

@Composable
fun LibraryScreen(
    onTrackClick: (SduiTrack) -> Unit
) {
    val categories = remember {
        listOf(
            YumaLibraryCategory("Playlists", Icons.AutoMirrored.Rounded.PlaylistPlay, "4 playlists"),
            YumaLibraryCategory("Liked Songs", Icons.Rounded.Favorite, "18 tracks"),
            YumaLibraryCategory("Downloaded (Cached)", Icons.Rounded.DownloadDone, "12 tracks"),
            YumaLibraryCategory("Artists", Icons.Rounded.Person, "8 artists"),
            YumaLibraryCategory("Albums", Icons.Rounded.Album, "3 albums")
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        YumaCanaryTokens.BackgroundTop,
                        YumaCanaryTokens.BackgroundMid,
                        YumaCanaryTokens.BackgroundBottom
                    )
                )
            )
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Your Library",
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .yumaGlassCard(shape = CircleShape)
                    .yumaBouncyClick {},
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "New Playlist",
                    tint = YumaCanaryTokens.BrandAccent,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 120.dp)
        ) {
            items(categories) { cat ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .yumaGlassCard(shape = RoundedCornerShape(16.dp))
                        .yumaBouncyClick {}
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x25FFFFFF)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = cat.icon,
                            contentDescription = null,
                            tint = YumaCanaryTokens.BrandAccent,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = cat.title,
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = cat.count,
                            color = YumaCanaryTokens.TextSecondary,
                            fontSize = 12.sp
                        )
                    }

                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = YumaCanaryTokens.TextTertiary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "RECENT SESSIONS",
                    color = YumaCanaryTokens.TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .yumaGlassCard(shape = RoundedCornerShape(18.dp))
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Radio,
                            contentDescription = null,
                            tint = YumaCanaryTokens.BrandAccent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Chill Synthwave Radio",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = "Auto-generated from Cloudflare D1 Taste Vectors",
                        color = YumaCanaryTokens.TextSecondary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}
