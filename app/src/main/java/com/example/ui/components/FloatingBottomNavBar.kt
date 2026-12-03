package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CompassCyanTint
import com.example.ui.theme.InkTertiary
import com.example.ui.theme.ObsidianNavDock
import com.example.ui.theme.SolarGold

enum class AppTab {
    SALAT,
    TASBIH,
    QIBLA
}

private data class NavTabItem(
    val tab: AppTab,
    val labelRes: Int,
    val icon: ImageVector,
    val tag: String
)

/**
 * Floating dark glass pill navigation dock modeled directly on the uploaded dashboard mockup.
 * Displays Salat (default), Tasbih, and Qibla in exact order above the system navigation bar.
 */
@Composable
fun FloatingBottomNavBar(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val items = remember {
        listOf(
            NavTabItem(AppTab.SALAT, R.string.nav_salat, Icons.Rounded.Mosque, "nav_tab_salat"),
            NavTabItem(AppTab.TASBIH, R.string.nav_tasbih, Icons.Rounded.TouchApp, "nav_tab_tasbih"),
            NavTabItem(AppTab.QIBLA, R.string.nav_qibla, Icons.Rounded.Explore, "nav_tab_qibla")
        )
    }

    val dockShape = RoundedCornerShape(34.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .shadow(
                    elevation = 18.dp,
                    shape = dockShape,
                    ambientColor = Color.Black.copy(alpha = 0.6f),
                    spotColor = Color.Black.copy(alpha = 0.7f)
                )
                .clip(dockShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xF2252834),
                            ObsidianNavDock.copy(alpha = 0.96f)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            SolarGold.copy(alpha = 0.25f),
                            Color.White.copy(alpha = 0.14f),
                            CompassCyanTint.copy(alpha = 0.35f)
                        )
                    ),
                    shape = dockShape
                )
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .testTag("floating_bottom_nav_bar"),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val isSelected = selectedTab == item.tab
                val tintColor by animateColorAsState(
                    targetValue = if (isSelected) SolarGold else InkTertiary,
                    animationSpec = tween(220),
                    label = "navTint_${item.tab.name}"
                )
                val label = stringResource(item.labelRes)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelectTab(item.tab) }
                        )
                        .testTag(item.tag),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = label,
                        tint = tintColor,
                        modifier = Modifier.size(23.dp)
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 11.sp
                        ),
                        color = tintColor
                    )
                }
            }
        }
    }
}
