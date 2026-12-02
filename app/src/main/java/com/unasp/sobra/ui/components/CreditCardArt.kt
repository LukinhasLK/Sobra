package com.unasp.sobra.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.unasp.sobra.data.CreditCardCatalog
import com.unasp.sobra.ui.model.CardNetwork
import com.unasp.sobra.ui.model.CreditCardOffer
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraTheme
import com.unasp.sobra.ui.theme.manrope

// Proporção padrão de cartão de crédito (ISO/IEC 7810 ID-1: 85,6 × 53,98 mm).
private const val CARD_ASPECT_RATIO = 1.586f
private const val MASTERCARD_OVERLAP_ALPHA = 0.9f

private val ChipWidth = 40.dp
private val ChipHeight = 30.dp
private val ChipRadius = 6.dp
private val MastercardWidth = 40.dp
private val MastercardHeight = 25.dp

private val BankText = manrope(16, FontWeight.W800)
private val TierText = manrope(11, FontWeight.W700)
private val NameText = manrope(13, FontWeight.W600)
private val VisaText = manrope(20, FontWeight.W800).copy(fontStyle = FontStyle.Italic)

/**
 * Cartão de crédito em tamanho real de proporção. Se o cartão tiver imagem oficial em
 * `res/drawable`, mostra ela; senão desenha um cartão com as cores do cartão real.
 *
 * @param compact versão pequena (lista de alternativas): só cores, chip e bandeira.
 */
@Composable
fun CreditCardArt(
    card: CreditCardOffer,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    radius: Dp = Dimens.Radius16,
) {
    val shape = RoundedCornerShape(radius)
    val base = modifier
        .fillMaxWidth()
        .aspectRatio(CARD_ASPECT_RATIO) // a altura é calculada pela largura
        .clip(shape)

    // `?.let` só executa o bloco quando officialImage não é null.
    card.officialImage?.let { image ->
        Image(
            painter = painterResource(image),
            contentDescription = card.name,
            contentScale = ContentScale.Crop,
            modifier = base,
        )
        return
    }

    val art = card.art
    Box(
        modifier = base
            .background(Brush.linearGradient(listOf(art.start, art.end))) // degradê na diagonal
            .padding(if (compact) Dimens.Space6 else Dimens.Space20),
    ) {
        if (!compact) {
            Text(card.bank, style = BankText, color = art.content, modifier = Modifier.align(Alignment.TopStart))
            Text(card.tier, style = TierText, color = art.accent, modifier = Modifier.align(Alignment.TopEnd))
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(ChipWidth, ChipHeight)
                    .clip(RoundedCornerShape(ChipRadius))
                    .background(SobraColors.CardGold),
            )
            Text(card.name, style = NameText, color = art.content, modifier = Modifier.align(Alignment.BottomStart))
        }
        NetworkLogo(
            network = card.network,
            compact = compact,
            modifier = Modifier.align(Alignment.BottomEnd),
        )
    }
}

/** Logo da bandeira: dois círculos (Mastercard) ou o texto "VISA". */
@Composable
private fun NetworkLogo(network: CardNetwork, compact: Boolean, modifier: Modifier = Modifier) {
    val scale = if (compact) 0.5f else 1f
    when (network) {
        CardNetwork.Mastercard -> Canvas(modifier.size(MastercardWidth * scale, MastercardHeight * scale)) {
            val r = size.height / 2
            drawCircle(SobraColors.MastercardRed, r, Offset(r, r))
            // O segundo círculo um pouco transparente dá o tom laranja onde os dois se cruzam.
            drawCircle(SobraColors.MastercardYellow.copy(alpha = MASTERCARD_OVERLAP_ALPHA), r, Offset(size.width - r, r))
        }
        CardNetwork.Visa -> Text(
            text = "VISA",
            style = if (compact) VisaText.copy(fontSize = VisaText.fontSize * scale) else VisaText,
            color = SobraColors.CardOnDark,
            modifier = modifier,
        )
    }
}

@Preview(widthDp = 354)
@Composable
private fun CreditCardArtPreview() {
    SobraTheme { CreditCardArt(CreditCardCatalog.cards.last()) }
}
