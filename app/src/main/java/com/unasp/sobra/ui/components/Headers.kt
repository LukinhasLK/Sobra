package com.unasp.sobra.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unasp.sobra.R
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraType
import com.unasp.sobra.ui.theme.manrope

private val LinkText = manrope(13, FontWeight.W600)

// Sobre a área de toque de 48dp: o Compose já amplia sozinho a área clicável de qualquer
// elemento `clickable` menor que 48dp, SEM mudar o tamanho no layout. Por isso os links e
// ícones abaixo mantêm o tamanho visual do Figma. `minimumInteractiveComponentSize()` não é
// usado porque ele reserva 48dp no layout e aumentaria a altura dos headers (42 → 60).

/** Link de texto 13/600 (Teal por padrão): "Pular", "Mostrar", "Esqueci minha senha"... */
@Composable
fun TextLink(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = SobraColors.TealDark,
    textAlign: TextAlign? = null,
) {
    Text(
        text = text,
        style = LinkText,
        color = color,
        textAlign = textAlign,
        modifier = modifier.clickable(role = Role.Button, onClick = onClick),
    )
}

/** "← Voltar": ícone 16, gap 6, texto 13/600 Teal. */
@Composable
fun BackLink(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.clickable(role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.Space6),
    ) {
        SobraIcon(R.drawable.ic_arrow_left_16, tint = SobraColors.Teal)
        Text(text = text, style = LinkText, color = SobraColors.TealDark)
    }
}

/**
 * Header das telas de autenticação e configuração: voltar + título 24/700 + descrição 15/400.
 * Padding 12/24/24/24, gap 20 (voltar → textos) e 8 (título → descrição).
 */
@Composable
fun AuthHeader(
    backText: String,
    onBack: () -> Unit,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = Dimens.ScreenMargin, top = Dimens.Space12,
                end = Dimens.ScreenMargin, bottom = Dimens.Space24,
            ),
        verticalArrangement = Arrangement.spacedBy(Dimens.Space20),
    ) {
        BackLink(text = backText, onClick = onBack)
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space8)) {
            Text(text = title, style = SobraType.AuthTitle, color = SobraColors.TextPrimary)
            Text(text = description, style = SobraType.AuthBody, color = SobraColors.TextSecondary)
        }
    }
}

/**
 * Header com título à esquerda (redesign v2: TitleL 24/800) e uma ação opcional à direita.
 * Padding 12/24/12/24 (em Gastos o inferior é 0: use `bottomPadding`).
 */
@Composable
fun TitleHeader(
    title: String,
    modifier: Modifier = Modifier,
    bottomPadding: Dp = Dimens.Space12,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = Dimens.ScreenMargin, top = Dimens.Space12,
                end = Dimens.ScreenMargin, bottom = bottomPadding,
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title, style = SobraType.TitleL, color = SobraColors.TextPrimary,
            modifier = Modifier.semantics { heading() },
        )
        trailing?.invoke()
    }
}

/**
 * Header com voltar e título (assinatura antiga). Agora desenha a [TopBar]: botão redondo 40
 * e título centrado. [chevronTint] continua valendo para a seta.
 */
@Composable
fun ChevronTitleHeader(
    title: String,
    onBack: () -> Unit,
    backDescription: String,
    chevronTint: Color,
    modifier: Modifier = Modifier,
) {
    TopBar(
        title = title,
        onBack = onBack,
        modifier = modifier,
        backDescription = backDescription,
        iconTint = chevronTint,
    )
}

/**
 * Header de voltar com ação opcional à direita (assinatura antiga). Agora desenha a [TopBar]
 * sem título; o botão é anunciado como "Voltar para <backText>".
 */
@Composable
fun BackHeader(
    backText: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    TopBar(
        title = null,
        onBack = onBack,
        modifier = modifier,
        trailing = trailing,
        backDescription = stringResource(R.string.rd_a_back_to, backText),
    )
}

// ---------------------------------------------------------------------------------------
// C19 — TopBar
// ---------------------------------------------------------------------------------------

private val TopBarHeight = 56.dp
private val TopBarButton = 40.dp
private val TopBarTitleInset = 64.dp // botão 48 + folga, dos dois lados, para o título não encostar

/**
 * Header unificado: voltar/fechar (círculo 40 Soft, área de toque 48) · título centrado (TitleM)
 * · ação opcional à direita. Altura 56, padding lateral 16.
 *
 * @param title `null` = sem título (só o botão e a ação).
 * @param onBack `null` = sem botão à esquerda.
 * @param closeIcon `true` = "×" (fechar formulário) em vez da seta.
 * @param backDescription texto do botão para o TalkBack (padrão "Voltar" / "Fechar").
 */
