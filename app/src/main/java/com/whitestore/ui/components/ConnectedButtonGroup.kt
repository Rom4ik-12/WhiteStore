package com.whitestore.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp


/**
 * Shape helper for Material 3 Segmented Folder container pattern (Pixel Settings style):
 * - If single item (count == 1): rounded corners on all 4 corners (cornerOuter)
 * - If top item (index == 0): top corners rounded (cornerOuter), bottom corners subtle (cornerInner)
 * - If bottom item (index == count - 1): top corners subtle (cornerInner), bottom corners rounded (cornerOuter)
 * - If middle item: subtle corners on all 4 corners (cornerInner)
 */
fun segmentedItemShape(
    index: Int,
    count: Int,
    cornerOuter: Dp = 24.dp,
    cornerInner: Dp = 4.dp
): RoundedCornerShape {
    return when {
        count <= 1 -> RoundedCornerShape(cornerOuter)
        index == 0 -> RoundedCornerShape(topStart = cornerOuter, topEnd = cornerOuter, bottomStart = cornerInner, bottomEnd = cornerInner)
        index == count - 1 -> RoundedCornerShape(topStart = cornerInner, topEnd = cornerInner, bottomStart = cornerOuter, bottomEnd = cornerOuter)
        else -> RoundedCornerShape(cornerInner)
    }
}

/**
 * Material 3 SingleChoiceSegmentedButtonRow using official Google Material 3 components.
 * Replaces custom connected group with genuine M3 segmented buttons.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> ConnectedButtonGroup(
    items: List<T>,
    selectedItem: T?,
    onItemSelected: (T) -> Unit,
    labelProvider: (T) -> String,
    modifier: Modifier = Modifier,
    height: Dp = 44.dp,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh
) {
    SingleChoiceSegmentedButtonRow(
        modifier = modifier.fillMaxWidth()
    ) {
        items.forEachIndexed { index, item ->
            val isSelected = item == selectedItem
            SegmentedButton(
                selected = isSelected,
                onClick = { onItemSelected(item) },
                modifier = Modifier,
                shape = SegmentedButtonDefaults.itemShape(index = index, count = items.size),
                icon = {
                    SegmentedButtonDefaults.Icon(active = isSelected)
                },
                label = {
                    Text(
                        text = labelProvider(item),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            )
        }
    }
}

/**
 * Category chip based on official Google Material 3 FilterChip with shape morphing:
 * - Selected chip: 24.dp pill shape
 * - Inactive/Unselected chip: 10.dp shape with smaller corner radius (official M3 Expressive guideline)
 * - Optional count badge
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpressiveConnectedCategoryChip(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    badgeCount: Int? = null
) {
    val cornerRadius by animateDpAsState(
        targetValue = if (isSelected) 24.dp else 10.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "chipCorner"
    )

    FilterChip(
        selected = isSelected,
        onClick = onClick,
        modifier = modifier
            .height(38.dp)
            ,
        shape = RoundedCornerShape(cornerRadius),
        leadingIcon = icon?.let {
            {
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        },
        label = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                )
                if (badgeCount != null && badgeCount > 0) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                                else MaterialTheme.colorScheme.surfaceContainerHighest
                            )
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = badgeCount.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) MaterialTheme.colorScheme.onSurface
                                   else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        border = null
    )
}
