package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.example.data.local.TransactionType
import com.example.ui.TransactionWithCategory
import com.example.ui.theme.CategoryIcons
import com.example.ui.theme.LocalFinanceColors
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils

@Composable
fun TwoToneAmountText(
    amount: Double,
    currencyCode: String,
    style: TextStyle,
    primaryColor: Color,
    modifier: Modifier = Modifier,
    secondaryColor: Color = primaryColor.copy(alpha = 0.48f),
    alwaysShowDecimals: Boolean = true,
    maxLines: Int = 1
) {
    val parts = CurrencyFormatter.formatParts(
        amount = amount,
        currencyCode = currencyCode,
        alwaysShowDecimals = alwaysShowDecimals
    )
    val annotated = buildAnnotatedString {
        withStyle(SpanStyle(color = primaryColor)) {
            append(parts.primaryPart)
        }
        if (parts.fractionPart.isNotEmpty()) {
            withStyle(SpanStyle(color = secondaryColor)) {
                append(parts.fractionPart)
            }
        }
        if (parts.suffixPart.isNotEmpty()) {
            withStyle(SpanStyle(color = secondaryColor)) {
                append(parts.suffixPart)
            }
        }
    }
    Text(
        text = annotated,
        style = style,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

@Composable
fun CalmCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable () -> Unit
) {
    val financeColors = LocalFinanceColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) 0.985f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "card_press_scale"
    )

    Surface(
        modifier = modifier
            .scale(scale)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.material3.ripple(),
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            ),
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, financeColors.cardBorder.copy(alpha = 0.55f))
    ) {
        content()
    }
}

@Composable
fun BudgetProgressBar(
    ratio: Float,
    modifier: Modifier = Modifier,
    heightDp: Int = 8
) {
    val financeColors = LocalFinanceColors.current
    val clamped = ratio.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(durationMillis = 450),
        label = "budget_bar_progress"
    )

    val barColor by animateColorAsState(
        targetValue = when {
            ratio >= 1f -> financeColors.overspend
            ratio >= 0.8f -> financeColors.warning
            else -> MaterialTheme.colorScheme.primary
        },
        animationSpec = tween(durationMillis = 300),
        label = "budget_bar_color"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(animatedProgress)
                .clip(RoundedCornerShape(50))
                .background(barColor)
        )
    }
}

@Composable
fun SwipeableTransactionRow(
    item: TransactionWithCategory,
    currencyCode: String,
    onTap: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            value == SwipeToDismissBoxValue.EndToStart
        }
    )

    LaunchedEffect(dismissState.currentValue) {
        if (dismissState.currentValue == SwipeToDismissBoxValue.EndToStart) {
            onDelete()
            dismissState.snapTo(SwipeToDismissBoxValue.Settled)
        }
    }

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            val isSwiping = runCatching { kotlin.math.abs(dismissState.requireOffset()) > 0.5f }
                .getOrDefault(false)
            if (isSwiping) Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(20.dp))
                    .background(financeColors.overspend)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Delete",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete transaction",
                        tint = Color.White
                    )
                }
            }
        }
    ) {
        Surface(color = MaterialTheme.colorScheme.background) {
            TransactionRowCard(
                item = item,
                currencyCode = currencyCode,
                onTap = onTap
            )
        }
    }
}

@Composable
fun TransactionRowCard(
    item: TransactionWithCategory,
    currencyCode: String,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val tx = item.transaction
    val cat = item.category
    val isIncome = tx.type == TransactionType.INCOME
    val isTransfer = tx.type == TransactionType.TRANSFER
    val isDebt = tx.type == TransactionType.DEBT_IN || tx.type == TransactionType.DEBT_OUT
    val isIncoming = isIncome || tx.type == TransactionType.DEBT_IN

    val fromIconKey = when {
        isTransfer -> item.account?.iconKey ?: "cash"
        isIncome -> cat?.iconKey ?: "salary"
        else -> item.account?.iconKey ?: "cash"
    }
    val fromColor = when {
        isTransfer -> CategoryIcons.colorFor(item.account?.colorHex ?: 0xFF0F766E)
        isIncome -> CategoryIcons.colorFor(cat?.colorHex ?: 0xFF1B8A5A)
        else -> CategoryIcons.colorFor(item.account?.colorHex ?: 0xFF0F766E)
    }
    val toIconKey = when {
        isTransfer -> item.toAccount?.iconKey ?: "savings"
        isIncome -> item.account?.iconKey ?: "cash"
        else -> cat?.iconKey ?: "other"
    }
    val toColor = when {
        isTransfer -> CategoryIcons.colorFor(item.toAccount?.colorHex ?: 0xFF3D7A9E)
        isIncome -> CategoryIcons.colorFor(item.account?.colorHex ?: 0xFF0F766E)
        else -> CategoryIcons.colorFor(cat?.colorHex ?: 0xFFE07A5F)
    }

    val titleText = when {
        isDebt -> tx.note
        isTransfer -> "${item.account?.name ?: "Account"} → ${item.toAccount?.name ?: "Account"}"
        isIncome -> "${cat?.name ?: "Income"}${item.account?.let { " → ${it.name}" } ?: ""}"
        tx.note.isNotBlank() -> tx.note
        else -> "${item.account?.let { "${it.name} → " } ?: ""}${cat?.name ?: "Other"}"
    }

    Column(
        modifier = modifier.fillMaxWidth().testTag("transaction_item_${tx.id}").clickable(onClick = onTap)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Overlapping twin circular icons (From + To) matching reference design
            Box(
                modifier = Modifier.width(58.dp).height(38.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(financeColors.circleTileBg)
                        .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    FinanceGlyph(fromIconKey, if (isIncome) cat?.name ?: "Income" else item.account?.name ?: "Account", Modifier.size(32.dp))
                }
                Box(
                    modifier = Modifier
                        .offset(x = 22.dp)
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .background(financeColors.circleTileBg.copy(alpha = 0.65f))
                        .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    FinanceGlyph(toIconKey, if (isTransfer) item.toAccount?.name ?: "Account" else if (isIncome) item.account?.name ?: "Account" else cat?.name ?: "Other", Modifier.size(32.dp))
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitle = buildString {
                    if (isDebt) {
                        item.account?.let { append(it.name); append(" • ") }
                    } else if (!isIncome && !isTransfer && tx.note.isNotBlank()) {
                        append(cat?.name ?: "Other")
                        item.account?.let { append(" • "); append(it.name) }
                        append(" • ")
                    } else if (tx.note.isNotBlank()) {
                        append(tx.note)
                        append(" • ")
                    }
                      if (tx.subcategory.isNotBlank()) {
                          append(tx.subcategory)
                          append(" • ")
                      }
                    append(DateUtils.formatTransactionDate(tx.dateEpochDay))
                    tx.timeMinutes?.let { append(" • "); append(DateUtils.formatTimeMinutes(it)) }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            val amountText = if (isTransfer) {
                CurrencyFormatter.format(tx.amount, currencyCode)
            } else {
                CurrencyFormatter.format(
                    amount = tx.amount,
                    currencyCode = currencyCode,
                    showSign = true,
                    isIncome = isIncoming
                )
            }
            Text(
                text = amountText,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                color = when {
                    isIncoming -> financeColors.income
                    isTransfer -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )
        }
        androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = .16f))
    }
}