@Composable
fun TopBar(
    title: String?,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
    closeIcon: Boolean = false,
    backDescription: String? = null,
    iconTint: Color = SobraColors.TextPrimary,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(TopBarHeight)
            .padding(horizontal = Dimens.Space16),
    ) {
        if (onBack != null) {
            val description = backDescription
                ?: stringResource(if (closeIcon) R.string.rd_a_close else R.string.action_back)
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(Dimens.MinTouchTarget)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClickLabel = null, onClick = onBack)
                    .semantics { contentDescription = description },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(TopBarButton)
                        .clip(CircleShape)
                        .background(SobraColors.Soft),
                    contentAlignment = Alignment.Center,
                ) {
                    SobraIcon(
                        if (closeIcon) R.drawable.ic_close_14 else R.drawable.ic_chevron_left_24,
                        tint = iconTint,
                    )
                }
            }
        }
        if (title != null) {
            Text(
                text = title,
                style = SobraType.TitleM,
                color = SobraColors.TextPrimary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = TopBarTitleInset)
                    .semantics { heading() },
            )
        }
        if (trailing != null) {
            Box(modifier = Modifier.align(Alignment.CenterEnd)) { trailing() }
        }
    }
}

// ---------------------------------------------------------------------------------------
// C10 — SectionHeader
// ---------------------------------------------------------------------------------------

/**
 * Título de seção (TitleM) com ação opcional à direita ("Ver todos", link TealDark com área de
 * toque 48). Não tem margem lateral própria: quem usa decide (na Home, a margem da tela).
 */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.MinTouchTarget),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title, style = SobraType.TitleM, color = SobraColors.TextPrimary,
            modifier = Modifier
                .weight(1f, fill = false)
                .semantics { heading() },
        )
        if (actionText != null && onAction != null) {
            Box(
                modifier = Modifier
                    .heightIn(min = Dimens.MinTouchTarget)
                    .clip(RoundedCornerShape(Dimens.RadiusFull))
                    .clickable(role = Role.Button, onClick = onAction)
                    .padding(horizontal = Dimens.Space8),
                contentAlignment = Alignment.Center,
            ) {
                Text(actionText, style = LinkText, color = SobraColors.TealDark)
            }
        }
    }
}

/**
 * Botão redondo de header com borda (notificações 36, adicionar 34, fechar 26).
 * @param borderColor `null` = sem borda (o "fechar" usa fundo Soft sem borda).
 */
@Composable
fun CircleIconButton(
    @DrawableRes icon: Int,
    contentDescription: String,
    onClick: () -> Unit,
    size: Dp,
    modifier: Modifier = Modifier,
    background: Color = SobraColors.Surface,
    borderColor: Color? = SobraColors.Border,
    tint: Color = SobraColors.TextPrimary,
) {
    Box(
        modifier = modifier
            .size(size)
            .sobraCard(Dimens.RadiusFull, background, borderColor)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        SobraIcon(icon, tint = tint, contentDescription = contentDescription)
    }
}

// ---------------------------------------------------------------------------------------
// Estado (vazio, erro, sessão expirada)
// ---------------------------------------------------------------------------------------

private val IllustrationSize = 140.dp
private val StateTitle = manrope(18, FontWeight.W700)
private val StateDescription = manrope(14, FontWeight.W400, lineHeight = 21.sp) // 14/400, linha 150%

/** Círculo de 140 com ícone de 64 (traço 3) no centro. */
@Composable
fun StateIllustration(
    @DrawableRes icon: Int,
    circleColor: Color,
    iconTint: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(IllustrationSize)
            .clip(CircleShape)
            .background(circleColor),
        contentAlignment = Alignment.Center,
    ) {
        SobraIcon(icon, tint = iconTint)
    }
}

/**
 * Bloco das telas de estado: ilustração, título, descrição e CTA. Padding 40, gap 28,
 * tudo centralizado na horizontal. O chamador decide a posição vertical.
 */
@Composable
fun StateContent(
    @DrawableRes icon: Int,
    circleColor: Color,
    iconTint: Color,
    title: String,
    description: String,
    buttonText: String,
    onButtonClick: () -> Unit,
    modifier: Modifier = Modifier,
    titleStyle: androidx.compose.ui.text.TextStyle = StateTitle,
    buttonTextStyle: androidx.compose.ui.text.TextStyle = SobraType.ButtonCompact,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(Dimens.Space40),
        verticalArrangement = Arrangement.spacedBy(Dimens.Space28),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        StateIllustration(icon, circleColor, iconTint)
        Column(
            verticalArrangement = Arrangement.spacedBy(Dimens.Space12),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(text = title, style = titleStyle, color = SobraColors.TextPrimary, textAlign = TextAlign.Center)
            Text(
                text = description,
                style = StateDescription,
                color = SobraColors.TextSecondary,
                textAlign = TextAlign.Center,
            )
        }
        CompactButton(text = buttonText, onClick = onButtonClick, textStyle = buttonTextStyle)
    }
}
