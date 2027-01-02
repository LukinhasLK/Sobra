package com.unasp.sobra.ui.screens.onboarding

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.unasp.sobra.R
import com.unasp.sobra.perdidinho.Mood
import com.unasp.sobra.perdidinho.PerdidinhoSkins
import com.unasp.sobra.ui.components.FooterActions
import com.unasp.sobra.ui.components.PrimaryButton
import com.unasp.sobra.ui.components.SobraScreen
import com.unasp.sobra.ui.components.sobraElevation
import com.unasp.sobra.ui.perdidinho.PerdidinhoFigure
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.Elevation
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraTheme
import com.unasp.sobra.ui.theme.SobraType
import com.unasp.sobra.ui.theme.Spacing

private val SkipStyle = SobraType.Body.copy(fontWeight = FontWeight.W700)

// Redesign v2 (pacote C, proposta 3.1): ilustração num card Soft raio 32 (altura 360) com o
// Perdidinho vestido a caráter para cada página, título TitleL e corpo Body.
private val IllustrationHeight = 360.dp
private val CostumeFigureSize = 88.dp
private val CostumePadSize = 112.dp
private val DotSize = 8.dp
private val ActiveDotWidth = 24.dp
private val TopRowHeight = 56.dp

/** Conteúdo de uma página de onboarding. */
data class OnboardingContent(
    @param:DrawableRes val image: Int,
    @param:StringRes val title: Int,
    @param:StringRes val description: Int,
    @param:StringRes val button: Int,
    /** Fantasia do Perdidinho na página (id de [PerdidinhoSkins]). */
    val skinId: String = PerdidinhoSkins.DEFAULT,
)

/** As três páginas (telas 02, 03 e 04), na ordem. */
val OnboardingPages = listOf(
    OnboardingContent(
        R.drawable.img_onboarding_1, R.string.onboarding_1_title,
        R.string.onboarding_1_description, R.string.onboarding_next, skinId = "analista",
    ),
    OnboardingContent(
        R.drawable.img_onboarding_2, R.string.onboarding_2_title,
        R.string.onboarding_2_description, R.string.onboarding_next, skinId = "cofrinho",
    ),
    OnboardingContent(
        R.drawable.img_onboarding_3, R.string.onboarding_3_title,
        R.string.onboarding_3_description, R.string.onboarding_start, skinId = "investidor",
    ),
)

/**
 * 02, 03, 04 Onboarding — uma única tela reutilizável; muda só o conteúdo e o marcador ativo.
 */
@Composable
fun OnboardingPage(
    content: OnboardingContent,
    pageIndex: Int,
    pageCount: Int,
    onSkip: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SobraScreen(modifier = modifier) {
        // Topo só com "Pular" (texto, alinhado à direita, área de toque 48).
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(TopRowHeight)
                .padding(horizontal = Dimens.Space16),
            contentAlignment = Alignment.CenterEnd,
        ) {
            Box(
                modifier = Modifier
                    .heightIn(min = Dimens.MinTouchTarget)
                    .clip(RoundedCornerShape(Dimens.RadiusFull))
                    .clickable(role = Role.Button, onClick = onSkip)
                    .padding(horizontal = Spacing.sm),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(R.string.onboarding_skip), style = SkipStyle, color = SobraColors.TextSecondary)
            }
        }

        // weight(1f): o corpo ocupa o espaço entre o topo e o rodapé; rola só em telas baixas.
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.ScreenMargin),
        ) {
            Illustration(content)
            Spacer(Modifier.height(Spacing.xl))
            Text(
                stringResource(content.title),
                style = SobraType.TitleL,
                color = SobraColors.TextPrimary,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(Spacing.sm))
            Text(stringResource(content.description), style = SobraType.Body, color = SobraColors.TextSecondary)
        }

        FooterActions(gap = Spacing.lg) {
            PageDots(activeIndex = pageIndex, count = pageCount)
            PrimaryButton(stringResource(content.button), onNext)
        }
    }
}

/**
 * Card Soft raio 32 com a ilustração da página e o Perdidinho fantasiado num "palco" branco no
 * canto de baixo (decorativo: o título e o texto já contam a história da página).
 */
@Composable
private fun Illustration(content: OnboardingContent) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(IllustrationHeight)
            .clip(RoundedCornerShape(Dimens.RadiusXl))
            .background(SobraColors.Soft),
    ) {
        Image(
            painter = painterResource(content.image),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(Spacing.md)
                .size(CostumePadSize)
                .sobraElevation(Elevation.card, Dimens.RadiusLg)
                .clip(RoundedCornerShape(Dimens.RadiusLg))
                .background(SobraColors.Surface),
            contentAlignment = Alignment.Center,
        ) {
            PerdidinhoFigure(
                mood = Mood.Happy,
                size = CostumeFigureSize,
                contentDescription = null,
                skin = PerdidinhoSkins.byId(content.skinId),
            )
        }
    }
}

/** Paginação centralizada: atual = pílula 24×8 Teal, demais 8×8 Border. Lida como "Página 1 de 3". */
@Composable
private fun PageDots(activeIndex: Int, count: Int) {
    val description = stringResource(R.string.rd_c_onboarding_page, activeIndex + 1, count)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs, Alignment.CenterHorizontally),
    ) {
        repeat(count) { index ->
            val active = index == activeIndex
            Box(
                modifier = Modifier
                    .size(width = if (active) ActiveDotWidth else DotSize, height = DotSize)
                    .clip(RoundedCornerShape(Dimens.RadiusFull))
                    .background(if (active) SobraColors.Teal else SobraColors.Border),
            )
        }
    }
}

@Preview(widthDp = 402, heightDp = 874)
@Composable
private fun OnboardingPagePreview() {
    SobraTheme {
        OnboardingPage(OnboardingPages[0], pageIndex = 0, pageCount = OnboardingPages.size, onSkip = {}, onNext = {})
    }
}

@Preview(widthDp = 402, heightDp = 874)
@Composable
private fun OnboardingLastPagePreview() {
    SobraTheme {
        OnboardingPage(OnboardingPages[2], pageIndex = 2, pageCount = OnboardingPages.size, onSkip = {}, onNext = {})
    }
}
