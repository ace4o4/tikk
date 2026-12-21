package com.tikk.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tikk.app.ui.theme.LocalTikkColors
import dev.chrisbanes.haze.HazeState

@Composable
fun LargeHeaderBlock(
    titleUpper: String,
    subtitle: String,
    collapseFraction: Float,
    trailing: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTikkColors.current
    val scale by animateFloatAsState(
        targetValue = 1f - 0.14f * collapseFraction.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
        label = "largeTitleScale"
    )
    val alpha by animateFloatAsState(
        targetValue = (1f - collapseFraction * 1.4f).coerceIn(0f, 1f),
        label = "largeTitleAlpha"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 32.dp)
            .alpha(alpha)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = titleUpper,
                style = MaterialTheme.typography.displayMedium,
                color = colors.textPrimary
            )
            trailing()
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary
        )
    }
}

@Composable
fun CollapsedGlassTopBar(
    titleUpper: String,
    visible: Boolean,
    hazeState: HazeState?,
    modifier: Modifier = Modifier
) {
    val colors = LocalTikkColors.current
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 24.dp, vertical = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .liquidGlass(
                        hazeState = hazeState,
                        shape = RoundedCornerShape(22.dp),
                        cornerRadius = 22.dp,
                        stronger = true
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = titleUpper,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
            }
        }
    }
}

