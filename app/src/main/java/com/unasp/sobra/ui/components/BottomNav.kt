package com.unasp.sobra.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.unasp.sobra.R
import com.unasp.sobra.ui.perdidinho.rememberReduceMotion
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.Elevation
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraTheme
import com.unasp.sobra.ui.theme.SobraType

/** Altura da pílula da barra flutuante. */
val FloatingBarHeight = 64.dp

/** Margem lateral e inferior da barra flutuante até a borda da tela. */
val FloatingBarHorizontalMargin = 16.dp
val FloatingBarBottomMargin = 12.dp

private val ActivePillWidth = 48.dp
private val ActivePillHeight = 32.dp
private const val TAB_ANIMATION_MS = 200

/** As cinco abas, na ordem do Figma. */
enum class BottomTab(@param:StringRes val label: Int, @param:DrawableRes val icon: Int) {
    Home(R.string.nav_home, R.drawable.ic_home_24),
    Expenses(R.string.nav_expenses, R.drawable.ic_wallet_24),
    Goals(R.string.nav_goals, R.drawable.ic_target_24),
    Simulate(R.string.nav_simulate, R.drawable.ic_chart_line_24),
    Profile(R.string.nav_profile, R.drawable.ic_user_24),
}

/**
 * C1 — Barra de navegação flutuante em pílula (referência R3, Lightyear).
 * Surface, altura 64, raio total, borda 1 e sombra [Elevation.floating]; margem 16 dos lados e
 * 12 embaixo, acima da barra de gestos. Os cinco itens dividem a largura igualmente.
 *
 * Aba ativa: pílula TealLight atrás do ícone (TealDark) + label 11/700 TealDark.
 * Inativa: ícone e label 11/500 em TextSecondary. O fundo anima em 200 ms (sem animação com
 * "reduzir movimento").
 */
@Composable
fun FloatingBottomBar(
    selected: BottomTab,
    onSelect: (BottomTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(
                start = FloatingBarHorizontalMargin,
                end = FloatingBarHorizontalMargin,
                bottom = FloatingBarBottomMargin,
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(FloatingBarHeight)
                .sobraElevation(Elevation.floating, Dimens.RadiusFull)
                .sobraCard(Dimens.RadiusFull)
                // selectableGroup: o TalkBack anuncia "aba 2 de 5".
                .selectableGroup()
                .padding(horizontal = Dimens.Space4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BottomTab.entries.forEach { tab ->
                NavItem(
                    tab = tab,
                    isSelected = tab == selected,
                    onClick = { onSelect(tab) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/**
 * Nome antigo da navegação inferior. Continua funcionando e desenha a [FloatingBottomBar].
 */
@Deprecated("Use FloatingBottomBar", ReplaceWith("FloatingBottomBar(selected, onSelect, modifier)"))
@Composable
fun BottomNav(
    selected: BottomTab,
    onSelect: (BottomTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    FloatingBottomBar(selected = selected, onSelect = onSelect, modifier = modifier)
}

@Composable
private fun NavItem(tab: BottomTab, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val reduceMotion = rememberReduceMotion()
    val spec = if (reduceMotion) snap<Color>() else tween(TAB_ANIMATION_MS)
    val pillColor by animateColorAsState(
        if (isSelected) SobraColors.TealLight else Color.Transparent, spec, label = "tabPill",
    )
    val contentColor by animateColorAsState(
        if (isSelected) SobraColors.TealDark else SobraColors.TextSecondary, spec, label = "tabContent",
    )
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(Dimens.RadiusFull))
            // selectable = clickable que informa "selecionado" ao leitor de tela. Área: 1/5 da barra × 64.
            .selectable(selected = isSelected, role = Role.Tab, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimens.Space2, Alignment.CenterVertically),
    ) {
        Box(
            modifier = Modifier
                .size(ActivePillWidth, ActivePillHeight)
                .clip(RoundedCornerShape(Dimens.RadiusFull))
                .background(pillColor),
            contentAlignment = Alignment.Center,
        ) {
            SobraIcon(tab.icon, tint = contentColor)
        }
        Text(
            text = stringResource(tab.label),
            style = if (isSelected) SobraType.NavLabelActive else SobraType.NavLabel,
            color = contentColor,
            maxLines = 1,
        )
    }
}

@Preview(showBackground = true, widthDp = 402)
@Composable
private fun FloatingBottomBarPreview() {
    SobraTheme { FloatingBottomBar(selected = BottomTab.Home, onSelect = {}) }
}
