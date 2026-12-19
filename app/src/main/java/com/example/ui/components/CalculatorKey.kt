package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalCalculatorColors
import com.example.ui.theme.SpaceGroteskFontFamily

enum class CalculatorKeyStyle {
    DIGIT,
    UTILITY,
    OPERATOR,
    EQUALS,
}

@Composable
fun CalculatorKey(
    label: String,
    contentDescription: String,
    style: CalculatorKeyStyle,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    isActive: Boolean = false,
) {
    val colors = LocalCalculatorColors.current
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh,
        ),
        label = "key_scale",
    )

    val targetContainer = when (style) {
        CalculatorKeyStyle.DIGIT -> colors.keyDigit
        CalculatorKeyStyle.UTILITY -> colors.keyUtility
        CalculatorKeyStyle.OPERATOR -> if (isActive) colors.keyOperatorActive else colors.keyOperator
        CalculatorKeyStyle.EQUALS -> colors.keyEquals
    }

    val targetContent = when (style) {
        CalculatorKeyStyle.DIGIT -> colors.keyDigitContent
        CalculatorKeyStyle.UTILITY -> colors.keyUtilityContent
        CalculatorKeyStyle.OPERATOR -> if (isActive) colors.keyOperatorActiveContent else colors.keyOperatorContent
        CalculatorKeyStyle.EQUALS -> colors.keyEqualsContent
    }

    val containerColor by animateColorAsState(
        targetValue = targetContainer,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "key_bg",
    )

    val contentColor by animateColorAsState(
        targetValue = targetContent,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "key_fg",
    )

    val border = if (style == CalculatorKeyStyle.DIGIT) {
        BorderStroke(1.dp, colors.keyDigitBorder)
    } else {
        null
    }

    val shape = RoundedCornerShape(24.dp)

    Surface(
        onClick = {
            haptics.performHapticFeedback(
                if (style == CalculatorKeyStyle.EQUALS || style == CalculatorKeyStyle.UTILITY) {
                    HapticFeedbackType.LongPress
                } else {
                    HapticFeedbackType.TextHandleMove
                }
            )
            onClick()
        },
        modifier = modifier
            .scale(scale)
            .testTag(testTag)
            .semantics {
                this.contentDescription = contentDescription
                this.role = Role.Button
            },
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        border = border,
        shadowElevation = if (style == CalculatorKeyStyle.DIGIT && !colors.isDark) 1.dp else 0.dp,
        interactionSource = interactionSource,
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.scale(1.05f),
                )
            } else {
                val fontSize = when (style) {
                    CalculatorKeyStyle.OPERATOR, CalculatorKeyStyle.EQUALS -> 30.sp
                    CalculatorKeyStyle.UTILITY -> 21.sp
                    CalculatorKeyStyle.DIGIT -> 27.sp
                }
                val fontWeight = when (style) {
                    CalculatorKeyStyle.OPERATOR, CalculatorKeyStyle.EQUALS -> FontWeight.Medium
                    CalculatorKeyStyle.UTILITY -> FontWeight.SemiBold
                    CalculatorKeyStyle.DIGIT -> FontWeight.Medium
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = SpaceGroteskFontFamily,
                        fontSize = fontSize,
                        fontWeight = fontWeight,
                        fontFeatureSettings = "tnum",
                    ),
                    color = contentColor,
                    maxLines = 1,
                )
            }
        }
    }
}
