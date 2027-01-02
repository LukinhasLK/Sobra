package com.unasp.sobra.ui.screens.profile

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.unasp.sobra.R
import com.unasp.sobra.data.DemoData
import com.unasp.sobra.ui.components.BottomTab
import com.unasp.sobra.ui.components.DaySectionHeader
import com.unasp.sobra.ui.components.LocalBottomBarReserve
import com.unasp.sobra.ui.components.SectionCard
import com.unasp.sobra.ui.components.SectionDivider
import com.unasp.sobra.ui.components.SobraIcon
import com.unasp.sobra.ui.components.SobraScreen
import com.unasp.sobra.ui.components.SobraSwitch
import com.unasp.sobra.ui.components.StatTile
import com.unasp.sobra.ui.components.TitleHeader
import com.unasp.sobra.ui.components.sobraElevation
import com.unasp.sobra.ui.perdidinho.PerdidinhoStyleSheet
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.Elevation
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraTheme
import com.unasp.sobra.ui.theme.SobraType
import com.unasp.sobra.ui.theme.Spacing
import com.unasp.sobra.ui.theme.manrope

private val AvatarSize = 88.dp
private val AvatarRing = 3.dp
private val AvatarGap = 3.dp // respiro branco entre o anel e o círculo das iniciais
private val RowHeight = 56.dp
private val RowIconBox = 36.dp
private val RowIconSize = 20.dp

private val Initials = manrope(28, FontWeight.W800)

/**
 * 19 Perfil — redesign v2 (pacote C, proposta 3.11). Topo centrado (avatar com anel Teal, nome e
 * e-mail), dois tiles (Conquistas e Perdidinho) e as opções agrupadas em FINANÇAS, PERDIDINHO e
 * CONTA. A lista passa por baixo da barra flutuante e termina com o espaço reservado para ela.
 */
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

    SobraScreen(
        modifier = modifier,
        bottomTab = BottomTab.Profile,
        onTabSelected = onTabSelected,
        drawBehindBar = true,
    ) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
            TitleHeader(stringResource(R.string.profile_title))
            ProfileHeader(initials = initials, name = name, email = email)

            // Tiles: o que o Perdidinho já comemorou e como ele está (ligado/desligado).
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Dimens.ScreenMargin),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                StatTile(
                    label = stringResource(R.string.profile_achievements),
                    value = stringResource(R.string.achievements_count_short, achievementsUnlocked, achievementsTotal),
                    icon = R.drawable.ic_rd_c_trophy_20,
                    tint = SobraColors.Amber,
                    modifier = Modifier.weight(1f),
                    onClick = onAchievementsClick,
                )
                StatTile(
                    label = stringResource(R.string.perdidinho_name),
                    value = stringResource(if (perdidinhoEnabled) R.string.rd_c_profile_on else R.string.rd_c_profile_off),
                    icon = R.drawable.ic_rd_c_palette_20,
                    tint = SobraColors.Teal,
                    modifier = Modifier.weight(1f),
                    onClick = { showStyleSheet = true },
                )
            }

            Column(modifier = Modifier.padding(horizontal = Dimens.ScreenMargin)) {
                DaySectionHeader(stringResource(R.string.rd_c_profile_section_finances))
                SectionCard {
                    SettingsRow(
                        icon = R.drawable.ic_wallet_24,
                        text = stringResource(R.string.profile_budget),
                        onClick = onBudgetClick,
                    )
                    SectionDivider()
                    SettingsRow(
                        icon = R.drawable.ic_rd_c_credit_card_20,
                        text = stringResource(R.string.profile_card_advisor),
                        onClick = onCardAdvisorClick,
                    )
                    SectionDivider()
                    SettingsRow(
                        icon = R.drawable.ic_chart_line_24,
                        text = stringResource(R.string.profile_invest_advisor),
                        onClick = onInvestClick,
                    )
                    SectionDivider()
                    SettingsRow(
                        icon = R.drawable.ic_trending_up_20,
                        text = stringResource(R.string.profile_summaries),
                        subtitle = stringResource(R.string.profile_summaries_hint),
                        onClick = onSummariesClick,
                    )
                }

                DaySectionHeader(stringResource(R.string.rd_c_profile_section_perdidinho))
                SectionCard {
                    // Liga/desliga o Perdidinho (o mascote guia avisa que dá para desligar aqui).
                    SwitchSettingsRow(
                        icon = R.drawable.ic_sparkles_32,
                        text = stringResource(R.string.perdidinho_name),
                        subtitle = stringResource(R.string.profile_perdidinho_hint),
                        checked = perdidinhoEnabled,
                        onCheckedChange = onPerdidinhoChange,
                    )
                    SectionDivider()
                    // Fantasia e jeito de falar do Perdidinho (abre uma folha, sem rota nova).
                    SettingsRow(
                        icon = R.drawable.ic_rd_c_palette_20,
                        text = stringResource(R.string.profile_perdidinho_style),
                        subtitle = stringResource(R.string.profile_perdidinho_style_hint),
                        onClick = { showStyleSheet = true },
                    )
                    SectionDivider()
                    SettingsRow(
                        icon = R.drawable.ic_rd_c_trophy_20,
                        text = stringResource(R.string.profile_achievements),
                        subtitle = stringResource(R.string.achievements_count_short, achievementsUnlocked, achievementsTotal),
                        onClick = onAchievementsClick,
                    )
                }

                DaySectionHeader(stringResource(R.string.rd_c_profile_section_account))
                SectionCard {
                    SettingsRow(
                        icon = R.drawable.ic_user_24,
                        text = stringResource(R.string.profile_personal_data),
                        onClick = onPersonalDataClick,
                    )
                    SectionDivider()
                    SettingsRow(
                        icon = R.drawable.ic_rd_c_shield_20,
                        text = stringResource(R.string.profile_security),
                        onClick = onSecurityClick,
                    )
                    SectionDivider()
                    SwitchSettingsRow(
                        icon = R.drawable.ic_bell_20,
                        text = stringResource(R.string.profile_notifications),
                        subtitle = stringResource(R.string.profile_notifications_hint),
                        checked = notificationsEnabled,
                        onCheckedChange = onNotificationsChange,
                    )
                    SectionDivider()
                    SettingsRow(
                        icon = R.drawable.ic_rd_c_info_20,
                        text = stringResource(R.string.profile_about),
                        onClick = onAboutClick,
                    )
                    SectionDivider()
                    SettingsRow(
                        icon = R.drawable.ic_rd_c_file_20,
                        text = stringResource(R.string.profile_terms),
                        onClick = onTermsClick,
                    )
                }
                Spacer(Modifier.height(Spacing.sm))
                // Ações de saída num card à parte, longe dos toques do dia a dia.
                SectionCard {
                    SettingsRow(
                        icon = R.drawable.ic_rd_c_logout_20,
                        text = stringResource(R.string.profile_logout),
                        onClick = onLogout,
                        destructive = true,
                    )
                    SectionDivider()
                    // Última linha: ação mais grave do app.
                    SettingsRow(
                        icon = R.drawable.ic_rd_c_trash_20,
                        text = stringResource(R.string.profile_delete_account),
                        onClick = onDeleteAccountClick,
                        destructive = true,
                    )
                }
            }
            // A lista passa por baixo da barra flutuante: reserva o espaço dela no fim.
            Spacer(Modifier.height(Spacing.lg + LocalBottomBarReserve.current))
        }
    }
}

