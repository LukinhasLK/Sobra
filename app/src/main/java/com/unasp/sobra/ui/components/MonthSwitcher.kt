package com.unasp.sobra.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.unasp.sobra.R
import com.unasp.sobra.ui.format.toMonthYear
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraTheme
import com.unasp.sobra.ui.theme.SobraType
import java.time.YearMonth

private val SwitcherHeight = 48.dp
private val ArrowCircle = 40.dp
private const val DISABLED_ALPHA = 0.3f

/**
 * C2 — Seletor de mês "‹ Outubro 2026 ›" (referência R1, Buddy). Pílula Surface de 48 com borda;
 * setas em círculo de 40 (área de toque 48); o mês em TitleM no centro. Seta desabilitada fica
 * com 30% de opacidade e não responde. O TalkBack anuncia o mês novo ao trocar (liveRegion).
 *
 * @param onLabelClick tocar no mês (ex.: abrir um seletor); `null` = o mês não é clicável.
 */
@Composable
fun MonthSwitcher(
    month: YearMonth,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
    canGoNext: Boolean = true,
    canGoPrevious: Boolean = true,
    onLabelClick: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(SwitcherHeight)
            .sobraCard(Dimens.RadiusFull),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ArrowButton(
            icon = R.drawable.ic_chevron_left_16,
            description = stringResource(R.string.rd_a_month_previous),
            enabled = canGoPrevious,
            onClick = onPrevious,
        )
        val label = month.toMonthYear()
        Box(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = Dimens.MinTouchTarget)
                .clip(RoundedCornerShape(Dimens.RadiusFull))
                .then(
                    if (onLabelClick != null) {
                        Modifier.clickable(
                            onClickLabel = stringResource(R.string.rd_a_month_pick),
                            role = Role.Button,
                            onClick = onLabelClick,
                        )
                    } else {
                        Modifier
                    },
                )
                .semantics { liveRegion = LiveRegionMode.Polite },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                label, style = SobraType.TitleM, color = SobraColors.TextPrimary,
                textAlign = TextAlign.Center, maxLines = 1,
            )
        }
        ArrowButton(
            icon = R.drawable.ic_chevron_right_16,
            description = stringResource(R.string.rd_a_month_next),
            enabled = canGoNext,
            onClick = onNext,
        )
    }
}

@Composable
private fun ArrowButton(@DrawableRes icon: Int, description: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(Dimens.MinTouchTarget)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
            .padding(Dimens.Space4),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(ArrowCircle)
                .alpha(if (enabled) 1f else DISABLED_ALPHA),
            contentAlignment = Alignment.Center,
        ) {
            SobraIcon(icon, tint = SobraColors.TextPrimary)
        }
    }
}

@Preview(showBackground = true, widthDp = 402)
@Composable
private fun MonthSwitcherPreview() {
    SobraTheme {
        MonthSwitcher(
            month = YearMonth.of(2026, 10),
            onPrevious = {},
            onNext = {},
            canGoNext = false,
            modifier = Modifier.padding(Dimens.ScreenMargin),
        )
    }
}
