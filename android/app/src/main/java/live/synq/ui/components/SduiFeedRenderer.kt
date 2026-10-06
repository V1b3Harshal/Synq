package live.synq.ui.components

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import live.synq.data.model.SduiSection
import live.synq.data.model.SduiTrack
import live.synq.ui.theme.YumaCanaryTokens
import live.synq.ui.theme.yumaBouncyClick
import live.synq.ui.theme.yumaGlassCard

/**
 * YumaCanary SDUI Feed Renderer
 * Renders Quick Picks, Carousels, and Recommendations with bouncy glass cards.
 */
@Composable
fun SduiFeedRenderer(
    sections: List<SduiSection>,
    onTrackClick: (SduiTrack) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(28.dp)
    ) {
        items(sections, key = { it.id }) { section ->
            Column(modifier = Modifier.fillMaxWidth()) {
                // Section Title + Subtitle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text(
                            text = section.title,
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (!section.subtitle.isNullOrEmpty()) {
                            Text(
                                text = section.subtitle,
                                color = YumaCanaryTokens.TextSecondary,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (section.layout == "GRID" || section.layout == "QUICK_PICKS") {
                    // 2-row horizontally scrolling grid
                    val chunkedItems = section.items.chunked(2)
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp)
                    ) {
                        items(chunkedItems) { pair ->
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                pair.forEach { track ->
                                    YumaGlassTrackRow(
                                        track = track,
                                        onClick = { onTrackClick(track) },
                                        modifier = Modifier.width(300.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Horizontal Carousel with Glass Cards
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp)
                    ) {
                        items(section.items, key = { it.id }) { track ->
                            YumaGlassCardItem(
                                track = track,
                                onClick = { onTrackClick(track) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun YumaGlassCardItem(
    track: SduiTrack,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(145.dp)
            .yumaBouncyClick(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(145.dp)
                .shadow(
                    elevation = 14.dp,
                    shape = RoundedCornerShape(18.dp),
                    ambientColor = Color.Black,
                    spotColor = Color.Black
                )
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF1E232E))
        ) {
            AsyncImage(
                model = track.artworkUrl,
                contentDescription = track.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = track.title,
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = track.artist,
            color = YumaCanaryTokens.TextSecondary,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun YumaGlassTrackRow(
    track: SduiTrack,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .yumaGlassCard(shape = RoundedCornerShape(14.dp))
            .yumaBouncyClick(onClick = onClick)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AsyncImage(
            model = track.artworkUrl,
            contentDescription = track.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(10.dp))
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = track.artist,
                color = YumaCanaryTokens.TextSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = null,
            tint = YumaCanaryTokens.BrandAccent,
            modifier = Modifier.size(20.dp)
        )
    }
}
