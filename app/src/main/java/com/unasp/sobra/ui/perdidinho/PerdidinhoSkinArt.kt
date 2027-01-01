package com.unasp.sobra.ui.perdidinho

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import com.unasp.sobra.perdidinho.PerdidinhoSkins
import com.unasp.sobra.perdidinho.Skin
import com.unasp.sobra.perdidinho.SkinSlot
import com.unasp.sobra.ui.theme.SobraColors
import java.util.concurrent.ConcurrentHashMap

// ---------------------------------------------------------------------------------------
// Desenho das peças das fantasias. Porte dos SVGs da versão web (components/guide/skins/*):
// as coordenadas são as MESMAS, numa caixa de 64 × 64. Para isso, desenhamos dentro de um
// `scale(u)` (u = px ÷ 64): tudo aqui está em "unidades do desenho", inclusive a espessura dos
// traços. Os caminhos ("M19.5 10.5 L...") são os mesmos textos do SVG, lidos pelo PathParser do
// Compose, então dá para copiar e colar do original.
//
// Regra do original: o rosto é SÓ olhos; nenhuma peça cobre os olhos (x 17–39, y 29–41).
// ZONA PROIBIDA: x >= 47 com y <= 11 (fica livre para enfeites de humor).
//
// Cores: só tokens de SobraColors (ou misturas deles). A face é o Teal e os olhos são brancos;
// peças que ficam EM CIMA da face (pescoço/rosto) usam branco, âmbar ou o texto escuro, que
// contrastam com o Teal. Peças fora do cubo (cabeça, objeto) podem usar qualquer cor.
// Sem animações próprias nas peças (o original tinha micro-movimentos): o cubo já se mexe.
// ---------------------------------------------------------------------------------------

private const val VIEWBOX = 64f

private val Ink = SobraColors.TextPrimary
private val Red = SobraColors.Red
private val Gold = SobraColors.Amber
private val Violet = SobraColors.Violet
private val Snow = SobraColors.Surface
private val Side = SobraColors.TealDark
private val FaceTeal = SobraColors.Teal
private val Green = SobraColors.Green
private val Blue = SobraColors.Blue
private val Pink = lerp(SobraColors.Red, SobraColors.Surface, 0.55f)
private val DarkGold = lerp(SobraColors.Amber, SobraColors.TextPrimary, 0.3f)

/** Caminhos já lidos (o texto do SVG só é interpretado uma vez). Paths só são lidos ao desenhar. */
private val parsedPaths = ConcurrentHashMap<String, Path>()

private fun pathOf(d: String): Path = parsedPaths.getOrPut(d) { PathParser().parsePathString(d).toPath() }

// ---- Pincéis (tudo em unidades do desenho) ----

/** Só preenchimento. */
private fun DrawScope.fill(d: String, color: Color) = drawPath(pathOf(d), color)

/** Só traço (linha), com pontas arredondadas. */
private fun DrawScope.line(d: String, color: Color, width: Float) =
    drawPath(pathOf(d), color, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))

