package com.unasp.sobra.ui.components

import android.graphics.BlurMaskFilter
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.unasp.sobra.ui.perdidinho.rememberReduceMotion
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.Elevation
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraElevation
import com.unasp.sobra.ui.theme.SobraType

/**
 * Aparência de card: cantos arredondados + fundo + borda interna de 1.
 * A ordem importa: `clip` recorta tudo que vem depois (fundo, borda e o efeito de toque).
 */
fun Modifier.sobraCard(
    radius: Dp,
    background: Color = SobraColors.Surface,
    borderColor: Color? = SobraColors.Border,
): Modifier {
    val shape = RoundedCornerShape(radius)
    val border = if (borderColor != null) Modifier.border(Dimens.BorderWidth, borderColor, shape) else Modifier
    // `then` concatena outra cadeia de modificadores a esta.
    return clip(shape).background(background).then(border)
}

// O "blur" do Figma equivale a um desfoque gaussiano com sigma = blur / 2. O BlurMaskFilter
// do Android usa sigma = raio × 0,57735 + 0,5; esta conta converte um no outro.
private const val FIGMA_BLUR_TO_SIGMA = 0.5f
private const val ANDROID_SIGMA_SCALE = 0.57735f
private const val ANDROID_SIGMA_OFFSET = 0.5f

/**
 * Sombra como no Figma (deslocamento Y, blur e cor), que o `Modifier.shadow` do Material
 * não reproduz. Deve vir ANTES de `clip`/`background` na cadeia, senão é recortada.
 */
fun Modifier.figmaShadow(color: Color, blur: Dp, offsetY: Dp, cornerRadius: Dp): Modifier =
    // drawBehind desenha atrás do conteúdo do próprio composable, usando o Canvas dele.
    drawBehind {
        val sigma = blur.toPx() * FIGMA_BLUR_TO_SIGMA
        val blurRadius = ((sigma - ANDROID_SIGMA_OFFSET) / ANDROID_SIGMA_SCALE).coerceAtLeast(1f)
        val paint = Paint().apply {
            // O Paint do Compose não tem desfoque; pegamos o Paint nativo do Android por baixo.
            asFrameworkPaint().apply {
                this.color = color.toArgb()
                maskFilter = BlurMaskFilter(blurRadius, BlurMaskFilter.Blur.NORMAL)
            }
        }
        val dy = offsetY.toPx()
        val r = cornerRadius.toPx()
        drawIntoCanvas { canvas ->
            canvas.drawRoundRect(0f, dy, size.width, size.height + dy, r, r, paint)
        }
    }

/**
 * Sombra de um nível de [Elevation] (card, floating, hero). `null` = sem sombra.
 * Como [figmaShadow], deve vir ANTES de `clip`/`background` na cadeia.
 */
fun Modifier.sobraElevation(elevation: SobraElevation?, cornerRadius: Dp): Modifier =
    if (elevation == null) this else figmaShadow(elevation.color, elevation.blur, elevation.offsetY, cornerRadius)

/** Divisória horizontal de 1. */
@Composable
fun SobraDivider(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(Dimens.BorderWidth)
            .background(SobraColors.Border),
    )
}

// ---------------------------------------------------------------------------------------
// C9 — SectionCard
// ---------------------------------------------------------------------------------------

/** Recuo padrão da divisória dentro do [SectionCard]: padding 16 + ícone 40 + gap 12. */
val SectionDividerInset = 68.dp

/**
 * Card branco que agrupa linhas (raio 24, borda 1). Troca a "borda em cada linha" do visual antigo
 * por uma lista só, com divisórias internas. Coloque [SectionDivider] entre os filhos ou use
 * [SectionCardItems], que já põe as divisórias.
 *
 * @param background fundo (Surface; a Home usa TealLight no card de resumo).
 * @param borderColor borda 1dp; `null` = sem borda.
 * @param elevation sombra opcional ([Elevation.card] para cards destacados).
 */
@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    background: Color = SobraColors.Surface,
    borderColor: Color? = SobraColors.Border,
    elevation: SobraElevation? = Elevation.none,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .sobraElevation(elevation, Dimens.RadiusLg)
            .sobraCard(Dimens.RadiusLg, background, borderColor)
            .padding(contentPadding),
        content = content,
    )
}

/** Divisória interna do [SectionCard], recuada à esquerda para alinhar com o texto das linhas. */
@Composable
fun SectionDivider(modifier: Modifier = Modifier, inset: Dp = SectionDividerInset) {
    SobraDivider(modifier.padding(start = inset))
}

/** Uma linha por item com [SectionDivider] entre elas (não depois da última). */
@Composable
fun <T> ColumnScope.SectionCardItems(
    items: List<T>,
    dividerInset: Dp = SectionDividerInset,
    itemContent: @Composable (T) -> Unit,
) {
    items.forEachIndexed { index, item ->
        if (index > 0) SectionDivider(inset = dividerInset)
        itemContent(item)
    }
}

// ---------------------------------------------------------------------------------------
// C18 — SobraToast
// ---------------------------------------------------------------------------------------

/**
 * Toast escuro de confirmação (fundo TextPrimary, texto Surface). Entra deslizando de baixo com
 * fade; com "reduzir movimento" só aparece/some. O TalkBack anuncia a mensagem (liveRegion).
 * Posicione acima da barra flutuante (ex.: `padding(bottom = LocalBottomBarReserve.current)`).
 */
@Composable
fun SobraToast(message: String, visible: Boolean, modifier: Modifier = Modifier) {
    val reduceMotion = rememberReduceMotion()
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = if (reduceMotion) fadeIn(snap()) else slideInVertically { it / 2 } + fadeIn(),
        exit = if (reduceMotion) fadeOut(snap()) else slideOutVertically { it / 2 } + fadeOut(),
    ) {
        Text(
            text = message,
            style = SobraType.Body,
            color = SobraColors.Surface,
            modifier = Modifier
                .padding(horizontal = Dimens.ScreenMargin)
                .fillMaxWidth()
                .sobraElevation(Elevation.floating, Dimens.RadiusMd)
                .sobraCard(Dimens.RadiusMd, SobraColors.TextPrimary, borderColor = null)
                .semantics { liveRegion = LiveRegionMode.Polite }
                .padding(Dimens.Space16),
        )
    }
}

/**
 * Ícone do Figma. O tamanho vem do próprio arquivo (ic_nome_16 tem 16dp), por isso não há
 * parâmetro de tamanho: assim o traço mantém a espessura original.
 */
@Composable
fun SobraIcon(
    @DrawableRes id: Int,
    tint: Color,
    modifier: Modifier = Modifier,
    contentDescription: String? = null, // null = decorativo (leitor de tela ignora)
) {
    Icon(
        painter = painterResource(id),
        contentDescription = contentDescription,
        modifier = modifier,
        tint = tint,
    )
}
