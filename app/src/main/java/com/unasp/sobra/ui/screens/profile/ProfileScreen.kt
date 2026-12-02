package com.unasp.sobra.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.unasp.sobra.R
import com.unasp.sobra.data.DemoData
import com.unasp.sobra.ui.components.BottomTab
import com.unasp.sobra.ui.components.SobraIcon
import com.unasp.sobra.ui.components.SobraScreen
import com.unasp.sobra.ui.components.SobraSwitch
import com.unasp.sobra.ui.components.TitleHeader
import com.unasp.sobra.ui.components.figmaShadow
import com.unasp.sobra.ui.components.sobraCard
import com.unasp.sobra.ui.perdidinho.PerdidinhoStyleSheet
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraTheme
import com.unasp.sobra.ui.theme.manrope

private val AvatarSize = 72.dp
private val AvatarShadowBlur = 12.dp
private val AvatarShadowOffsetY = 4.dp
private val RowHeight = 52.dp
private val SwitchRowHeight = 64.dp // 56 no Figma; +8 para caber a legenda

private val Initials = manrope(24, FontWeight.W800)
private val UserName = manrope(18, FontWeight.W700)
private val UserEmail = manrope(13, FontWeight.W400)
private val RowText = manrope(15, FontWeight.W500)
private val RowSubtitle = manrope(12, FontWeight.W400)

/** 19 Perfil (+ atalhos "Cartão ideal" e "Onde investir", que não estão no Figma). Rolável: os 897 do frame do Figma são o conteúdo crescendo. */
@Composable
fun ProfileScreen(
    initials: String,
    name: String,
    email: String,
    notificationsEnabled: Boolean,
    onNotificationsChange: (Boolean) -> Unit,
    onCardAdvisorClick: () -> Unit,
    onInvestClick: () -> Unit,
    onPersonalDataClick: () -> Unit,
    onSecurityClick: () -> Unit,
    onAboutClick: () -> Unit,
    onTermsClick: () -> Unit,
    onLogout: () -> Unit,
    onTabSelected: (BottomTab) -> Unit,
    modifier: Modifier = Modifier,
    perdidinhoEnabled: Boolean = true,
    onPerdidinhoChange: (Boolean) -> Unit = {},
    // Abre a configuração inicial já preenchida para corrigir a renda ou as estimativas.
    onBudgetClick: () -> Unit = {},
    // Conquistas do Perdidinho: quantas foram ganhas e o total (para a legenda "X de 8").
    achievementsUnlocked: Int = 0,
    achievementsTotal: Int = 0,
    onAchievementsClick: () -> Unit = {},
    // Resumos dos meses anteriores (tela "Resumo do mês", com seletor de mês).
    onSummariesClick: () -> Unit = {},
    // Exclusão da conta (exigência do Google Play): abre a confirmação com senha.
    onDeleteAccountClick: () -> Unit = {},
) {
    // Folha de fantasia e personalidade do Perdidinho (rememberSaveable: sobrevive a girar a tela).
    var showStyleSheet by rememberSaveable { mutableStateOf(false) }
    if (showStyleSheet) PerdidinhoStyleSheet(onDismiss = { showStyleSheet = false })

    SobraScreen(modifier = modifier, bottomTab = BottomTab.Profile, onTabSelected = onTabSelected) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
            TitleHeader(stringResource(R.string.profile_title))

            // Usuário: padding 24, gap 16, centralizado.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Dimens.Space24),
                verticalArrangement = Arrangement.spacedBy(Dimens.Space16),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(AvatarSize)
                        .figmaShadow(SobraColors.TealShadow, AvatarShadowBlur, AvatarShadowOffsetY, AvatarSize / 2)
                        .clip(CircleShape)
                        .background(SobraColors.TealDark), // fundo das iniciais (texto branco)
                    contentAlignment = Alignment.Center,
                ) {
                    Text(initials, style = Initials, color = SobraColors.OnTeal)
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(Dimens.Space4),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(name, style = UserName, color = SobraColors.TextPrimary)
                    Text(email, style = UserEmail, color = SobraColors.TextSecondary)
                }
            }

            // Cards com gap 16.
            Column(
                modifier = Modifier.padding(
                    start = Dimens.ScreenMargin, end = Dimens.ScreenMargin,
                    bottom = Dimens.ListBottomReserve, // espaço para rolar "Sair da conta" acima do Perdidinho
                ),
                verticalArrangement = Arrangement.spacedBy(Dimens.Space16),
            ) {
                // Fora do Figma: atalhos para "Cartão ideal" e "Onde investir".
                SettingsCard {
                    SettingsRow(
                        text = stringResource(R.string.profile_card_advisor),
                        onClick = onCardAdvisorClick,
                        textColor = SobraColors.Teal,
                    )
                    SettingsRow(
                        text = stringResource(R.string.profile_invest_advisor),
                        onClick = onInvestClick,
                        textColor = SobraColors.Teal,
                    )
                    SettingsRow(
                        text = stringResource(R.string.profile_summaries),
                        subtitle = stringResource(R.string.profile_summaries_hint),
                        onClick = onSummariesClick,
                        textColor = SobraColors.Teal,
                        height = SwitchRowHeight,
                        showDivider = false,
                    )
                }
                SettingsCard {
                    SettingsRow(stringResource(R.string.profile_personal_data), onPersonalDataClick)
                    SettingsRow(stringResource(R.string.profile_security), onSecurityClick)
                    SettingsRow(stringResource(R.string.profile_budget), onBudgetClick)
                    SettingsRow(
                        text = stringResource(R.string.profile_notifications),
                        subtitle = stringResource(R.string.profile_notifications_hint),
                        onClick = { onNotificationsChange(!notificationsEnabled) },
                        height = SwitchRowHeight,
                        trailing = { SobraSwitch(notificationsEnabled, onNotificationsChange) },
                    )
                    // Liga/desliga o Perdidinho (o mascote guia avisa que dá para desligar aqui).
                    SettingsRow(
                        text = stringResource(R.string.perdidinho_name),
                        subtitle = stringResource(R.string.profile_perdidinho_hint),
                        onClick = { onPerdidinhoChange(!perdidinhoEnabled) },
                        height = SwitchRowHeight,
                        trailing = { SobraSwitch(perdidinhoEnabled, onPerdidinhoChange) },
                    )
                    // Fantasia e jeito de falar do Perdidinho (abre uma folha, sem rota nova).
                    SettingsRow(
                        text = stringResource(R.string.profile_perdidinho_style),
                        subtitle = stringResource(R.string.profile_perdidinho_style_hint),
                        onClick = { showStyleSheet = true },
                        height = SwitchRowHeight,
                    )
                    // Abre a tela de Conquistas (o que o Perdidinho já comemorou com a pessoa).
                    SettingsRow(
                        text = stringResource(R.string.profile_achievements),
                        subtitle = stringResource(R.string.achievements_count_short, achievementsUnlocked, achievementsTotal),
                        onClick = onAchievementsClick,
                        height = SwitchRowHeight,
                        showDivider = false,
                    )
                }
                SettingsCard {
                    SettingsRow(stringResource(R.string.profile_about), onAboutClick)
                    SettingsRow(stringResource(R.string.profile_terms), onTermsClick, showDivider = false)
                }
                SettingsCard {
                    // A linha tem 52 de altura. O espaço vazio de 100×100 que existe no Figma
                    // nesta linha é uma anomalia do arquivo e NÃO é reproduzido.
                    SettingsRow(
                        text = stringResource(R.string.profile_logout),
                        onClick = onLogout,
                        textColor = SobraColors.Red,
                        trailing = {},
                    )
                    // Última linha: ação mais grave do app, longe dos toques do dia a dia.
                    SettingsRow(
                        text = stringResource(R.string.profile_delete_account),
                        onClick = onDeleteAccountClick,
                        textColor = SobraColors.Red,
                        showDivider = false,
                        trailing = {},
                    )
                }
            }
        }
    }
}