/** Preenchimento + contorno da mesma cor: engorda a forma e arredonda as quinas (o `fill + stroke` do SVG). */
private fun DrawScope.solid(d: String, color: Color, width: Float = 1f) {
    drawPath(pathOf(d), color)
    drawPath(pathOf(d), color, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.box(x: Float, y: Float, w: Float, h: Float, radius: Float, color: Color) =
    drawRoundRect(color, Offset(x, y), Size(w, h), CornerRadius(radius))

private fun DrawScope.boxLine(x: Float, y: Float, w: Float, h: Float, radius: Float, color: Color, width: Float) =
    drawRoundRect(color, Offset(x, y), Size(w, h), CornerRadius(radius), style = Stroke(width))

private fun DrawScope.disc(cx: Float, cy: Float, r: Float, color: Color) = drawCircle(color, r, Offset(cx, cy))

private fun DrawScope.circleLine(cx: Float, cy: Float, r: Float, color: Color, width: Float) =
    drawCircle(color, r, Offset(cx, cy), style = Stroke(width))

private fun DrawScope.oval(cx: Float, cy: Float, rx: Float, ry: Float, color: Color) =
    drawOval(color, Offset(cx - rx, cy - ry), Size(rx * 2, ry * 2))

/** Estrelinha de 4 pontas centrada em (cx, cy) (a `star()` do original). */
private fun star(cx: Float, cy: Float, r: Float): String {
    val k = r * 0.25f
    return "M$cx ${cy - r} Q${cx + k} ${cy - k} ${cx + r} $cy Q${cx + k} ${cy + k} $cx ${cy + r} " +
        "Q${cx - k} ${cy + k} ${cx - r} $cy Q${cx - k} ${cy - k} $cx ${cy - r}Z"
}

// ---- Peças (id = o mesmo de PerdidinhoSkins.partSlots) ----

private fun DrawScope.cartola(band: Color) = rotate(-6f, Offset(29f, 12f)) {
    solid("M19.5 10.5 L18.5 -3.5 Q18.5 -5 20 -5 H38 Q39.5 -5 39.5 -3.5 L38.5 10.5 Z", Ink)
    box(19.2f, 5f, 19.6f, 3.6f, 0f, band)
    fill("M12.5 10.2 Q12.5 9 14 9.6 Q29 11.6 44 9.6 Q45.5 9 45.5 10.2 V11.6 Q45.5 13.4 43.5 13.4 H14.5 Q12.5 13.4 12.5 11.6 Z", Ink)
}

private fun DrawScope.bow(color: Color) {
    solid("M20 48 L20 56 L27 52 Z", color)
    solid("M36 48 L36 56 L29 52 Z", color)
    box(26.5f, 50f, 3f, 4f, 1f, color)
}

private fun DrawScope.chefShapes(color: Color, strokeWidth: Float) {
    // Desenha cada nuvem cheia e, se pedido, o contorno grosso da mesma cor (o "truque do contorno" do original).
    fun cloud(cx: Float, cy: Float, r: Float) {
        disc(cx, cy, r, color)
        if (strokeWidth > 0f) circleLine(cx, cy, r, color, strokeWidth)
    }
    cloud(20.5f, 3.5f, 4.5f)
    cloud(35.5f, 3.5f, 4.5f)
    cloud(28f, 1.5f, 5.5f)
    box(18f, 4f, 20f, 9f, 2f, color)
    if (strokeWidth > 0f) boxLine(18f, 4f, 20f, 9f, 2f, color, strokeWidth)
}

private fun DrawScope.lupa(handle: Float, ring: Float, shine: Boolean) {
    line("M51.6 51.3 L47 58.4", Gold, handle)
    if (shine) line("M52.4 50.1 L51.5 51.5", Violet, 4.2f)
    circleLine(56f, 44.5f, 6.8f, Violet, ring)
    if (shine) line("M52.4 43.4 A3.8 3.8 0 0 1 54.9 40.8", Violet, 1.6f)
}

/** Amarra o id ao desenho (a função existe para o Kotlin saber que o bloco tem DrawScope como receptor). */
private fun part(id: String, art: DrawScope.() -> Unit): Pair<String, DrawScope.() -> Unit> = id to art

private val Parts: Map<String, DrawScope.() -> Unit> = mapOf(
    // ===== Clássicos =====
    part("cartola") { cartola(Red) },
    part("borboleta") { bow(Ink) },
    part("gravata") {
        // Tudo dentro do corpo (a face vai até y 58): antes a ponta saía por baixo.
        solid("M25 46 L31 46 L30 49.5 L26 49.5 Z", Gold, 0.8f)
        solid("M26 49.5 L30 49.5 L31.5 55 L28 56.8 L24.5 55 Z", Gold, 0.8f)
    },
    part("capelo") {
        box(19f, 8f, 18f, 5f, 1f, Ink)
        solid("M10 7 L28 1 L46 7 L28 13 Z", Ink)
        line("M28 7 L11 8.5", Gold, 1.8f)
        line("M11 8.5 L10.5 15", Gold, 1.8f)
        box(8.8f, 14f, 3.4f, 3.5f, 1f, Gold)
    },
    part("mago") {
        // Centrado no cubo (a face vai de x 6 a 50, centro 28; com a espessura, ~30).
        translate(left = 2f, top = 0f) {
            solid("M14 11.5 C17 5 19 0 23 -4 C31 -1 38 5 42 11.5 Z", Violet)
            oval(28f, 12f, 17f, 2.5f, Violet)
            fill(star(28f, 5.5f, 2.6f), Gold)
        }
    },
    part("fone") {
        line("M4 25 C4 4 54 3 54 23", Ink, 3.4f)
        line("M18.1 10.35 Q29 7.2 39.9 9.68", Red, 4.2f)
        box(5f, 24.5f, 4.5f, 14f, 2.25f, Red)
        box(0f, 22.5f, 8f, 18f, 4f, Ink)
        box(48.5f, 20f, 4.5f, 14f, 2.25f, Red)
        box(51.5f, 18f, 8f, 18f, 4f, Ink)
        box(54.1f, 23f, 2.8f, 8f, 1.4f, Red)
        box(2.6f, 27.5f, 2.8f, 8f, 1.4f, Red)
    },

    // ===== Finanças (novas) =====
    part("fin-cartola") { cartola(Gold) },
    part("fin-moeda") {
        disc(55.5f, 49f, 7f, Gold)
        circleLine(55.5f, 49f, 5.2f, DarkGold, 1.2f)
        line("M55.5 43.6 V54.4", DarkGold, 1.4f)
        line("M58 46.8 Q58 45 55.5 45 Q53 45 53 47 Q53 48.8 55.5 49.2 Q58 49.7 58 51.5 Q58 53.4 55.5 53.4 Q53 53.4 53 51.6", DarkGold, 1.4f)
    },
    part("fin-cofre") {
        // orelhas de porquinho (separadas, apontando para fora), uma moeda entrando na fenda no meio
        solid("M11 15 Q7.5 8 10.5 3.6 Q12.2 2.6 14.2 4.2 L21.5 12.5 Z", Pink)
        solid("M45 15 Q48.5 8 45.5 3.6 Q43.8 2.6 41.8 4.2 L34.5 12.5 Z", Pink)
        fill("M11.4 12 Q9.6 8 11.2 5.6 L16.5 11.4 Z", Red.copy(alpha = 0.45f))
        fill("M44.6 12 Q46.4 8 44.8 5.6 L39.5 11.4 Z", Red.copy(alpha = 0.45f))
        oval(28f, 8.4f, 3f, 4.2f, Gold)
        box(22f, 11.6f, 12f, 3f, 1.5f, Ink)
    },
    part("fin-moedinhas") {
        // pilhinha de 3 moedas no chão, à direita
        for (i in 0..2) {
            val y = 60f - 3.2f * i
            oval(56f, y + 1f, 6.4f, 2.4f, DarkGold)
            oval(56f, y, 6.4f, 2.4f, Gold)
        }
    },
    part("oculos-retos") {
        boxLine(13.5f, 27f, 13.5f, 16f, 4f, Snow, 2f)
        boxLine(29f, 27f, 13.5f, 16f, 4f, Snow, 2f)
        line("M27 33 L29 33", Snow, 2f)
    },
    part("fin-grafico") {
        box(46f, 55f, 4f, 7f, 1f, Green)
        box(52f, 50f, 4f, 12f, 1f, Green)
        box(58f, 44f, 4f, 18f, 1f, Green)
        line("M46.5 49 L52.5 44 L56 47 L61.5 39.5", Gold, 1.8f)
        line("M58 39 L61.8 39.2 L61.2 43", Gold, 1.8f)
    },

    // ===== Divertidas =====
    part("fun-bandana") {
        solid("M11.5 13.5 C11 5 18 2.5 28 2.5 C38 2.5 45 5 44.5 13.5 Q28 11 11.5 13.5 Z", Red)
        solid("M10.5 10 Q6 7.5 2 9.5 L3 13 Q6.5 11.5 10.5 12 Z", Red)
        solid("M10.5 11.5 Q5.5 13.5 3 19.5 L6.5 20 Q8 15.5 11.5 13 Z", Red)
        disc(11f, 11f, 2.4f, Red)
        disc(20f, 7.5f, 1.3f, Snow)
        disc(28f, 5.3f, 1.3f, Snow)
        disc(36f, 7.5f, 1.3f, Snow)
        disc(28f, 9.8f, 1.3f, Snow)
    },
    part("fun-tapa-olho") {
        // tapa-olho levantado na testa (todo acima de y 26): os olhos ficam livres
        line("M10.5 17.5 Q28 17.6 47.5 24", Ink, 2f)
        solid("M29 18.6 Q34.5 16.6 39.5 19.2 Q39.6 24.6 34.2 25.3 Q28.6 24.8 29 18.6 Z", Ink)
        disc(31.8f, 20.3f, 1f, FaceTeal)
    },
    part("fun-capacete") {
        // bolha de vidro atrás do cubo (o corpo desenha por cima, então nada cobre os olhos)
        disc(29f, 34.5f, 28.7f, Blue.copy(alpha = 0.12f))
        circleLine(29f, 34.5f, 28.7f, Blue, 1.8f)
    },
    part("fun-capacete-mini") {
        disc(29f, 34.5f, 28.2f, Blue.copy(alpha = 0.18f))
        circleLine(29f, 34.5f, 28.2f, Blue, 2.8f)
    },
    part("fun-antena") {
        line("M24.6 10.5 L22 1.2", Violet, 2.4f)
        disc(21.4f, -0.7f, 3f, Gold)
        oval(24.8f, 10.6f, 3.4f, 1.7f, Violet)
    },
    part("fun-chapeu-chef") {
        translate(1.5f, 0f) {
            rotate(-5f, Offset(28f, 12f)) {
                chefShapes(Side, strokeWidth = 3f)
                chefShapes(Snow, strokeWidth = 0f)
                line("M23.5 8.5 V12 M28 8.5 V12 M32.5 8.5 V12", Side, 1.8f)
            }
        }
    },
    part("fun-lenco") {
        solid("M18 47 Q28 51 38 47 L38 50 Q28 54 18 50 Z", Gold)
        solid("M23.5 51 L32.5 51 L28 59.5 Z", Gold)
        disc(28f, 51.5f, 2.3f, Gold)
    },
    part("fun-deerstalker") {
        solid("M15 12.5 C15 3.5 41 3.5 41 12.5 Z", Gold)
        solid("M17 10.5 L8 12.5 Q6.5 13.5 9 14 L18 13 Z", Gold)
        solid("M39 10.5 L45 12.5 Q46.3 13.5 44.5 14 L38 13 Z", Gold)
        line("M28 6.5 V12", Violet, 1.5f)
        rotate(-20f, Offset(25.3f, 4.6f)) { oval(25.3f, 4.6f, 2.2f, 1.4f, Violet) }
        rotate(20f, Offset(30.7f, 4.6f)) { oval(30.7f, 4.6f, 2.2f, 1.4f, Violet) }
        disc(28f, 5.2f, 1.3f, Violet)
    },
    part("fun-lupa") { lupa(handle = 3.8f, ring = 2.4f, shine = true) },
    part("fun-lupa-mini") {
        // versão pequena: aro e cabo mais grossos, sem o brilho
        line("M51.4 51.6 L46.8 58.6", Gold, 4.8f)
        circleLine(55.8f, 44.6f, 6.6f, Violet, 3.4f)
    },
    part("fun-faixa-ninja") {
        box(8.5f, 15.5f, 43f, 5.5f, 2.75f, Red)
        boxLine(8.5f, 15.5f, 43f, 5.5f, 2.75f, Red, 1f)
        solid("M8 17 Q4 13.5 -0.5 12.5 L0 16 Q4 16.5 7.5 18.5 Z", Red)
        solid("M8 19 Q4 20.5 0.5 24 L3.5 25.5 Q6 22 9 20.5 Z", Red)
        disc(8.5f, 18.2f, 2.6f, Red)
    },
    part("fun-oculos-estrela") {
        line(
            "M28 29.1 L24.1 28.3 L18.8 23.1 L15.2 29.5 L8.7 32.9 L13.7 38.3 L14.9 45.6 L21.6 42.5 L28 40.2 " +
                "L34.4 42.5 L41.1 45.6 L42.3 38.3 L47.3 32.9 L40.8 29.5 L37.2 23.1 L31.9 28.3 Z",
            Gold, 1.8f,
        )
        line("M12.6 33.6 L15 31.6", Gold, 1.5f)
    },
    part("fun-raio") { solid("M57 37 L50.5 48.5 L55.5 48.5 L52 60 L61.5 45 L56.5 45 L60 37 Z", Gold) },
    part("fun-bone-treinador") {
        fill("M13 13 A15 11.5 0 0 1 43 13 Z", Violet)
        solid("M17.5 13 L5 13.2 Q2.3 12.8 3.8 10.8 Q9 9.4 17.5 10 Z", Violet)
        line("M27.4 3.6 Q23.8 7 23.4 12.5", Gold, 1.5f)
        disc(28f, 2.2f, 1.8f, Gold)
    },
    part("fun-apito") {
        line("M15 45.5 L28 50.6 L41 45.5", Snow, 1.8f)
        box(20f, 51.6f, 11f, 4.4f, 1.8f, Snow)
        disc(32f, 55.4f, 4.4f, Snow)
        disc(32.4f, 55.6f, 1.6f, FaceTeal)
        disc(28f, 51.2f, 1.5f, Gold)
    },

    // ===== Datas =====
    part("dt-gorro") {
        solid("M15 10.5 C16 3 22 -1.5 29 -1.5 C36 -1.5 41 4 42 10.5 Z", Red)
        solid("M23 1 C16 2 10.5 7 8.3 14.5 L12 15.2 C13.6 10 17.5 6.5 25.5 4.5 Z", Red)
        box(12f, 9.5f, 32f, 4.2f, 2.1f, Snow)
        boxLine(12f, 9.5f, 32f, 4.2f, 2.1f, Side, 1.2f)
        disc(8.6f, 16f, 4f, Snow)
        circleLine(8.6f, 16f, 4f, Side, 1.5f)
    },
    part("dt-bruxa") {
        solid("M17 11 L23 2 L15.5 -3.5 L28 -0.5 L39.5 11 Z", Violet, 1.5f)
        solid("M19.5 6.5 L35 6.5 L38 9.6 L17.8 9.6 Z", Gold, 0.8f)
        oval(28f, 11.8f, 17f, 2.5f, Violet)
    },
    part("dt-palha") {
        fill("M19 11 L19 7 C19 3.5 21.5 2 28 2 C34.5 2 37 3.5 37 7 L37 11 Z", Gold)
        box(19f, 7.5f, 18f, 2.5f, 0f, Red)
        oval(28f, 11.8f, 17f, 2.8f, Gold)
    },
    part("dt-lenco") {
        // lenço de festa junina: triângulo âmbar com listras vermelhas (xadrez simplificado)
        solid("M16 46.5 L40 46.5 L28 60 Z", Gold)
        fill("M18.7 49.5 L37.3 49.5 L35.6 51.5 L20.4 51.5 Z", Red)
        fill("M22.7 54 L33.3 54 L31.6 56 L24.4 56 Z", Red)
        fill("M27 47.5 L29 47.5 L29 58 L28 59 L27 58 Z", Red)
        box(15f, 45.5f, 26f, 2.5f, 1.25f, Gold)
    },
    part("dt-cachecol") {
        // verde e amarelo: ponta com franjas caindo pelo lado direito
        solid("M36.5 49 L43.5 49 L46.2 59.6 L39.2 59.9 Z", Gold)
        fill("M37.4 52.6 L44.4 52.6 L44.9 54.6 L37.9 54.6 Z", Green)
        fill("M38.3 56.2 L45.3 56.2 L45.8 58.1 L38.8 58.1 Z", Green)
        line("M40.5 60.5 L41 62.8", Green, 1.6f)
        line("M42.7 60.4 L43.2 62.7", Green, 1.6f)
        line("M44.9 60.3 L45.4 62.6", Green, 1.6f)
        box(9f, 45.5f, 38f, 6f, 3f, Gold)
        box(14f, 45.5f, 2.6f, 6f, 0f, Green)
        box(20.5f, 45.5f, 2.6f, 6f, 0f, Green)
        box(27f, 45.5f, 2.6f, 6f, 0f, Green)
        box(35.5f, 45f, 8.5f, 7f, 3f, Gold)
    },
)

/** Ids das peças que têm desenho (o teste confere que é o mesmo conjunto de PerdidinhoSkins.partSlots). */
internal val drawnPartIds: Set<String> get() = Parts.keys

/** Desenha as peças da [skin] que ficam no encaixe [slot]. [mini]: versão para desenhos pequenos. */
internal fun DrawScope.drawSkinParts(skin: Skin, slot: SkinSlot, mini: Boolean) {
    val ids = PerdidinhoSkins.partsFor(skin, mini).filter { PerdidinhoSkins.partSlots[it] == slot }
    if (ids.isEmpty()) return
    val u = size.minDimension / VIEWBOX
    scale(u, u, pivot = Offset.Zero) {
        for (id in ids) Parts[id]?.invoke(this)
    }
}
