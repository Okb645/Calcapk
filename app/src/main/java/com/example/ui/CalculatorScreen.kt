package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.calculator.CalculatorUiState
import com.example.calculator.CalculatorViewModel
import com.example.calculator.ErrorType
import com.example.calculator.Operator
import com.example.ui.components.CalculatorKey
import com.example.ui.components.CalculatorKeyStyle
import com.example.ui.components.HistoryBottomSheet
import com.example.ui.theme.LocalCalculatorColors
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlinx.coroutines.launch

@Composable
fun CalculatorScreen(
    viewModel: CalculatorViewModel,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = LocalCalculatorColors.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current
    var showHistory by rememberSaveable { mutableStateOf(false) }

    val copiedTemplate = stringResource(R.string.copied_to_clipboard)
    val copyToClipboard: (String) -> Unit = { value ->
        if (value.isNotEmpty() && state.error == null) {
            clipboardManager.setText(AnnotatedString(value))
            coroutineScope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(String.format(copiedTemplate, value))
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .padding(innerPadding),
            contentAlignment = Alignment.Center,
        ) {
            val isLandscapeWide = maxWidth > maxHeight && maxWidth >= 600.dp

            if (isLandscapeWide) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxHeight(),
                    ) {
                        CalculatorTopBar(
                            hasHistory = state.history.isNotEmpty(),
                            isDarkTheme = isDarkTheme,
                            onHistoryClick = { showHistory = true },
                            onToggleTheme = { viewModel.onToggleTheme(isDarkTheme) },
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        DisplayArea(
                            state = state,
                            onCopyValue = copyToClipboard,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    KeypadGrid(
                        activeOperator = state.activeOperator,
                        onDigit = viewModel::onDigit,
                        onDecimal = viewModel::onDecimal,
                        onOperator = viewModel::onOperator,
                        onPercent = viewModel::onPercent,
                        onToggleSign = viewModel::onToggleSign,
                        onBackspace = viewModel::onBackspace,
                        onClearAll = viewModel::onClearAll,
                        onEquals = viewModel::onEquals,
                        modifier = Modifier
                            .weight(1.05f)
                            .fillMaxHeight(),
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .fillMaxSize()
                        .padding(horizontal = 16.dp)
                        .padding(top = 8.dp, bottom = 16.dp),
                ) {
                    CalculatorTopBar(
                        hasHistory = state.history.isNotEmpty(),
                        isDarkTheme = isDarkTheme,
                        onHistoryClick = { showHistory = true },
                        onToggleTheme = { viewModel.onToggleTheme(isDarkTheme) },
                    )

                    DisplayArea(
                        state = state,
                        onCopyValue = copyToClipboard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(0.36f)
                            .padding(horizontal = 8.dp),
                    )

                    HorizontalDivider(
                        color = colors.divider,
                        thickness = 1.dp,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 14.dp),
                    )

                    KeypadGrid(
                        activeOperator = state.activeOperator,
                        onDigit = viewModel::onDigit,
                        onDecimal = viewModel::onDecimal,
                        onOperator = viewModel::onOperator,
                        onPercent = viewModel::onPercent,
                        onToggleSign = viewModel::onToggleSign,
                        onBackspace = viewModel::onBackspace,
                        onClearAll = viewModel::onClearAll,
                        onEquals = viewModel::onEquals,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(0.64f),
                    )
                }
            }
        }
    }

    if (showHistory) {
        HistoryBottomSheet(
            history = state.history,
            onSelectEntry = { entry ->
                viewModel.onHistoryItemSelected(entry)
                showHistory = false
            },
            onClearHistory = viewModel::onClearHistory,
            onDismiss = { showHistory = false },
        )
    }
}

