package live.synq.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import live.synq.data.model.SduiSection
import live.synq.data.model.SduiTrack
import live.synq.ui.components.SduiFeedRenderer
import live.synq.ui.theme.YumaCanaryTokens
import live.synq.ui.theme.yumaBouncyClick
import live.synq.ui.theme.yumaGlassCard

/**
 * YumaCanary Style Home Screen
 * - Translucent Glassmorphic Header
 * - Fluid spring-animated mood chips
 * - Direct SDUI Feed Renderer with responsive grid/carousel
 */
@Composable
fun HomeScreen(
    feedSections: List<SduiSection>,
    isLoading: Boolean,
    onTrackClick: (SduiTrack) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSearch: () -> Unit,
    onStartJam: () -> Unit
) {
    val filterChips = remember { listOf("All", "Energize", "Relax", "Workout", "Focus", "Party") }
    var selectedFilter by remember { mutableStateOf("All") }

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
    ) {
        // App Top Bar: Synq Brand + Jam Quick Pill + Action Icons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(YumaCanaryTokens.BrandAccent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Synq",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.5.sp
                )
            }

            // Quick Jam pill button (YumaCanary style)
            Row(
                modifier = Modifier
                    .height(36.dp)
                    .yumaGlassCard(
                        shape = RoundedCornerShape(18.dp),
                        backgroundColor = Color(0x3000E676)
                    )
                    .yumaBouncyClick(onClick = onStartJam)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.People,
                    contentDescription = null,
                    tint = YumaCanaryTokens.BrandAccent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Jam",
                    color = YumaCanaryTokens.BrandAccent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .yumaGlassCard(shape = CircleShape)
                    .yumaBouncyClick(onClick = onOpenSearch),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .yumaGlassCard(shape = CircleShape)
                    .yumaBouncyClick(onClick = onOpenSettings),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Settings",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Fluid Mood Chips (Spring animation)
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filterChips) { chip ->
                val isSelected = chip == selectedFilter
                Box(
                    modifier = Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (isSelected) YumaCanaryTokens.BrandAccent else Color(0x18FFFFFF))
                        .yumaBouncyClick { selectedFilter = chip }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = chip,
                        color = if (isSelected) Color.Black else Color.White,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        // SDUI Dynamic Content
        if (isLoading && feedSections.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = YumaCanaryTokens.BrandAccent,
                    modifier = Modifier.size(40.dp)
                )
            }
        } else {
            SduiFeedRenderer(
                sections = feedSections,
                onTrackClick = onTrackClick,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}