/** Avatar 88 com anel Teal de 3, nome (TitleL) e e-mail (Caption), centralizados. */
@Composable
private fun ProfileHeader(initials: String, name: String, email: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.ScreenMargin, vertical = Spacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(AvatarSize)
                .sobraElevation(Elevation.hero, AvatarSize / 2)
                .clip(CircleShape)
                .background(SobraColors.Surface)
                .border(AvatarRing, SobraColors.Teal, CircleShape)
                .padding(AvatarRing + AvatarGap)
                .clip(CircleShape)
                .background(SobraColors.TealDark), // fundo das iniciais (texto branco: contraste AA)
            contentAlignment = Alignment.Center,
        ) {
            Text(initials, style = Initials, color = SobraColors.OnTeal)
        }
        Spacer(Modifier.height(Spacing.md))
        Text(
            name, style = SobraType.TitleL, color = SobraColors.TextPrimary, textAlign = TextAlign.Center,
            maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(Spacing.xxs))
        Text(email, style = SobraType.Caption, color = SobraColors.TextSecondary, textAlign = TextAlign.Center)
    }
}

/** Ícone 20 num quadrado 36 raio 12 (Soft; tom de erro nas ações de sair/excluir). */
@Composable
private fun RowIcon(@DrawableRes icon: Int, destructive: Boolean) {
    Box(
        modifier = Modifier
            .size(RowIconBox)
            .clip(RoundedCornerShape(Dimens.RadiusSm))
            .background(if (destructive) SobraColors.ErrorBg else SobraColors.Soft),
        contentAlignment = Alignment.Center,
    ) {
        SobraIcon(
            icon,
            tint = if (destructive) SobraColors.Red else SobraColors.TextPrimary,
            modifier = Modifier.size(RowIconSize),
        )
    }
}

/**
 * Linha de configuração: 56 de altura mínima, ícone em quadrado 36, texto BodyL (+ legenda
 * Caption) e chevron à direita. [destructive] pinta o texto de vermelho e tira o chevron.
 */
@Composable
private fun SettingsRow(
    @DrawableRes icon: Int,
    text: String,
    onClick: () -> Unit,
    subtitle: String? = null,
    destructive: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = RowHeight)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.md, vertical = Spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowIcon(icon, destructive)
        RowTexts(text, subtitle, if (destructive) SobraColors.Red else SobraColors.TextPrimary, Modifier.weight(1f))
        if (!destructive) SobraIcon(R.drawable.ic_chevron_right_16, tint = SobraColors.TextSecondary)
    }
}

/** Linha com interruptor: a linha inteira liga/desliga (role Switch para o TalkBack). */
@Composable
private fun SwitchSettingsRow(
    @DrawableRes icon: Int,
    text: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = RowHeight)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = Spacing.md, vertical = Spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowIcon(icon, destructive = false)
        RowTexts(text, subtitle, SobraColors.TextPrimary, Modifier.weight(1f))
        // O interruptor é só visual aqui: o toque vai para a linha inteira (área maior).
        Box(Modifier.clearAndSetSemantics {}) { SobraSwitch(checked, onCheckedChange) }
    }
}

@Composable
private fun RowTexts(text: String, subtitle: String?, color: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Dimens.Space2)) {
        Text(text, style = SobraType.BodyL, color = color)
        // Explica o que a opção faz (ex.: o interruptor de notificações).
        if (subtitle != null) Text(subtitle, style = SobraType.Caption, color = SobraColors.TextSecondary)
    }
}

@Preview(widthDp = 402, heightDp = 1400)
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
