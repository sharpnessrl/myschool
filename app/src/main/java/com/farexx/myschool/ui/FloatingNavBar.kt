package com.farexx.myschool.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

data class NavItem(
    val label: String,
    val icon: ImageVector,
    val activeIcon: ImageVector
)

val navItems = listOf(
    NavItem("Главная", Icons.Outlined.Home, Icons.Rounded.Home),
    NavItem("Уроки", Icons.Outlined.CalendarToday, Icons.Rounded.CalendarToday),
    NavItem("Задания", Icons.Outlined.Edit, Icons.Rounded.Edit),
    NavItem("Оценки", Icons.Outlined.Star, Icons.Rounded.Star),
    NavItem("Ещё", Icons.Outlined.Settings, Icons.Rounded.Settings)
)

@Composable
fun FloatingNavBar(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var barWidthPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val itemCount = navItems.size
    val pillWidth = 64.dp
    val pillWidthPx = with(density) { pillWidth.toPx() }

    val targetOffset = if (barWidthPx > 0) {
        ((barWidthPx - pillWidthPx) / 2f + (selectedIndex - (itemCount - 1) / 2f) * (barWidthPx / itemCount.toFloat())).roundToInt()
    } else 0

    val offset by animateDpAsState(
        targetValue = with(density) { targetOffset.toDp() },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "pillOffset"
    )

    Surface(
        modifier = modifier
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .fillMaxWidth()
            .height(76.dp)
            .onSizeChanged { barWidthPx = it.width }
            .shadow(
                elevation = 12.dp,
                shape = RoundedCornerShape(38.dp),
                ambientColor = Color.Black.copy(alpha = 0.25f),
                spotColor = Color.Black.copy(alpha = 0.35f)
            ),
        shape = RoundedCornerShape(38.dp),
        color = Color(0xFF1F2C18),
        tonalElevation = 3.dp
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp)
        ) {
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .offset { IntOffset(offset.roundToPx(), 0) }
                    .size(pillWidth, 32.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF3A5530))
            )

            Row(
                Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                navItems.forEachIndexed { index, item ->
                    val selected = index == selectedIndex
                    val scale by animateFloatAsState(
                        targetValue = if (selected) 1.12f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "iconScale"
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (selected) Color(0xFFE0F5D3) else Color(0xFF9DB295),
                        label = "iconTint"
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onSelect(index) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (selected) item.activeIcon else item.icon,
                            contentDescription = item.label,
                            tint = iconTint,
                            modifier = Modifier
                                .size(22.dp)
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                }
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = item.label,
                            color = iconTint,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}