/** Card de configurações: padding 16, raio 20, borda 1. */
@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .sobraCard(Dimens.Radius20)
            .padding(Dimens.Space16),
        content = content,
    )
}

/**
 * Linha de configuração: 52 de altura, texto 15/500, chevron 16 à direita (por padrão) e
 * separador de 1 embaixo, exceto na última linha do card.
 */
@Composable
private fun SettingsRow(
    text: String,
    onClick: () -> Unit,
    height: Dp = RowHeight,
    subtitle: String? = null,
    textColor: Color = SobraColors.TextPrimary,
    showDivider: Boolean = true,
    trailing: @Composable () -> Unit = { SobraIcon(R.drawable.ic_chevron_right_16, tint = SobraColors.TextSecondary) },
) {
    val dividerColor = SobraColors.Border
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clickable(role = Role.Button, onClick = onClick)
            // O separador faz parte da linha (por isso 3 linhas somam exatamente 52+52+56):
            // é desenhado por dentro, na borda inferior.
            .drawBehind {
                if (showDivider) {
                    val stroke = Dimens.BorderWidth.toPx()
                    val y = size.height - stroke / 2
                    drawLine(dividerColor, Offset(0f, y), Offset(size.width, y), stroke)
                }
            },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.Space2)) {
            Text(text, style = RowText, color = textColor)
            // Explica o que a opção faz (ex.: o interruptor de notificações).
            if (subtitle != null) Text(subtitle, style = RowSubtitle, color = SobraColors.TextSecondary)
        }
        trailing()
    }
}

@Preview(widthDp = 402, heightDp = 897)
@Composable
private fun ProfileScreenPreview() {
    SobraTheme {
        ProfileScreen(
            initials = DemoData.USER_INITIALS, name = DemoData.USER_FULL_NAME, email = DemoData.USER_EMAIL,
            notificationsEnabled = true, onNotificationsChange = {}, onCardAdvisorClick = {}, onInvestClick = {},
            onPersonalDataClick = {}, onSecurityClick = {}, onAboutClick = {}, onTermsClick = {},
            onLogout = {}, onTabSelected = {},
            achievementsUnlocked = 3, achievementsTotal = 8,
        )
    }
}
