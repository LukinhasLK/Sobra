package com.unasp.sobra.ui.screens.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unasp.sobra.R
import com.unasp.sobra.perdidinho.Mood
import com.unasp.sobra.ui.components.sobraElevation
import com.unasp.sobra.ui.perdidinho.PerdidinhoFigure
import com.unasp.sobra.ui.perdidinho.rememberPerdidinhoMotion
import com.unasp.sobra.ui.perdidinho.rememberReduceMotion
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.Elevation
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraTheme
import com.unasp.sobra.ui.theme.SobraType
import com.unasp.sobra.ui.theme.Spacing
import com.unasp.sobra.ui.theme.manrope

// Redesign v2 (pacote C, proposta 3.1): só o Perdidinho, a marca e a frase. Sem cards.
// O cubo do Perdidinho é Teal: sobre o fundo Teal ele fica num "palco" branco redondo.
private val StageSize = 148.dp
private val FigureSize = 120.dp
/** De quanto mais acima o Perdidinho "cai" antes de pousar. */
private val DropFrom = 48.dp
private const val DROP_MS = 420

/** Wordmark "Sobra": 34 / 800, tracking −1 (o tamanho do herói secundário, com marca mais fechada). */
private val Wordmark = manrope(34, FontWeight.W800, tracking = (-1).sp)

/**
 * 01 Splash — Perdidinho pousando sobre o fundo Teal, marca e frase.
 *
 * A abertura do sistema (SplashScreen API, configurada em themes.xml) já mostra fundo Teal
 * com o símbolo; esta tela aparece em seguida, sem corte visível, e a navegação a troca
 * pelo onboarding após um instante. Com "remover animações", o Perdidinho já aparece pousado.
 */
@Composable
fun SplashScreen(modifier: Modifier = Modifier) {
    val reduceMotion = rememberReduceMotion()
    val settled = reduceMotion || LocalInspectionMode.current
    val motion = rememberPerdidinhoMotion()
    val drop = remember { Animatable(if (settled) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (settled) return@LaunchedEffect
        drop.animateTo(1f, tween(DROP_MS))
        motion.land(strong = true) // o "pouso" que já existe no PerdidinhoMotion
        motion.blink()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SobraColors.Teal)
            .systemBarsPadding(), // afasta das barras do sistema (status e gestos)
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.ScreenMargin),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(StageSize)
                    .sobraElevation(Elevation.floating, StageSize / 2)
                    .clip(CircleShape)
                    .background(SobraColors.Surface),
                contentAlignment = Alignment.Center,
            ) {
                PerdidinhoFigure(
                    mood = Mood.Happy,
                    size = FigureSize,
                    contentDescription = null, // decorativo: a marca logo abaixo já é lida
                    motion = motion,
                    modifier = Modifier.graphicsLayer {
                        val p = drop.value
                        alpha = p
                        translationY = (1f - p) * -DropFrom.toPx()
                    },
                )
            }
            Spacer(Modifier.height(Spacing.md))
            Text(stringResource(R.string.brand_name), style = Wordmark, color = SobraColors.OnTeal)
            Spacer(Modifier.height(Spacing.xs))
            Text(
                stringResource(R.string.rd_c_splash_tagline),
                style = SobraType.Body,
                color = SobraColors.TealLight,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Preview(widthDp = 402, heightDp = 874)
@Composable
private fun SplashScreenPreview() {
    SobraTheme { SplashScreen() }
}