@Composable
private fun CalculatorTopBar(
    hasHistory: Boolean,
    isDarkTheme: Boolean,
    onHistoryClick: () -> Unit,
    onToggleTheme: () -> Unit,
) {
    val colors = LocalCalculatorColors.current
    val historyDesc = stringResource(R.string.cd_history)
    val themeDesc = stringResource(R.string.cd_toggle_theme)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        IconButton(
            onClick = onHistoryClick,
            modifier = Modifier
                .testTag("history_button")
                .semantics { contentDescription = historyDesc },
        ) {
            Box {
                Icon(
                    imageVector = Icons.Outlined.History,
                    contentDescription = null,
                    tint = colors.displaySecondary,
                    modifier = Modifier.size(24.dp),
                )
                if (hasHistory) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(colors.keyEquals),
                    )
                }
            }
        }

        IconButton(
            onClick = onToggleTheme,
            modifier = Modifier
                .testTag("theme_toggle_button")
                .semantics { contentDescription = themeDesc },
        ) {
            Icon(
                imageVector = if (isDarkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                contentDescription = null,
                tint = colors.displaySecondary,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun DisplayArea(
    state: CalculatorUiState,
    onCopyValue: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalCalculatorColors.current
    val scrollState = rememberScrollState()
    val copyHint = stringResource(R.string.cd_copy_result)

    val errorText = when (state.error) {
        ErrorType.DIVIDE_BY_ZERO -> stringResource(R.string.error_divide_by_zero)
        ErrorType.INVALID -> stringResource(R.string.error_invalid)
        null -> null
    }

    val shownPrimary = errorText ?: state.primaryDisplay
    val primaryFontSize = remember(shownPrimary, state.error) {
        when {
            state.error != null -> 36.sp
            else -> calculateDisplayFontSize(shownPrimary)
        }
    }

    // Keep the end (most recently typed digits) visible when expressions overflow horizontally
    LaunchedEffect(shownPrimary) {
        scrollState.scrollTo(scrollState.maxValue)
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Bottom,
        horizontalAlignment = Alignment.End,
    ) {
        // Upper expression / previous equation line
        AnimatedContent(
            targetState = state.formattedExpression,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "expr_line",
        ) { expr ->
            Text(
                text = expr,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = 22.sp,
                    fontFeatureSettings = "tnum",
                ),
                color = colors.displaySecondary,
                textAlign = TextAlign.End,
                maxLines = 1,
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .testTag("expression_display"),
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Main numeric display (tap to copy)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(enabled = state.error == null) { onCopyValue(shownPrimary) }
                .padding(vertical = 4.dp)
                .semantics { contentDescription = copyHint },
            contentAlignment = Alignment.CenterEnd,
        ) {
            Text(
                text = shownPrimary,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = primaryFontSize,
                    lineHeight = primaryFontSize * 1.1f,
                    fontWeight = if (state.error != null) FontWeight.Medium else FontWeight.Medium,
                    letterSpacing = (-1.5).sp,
                    fontFeatureSettings = "tnum",
                ),
                color = if (state.error != null) colors.error else colors.displayPrimary,
                textAlign = TextAlign.End,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .horizontalScroll(scrollState)
                    .testTag("primary_display"),
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Live preview line (reserved height prevents layout jitter)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp),
            contentAlignment = Alignment.CenterEnd,
        ) {
            Text(
                text = if (state.previewDisplay.isNotEmpty() && state.error == null) {
                    "= ${state.previewDisplay}"
                } else {
                    ""
                },
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = 24.sp,
                    fontFeatureSettings = "tnum",
                ),
                color = colors.displaySecondary,
                textAlign = TextAlign.End,
                maxLines = 1,
                modifier = Modifier.testTag("preview_display"),
            )
        }
    }
}

@Composable
private fun KeypadGrid(
    activeOperator: Operator?,
    onDigit: (Char) -> Unit,
    onDecimal: () -> Unit,
    onOperator: (Operator) -> Unit,
    onPercent: () -> Unit,
    onToggleSign: () -> Unit,
    onBackspace: () -> Unit,
    onClearAll: () -> Unit,
    onEquals: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val gap = 12.dp

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        // Row 1: AC, Backspace, %, ÷
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            CalculatorKey(
                label = stringResource(R.string.key_ac),
                contentDescription = stringResource(R.string.cd_clear_all),
                style = CalculatorKeyStyle.UTILITY,
                testTag = "key_ac",
                onClick = onClearAll,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            CalculatorKey(
                label = "",
                contentDescription = stringResource(R.string.cd_backspace),
                style = CalculatorKeyStyle.UTILITY,
                testTag = "key_backspace",
                icon = Icons.AutoMirrored.Outlined.Backspace,
                onClick = onBackspace,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            CalculatorKey(
                label = stringResource(R.string.key_percent),
                contentDescription = stringResource(R.string.cd_percent),
                style = CalculatorKeyStyle.UTILITY,
                testTag = "key_percent",
                onClick = onPercent,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            CalculatorKey(
                label = stringResource(R.string.key_divide),
                contentDescription = stringResource(R.string.cd_divide),
                style = CalculatorKeyStyle.OPERATOR,
                isActive = activeOperator == Operator.DIVIDE,
                testTag = "key_divide",
                onClick = { onOperator(Operator.DIVIDE) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }

        // Row 2: 7, 8, 9, ×
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            listOf('7', '8', '9').forEach { d ->
                CalculatorKey(
                    label = d.toString(),
                    contentDescription = d.toString(),
                    style = CalculatorKeyStyle.DIGIT,
                    testTag = "key_$d",
                    onClick = { onDigit(d) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
            }
            CalculatorKey(
                label = stringResource(R.string.key_multiply),
                contentDescription = stringResource(R.string.cd_multiply),
                style = CalculatorKeyStyle.OPERATOR,
                isActive = activeOperator == Operator.MULTIPLY,
                testTag = "key_multiply",
                onClick = { onOperator(Operator.MULTIPLY) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }

        // Row 3: 4, 5, 6, −
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            listOf('4', '5', '6').forEach { d ->
                CalculatorKey(
                    label = d.toString(),
                    contentDescription = d.toString(),
                    style = CalculatorKeyStyle.DIGIT,
                    testTag = "key_$d",
                    onClick = { onDigit(d) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
            }
            CalculatorKey(
                label = stringResource(R.string.key_subtract),
                contentDescription = stringResource(R.string.cd_subtract),
                style = CalculatorKeyStyle.OPERATOR,
                isActive = activeOperator == Operator.SUBTRACT,
                testTag = "key_subtract",
                onClick = { onOperator(Operator.SUBTRACT) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }

        // Row 4: 1, 2, 3, +
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            listOf('1', '2', '3').forEach { d ->
                CalculatorKey(
                    label = d.toString(),
                    contentDescription = d.toString(),
                    style = CalculatorKeyStyle.DIGIT,
                    testTag = "key_$d",
                    onClick = { onDigit(d) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
            }
            CalculatorKey(
                label = stringResource(R.string.key_add),
                contentDescription = stringResource(R.string.cd_add),
                style = CalculatorKeyStyle.OPERATOR,
                isActive = activeOperator == Operator.ADD,
                testTag = "key_add",
                onClick = { onOperator(Operator.ADD) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }

        // Row 5: ±, 0, ., =
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            CalculatorKey(
                label = stringResource(R.string.key_negate),
                contentDescription = stringResource(R.string.cd_negate),
                style = CalculatorKeyStyle.DIGIT,
                testTag = "key_negate",
                onClick = onToggleSign,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            CalculatorKey(
                label = "0",
                contentDescription = "0",
                style = CalculatorKeyStyle.DIGIT,
                testTag = "key_0",
                onClick = { onDigit('0') },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            CalculatorKey(
                label = stringResource(R.string.key_decimal),
                contentDescription = stringResource(R.string.cd_decimal),
                style = CalculatorKeyStyle.DIGIT,
                testTag = "key_decimal",
                onClick = onDecimal,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            CalculatorKey(
                label = stringResource(R.string.key_equals),
                contentDescription = stringResource(R.string.cd_equals),
                style = CalculatorKeyStyle.EQUALS,
                testTag = "key_equals",
                onClick = onEquals,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }
    }
}

private fun calculateDisplayFontSize(text: String): TextUnit {
    val len = text.length
    return when {
        len <= 7 -> 68.sp
        len <= 9 -> 56.sp
        len <= 11 -> 46.sp
        len <= 14 -> 38.sp
        else -> 32.sp
    }
}
