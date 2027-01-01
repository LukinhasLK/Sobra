package com.unasp.sobra.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Medidas compartilhadas. Os números do Figma são usados como dp.
 * Medidas que só existem em um componente ficam como constantes nomeadas no arquivo dele.
 */
object Dimens {

    /** Margem lateral das telas. Onde o Figma mostra largura 354: fillMaxWidth() + esta margem. */
    val ScreenMargin = 24.dp

    /** Espessura de bordas e divisórias. */
    val BorderWidth = 1.dp

    /** Área mínima de toque (acessibilidade). O tamanho visual do ícone não muda. */
    val MinTouchTarget = 48.dp

    /** Espaço reservado no fim de listas para o FAB / rodapé fixo não cobrirem o último item. */
    val ListBottomReserve = 120.dp

    // ---- Paddings e gaps usados no design ----
    val Space2 = 2.dp
    val Space4 = 4.dp
    val Space6 = 6.dp
    val Space8 = 8.dp
    val Space10 = 10.dp
    val Space12 = 12.dp
    val Space14 = 14.dp
    val Space16 = 16.dp
    val Space20 = 20.dp
    val Space24 = 24.dp
    val Space28 = 28.dp
    val Space32 = 32.dp
    val Space40 = 40.dp

    // ---- Raios usados no design ----
    val Radius8 = 8.dp     // badges, placeholders do skeleton
    val Radius12 = 12.dp   // caixas de ícone, thumbnails
    val Radius16 = 16.dp   // linhas de lista
    val Radius20 = 20.dp   // cards
    val Radius24 = 24.dp   // cards principais, chips, imagem do onboarding
    val Radius25 = 25.dp   // campos e CTA de 50
    val Radius27 = 27.dp   // botões de 54
    val Radius28 = 28.dp   // FAB
    val Radius32 = 32.dp   // modal
    val RadiusFull = 999.dp // totalmente arredondado (pílula/círculo)

    // ---- Redesign v2: raios semânticos (docs/redesign/proposta.md, seção 1.1) ----
    // Radius25/27/28 continuam só como alias até todas as telas migrarem.
    val RadiusSm = 12.dp   // ícone quadrado, thumbnails
    val RadiusMd = 16.dp   // inputs e linhas soltas
    val RadiusLg = 24.dp   // cards (padrão único)
    val RadiusXl = 32.dp   // hero, bottom sheet, modal

    /**
     * Espaço no fim das listas das telas com a barra flutuante: barra 64 + margem 16 + folga.
     * As telas leem [com.unasp.sobra.ui.components.LocalBottomBarReserve], que vale isto dentro
     * de um `SobraScreen` com navegação e 0 fora dele.
     */
    val BottomBarReserve = 112.dp
}

/** Espaçamentos semânticos do redesign (aliases dos `SpaceN` de [Dimens]). */
object Spacing {
    val xxs = 4.dp   // ícone ↔ texto colado
    val xs = 8.dp    // gap interno de chips
    val sm = 12.dp   // gap entre linhas/cards de uma lista
    val md = 16.dp   // padding interno de card, padding de linha
    val lg = 24.dp   // margem de tela (= ScreenMargin), padding de hero
    val xl = 32.dp   // entre seções
    val xxl = 40.dp  // topo de telas de estado/herói
}

/**
 * Sombra suave no estilo do Figma (deslocamento Y, blur e cor). Aplique com
 * `Modifier.sobraElevation(elevation, raio)` (Surfaces.kt), que usa `figmaShadow` por baixo.
 * `null` em [Elevation.none]: sem sombra (cards comuns usam borda 1dp).
 */
data class SobraElevation(val offsetY: Dp, val blur: Dp, val color: Color)

// Alphas das sombras: transparências de TextPrimary (não são cores novas).
private const val ELEVATION_CARD_ALPHA = 0.06f
private const val ELEVATION_FLOATING_ALPHA = 0.12f

/** Níveis de elevação do redesign (seção 1.1). */
object Elevation {
    val none: SobraElevation? = null
    val card = SobraElevation(2.dp, 12.dp, SobraColors.TextPrimary.copy(alpha = ELEVATION_CARD_ALPHA))
    val floating = SobraElevation(8.dp, 24.dp, SobraColors.TextPrimary.copy(alpha = ELEVATION_FLOATING_ALPHA))
    val hero = SobraElevation(12.dp, 32.dp, SobraColors.TealShadow)
}
