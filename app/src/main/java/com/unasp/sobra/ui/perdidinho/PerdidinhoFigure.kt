package com.unasp.sobra.ui.perdidinho

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.unasp.sobra.R
import com.unasp.sobra.perdidinho.Mood
import com.unasp.sobra.perdidinho.Skin
import com.unasp.sobra.perdidinho.SkinSlot
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraTheme

// ---------------------------------------------------------------------------------------
// Desenho do Perdidinho: um cubo 2,5D (frente quadrada arredondada + espessura para cima e
// para a direita) com um rosto feito só de olhos. Tudo é desenhado num Canvas, usando as
// mesmas coordenadas do SVG original (uma "caixa" de 64 × 64 unidades). Na hora de desenhar,
// multiplicamos cada número por `u` (= tamanho real em px ÷ 64), então o desenho escala
// para qualquer `size`.
// ---------------------------------------------------------------------------------------

/** Lado da "caixa" de coordenadas do SVG original (viewBox 0 0 64 64). */
private const val VIEWBOX = 64f

// Face da frente: x 6, y 14, 44 × 44, cantos 12 (valores do SVG original).
private const val FACE_X = 6f
private const val FACE_Y = 14f
private const val FACE_SIDE = 44f
private const val FACE_RADIUS = 12f

/** Abaixo deste tamanho a fantasia usa a versão mini (só a peça principal). */
private val MINI_BELOW = 48.dp

/** Espessura: a mesma forma repetida 4 unidades para cima e para a direita, em passos de 0,5. */
private val DepthSteps = floatArrayOf(4f, 3.5f, 3f, 2.5f, 2f, 1.5f, 1f, 0.5f)

// Cores. A paleta do app é fixa: só usamos tokens de SobraColors (às vezes com outro alpha).
// Cores do Sobra: a frente no Teal da marca e a espessura no Teal escuro, para dar volume.
private val FaceColor = SobraColors.Teal                     // frente: o Teal do app
private val SideColor = SobraColors.TealDark                 // espessura: o Teal escuro
private val EdgeColor = SobraColors.TealLight.copy(alpha = 0.6f) // fio de luz na aresta de trás
private val FaceHighlight = SobraColors.Surface.copy(alpha = 0.14f) // reflexo no canto de cima
private val FaceHighlightEnd = SobraColors.Surface.copy(alpha = 0f)
private val GlintColor = SobraColors.Surface.copy(alpha = 0.28f)    // brilho em arco no canto
private val EyeColor = SobraColors.Surface                   // olhos brancos

// Tempos das animações (os mesmos do CSS original).
private const val BLINK_PERIOD_MS = 4600 // pisca uma vez a cada 4,6 s
private const val SWAY_PERIOD_MS = 3600  // um balanço completo a cada 3,6 s

// Quadros-chave do piscar: aberto (1) até 91% do ciclo, quase fechado (0,12) em 94%, aberto em 100%.
private val BlinkTimes = floatArrayOf(0f, 0.91f, 0.94f, 1f)
private val BlinkValues = floatArrayOf(1f, 1f, 0.12f, 1f)

// Quadros-chave do balanço: sobe 3 e inclina −1,5° em 30%; sobe 2 e inclina +1,5° em 70%.
private val SwayTimes = floatArrayOf(0f, 0.3f, 0.7f, 1f)
private val SwayYValues = floatArrayOf(0f, -3f, -2f, 0f)          // em unidades do viewBox
private val SwayRotationValues = floatArrayOf(0f, -1.5f, 1.5f, 0f) // em graus

/**
 * O Perdidinho desenhado.
 *
 * @param mood humor: [Mood.Normal] (olhos em pílula que piscam), [Mood.Happy] (olhos em arco,
 *   de alegria) ou [Mood.Worried] (olhos menores e inclinados).
 * @param size lado do desenho. O cubo ocupa a caixa toda (é quadrado).
 * @param contentDescription texto lido pelo TalkBack. Passe `null` quando o desenho for só
 *   decoração ou quando quem está em volta (ex.: um botão) já descreve o Perdidinho; assim o
 *   leitor de tela não fala a mesma coisa duas vezes.
 * @param motion gestos extras (pulinho, inclinar, acenar, olhar...). Crie com
 *   [rememberPerdidinhoMotion] e chame os gestos numa coroutine. `null` = só o balanço e o
 *   piscar automáticos de sempre.
 * @param skin fantasia. O padrão é a escolhida pela pessoa (vale no app inteiro, ver [PerdidinhoLook]).
 *   Abaixo de 48 dp usa a versão mini (só a peça principal), que ainda se lê.
 * @param animate `false` = desenho parado (as prévias do seletor de fantasias usam, são muitas).
 */
@Composable
fun PerdidinhoFigure(
    mood: Mood,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    contentDescription: String? = stringResource(R.string.perdidinho_figure_description),
    motion: PerdidinhoMotion? = null,
    skin: Skin = rememberCurrentSkin(),
    animate: Boolean = true,
) {
    val reduceMotion = rememberReduceMotion()
    // App em segundo plano: as animações em loop param (não gastam bateria à toa).
    val visible = rememberAppVisible()
    // "loop" = as animações que se repetem sempre (balanço e piscar); "motion" = gestos avulsos.
    val loop = rememberFigureMotion(animate = animate && !reduceMotion && visible)
    val mini = size < MINI_BELOW
    val description = contentDescription
    val semanticsModifier =
        if (description != null) Modifier.semantics { this.contentDescription = description } else Modifier

    Canvas(
        modifier = modifier
            .size(size)
            .then(semanticsModifier)
            // graphicsLayer com lambda: o valor da animação é lido só na hora de desenhar,
            // então o balanço NÃO recompõe a tela a cada quadro (fica leve).
            // Os gestos (motion) entram no MESMO graphicsLayer, somados ao balanço: uma camada
            // só, e os valores também são lidos aqui dentro (nada de recompor por quadro).
            .graphicsLayer {
                val phase = loop.swayPhase.value
                val unit = this.size.height / VIEWBOX
                val gesture = motion
                val gestureX = gesture?.offsetX?.value ?: 0f
                val gestureY = gesture?.offsetY?.value ?: 0f
                val gestureRotation = gesture?.rotation?.value ?: 0f
                val press = gesture?.press?.value ?: 1f
                translationX = gestureX * unit
                translationY = (keyframe(phase, SwayTimes, SwayYValues) + gestureY) * unit
                rotationZ = keyframe(phase, SwayTimes, SwayRotationValues) + gestureRotation
                // Amasso do pouso (X e Y diferentes) vezes o aperto do toque (igual nos dois).
                scaleX = (gesture?.squashX?.value ?: 1f) * press
                scaleY = (gesture?.squashY?.value ?: 1f) * press
                // Gira e amassa apoiado na base, como um bonequinho de pé.
                transformOrigin = TransformOrigin(0.5f, 1f)
            },
    ) {
        // Piscar automático (loop) vezes a piscada avulsa do gesto: qualquer um dos dois fecha o olho.
        val blink = keyframe(loop.blinkPhase.value, BlinkTimes, BlinkValues) * (motion?.eyeOpen?.value ?: 1f)
        val lookX = (motion?.lookX?.value ?: 0f) * LOOK_RANGE_X
        val lookY = (motion?.lookY?.value ?: 0f) * LOOK_RANGE_Y
        drawCube(mood, blink, lookX, lookY, skin, mini)
    }
}

/** As duas "fases" (0 a 1) das animações em loop: balanço e piscar. */
private class FigureMotion(val swayPhase: State<Float>, val blinkPhase: State<Float>)

/**
 * Cria as animações em loop. Com reduzir movimento, devolve fases paradas em 0
 * (corpo parado e olhos abertos) e nenhuma animação roda.
 */
@Composable
private fun rememberFigureMotion(animate: Boolean): FigureMotion {
    if (!animate) {
        return remember { FigureMotion(mutableFloatStateOf(0f), mutableFloatStateOf(0f)) }
    }
    // rememberInfiniteTransition: animações que se repetem enquanto o componente estiver na tela.
    val transition = rememberInfiniteTransition(label = "perdidinho")
    // As fases andam em linha reta de 0 a 1; a suavização fica por conta de keyframe().
    val sway = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(SWAY_PERIOD_MS, easing = LinearEasing), RepeatMode.Restart),
        label = "sway",
    )
    val blink = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(BLINK_PERIOD_MS, easing = LinearEasing), RepeatMode.Restart),
        label = "blink",
    )
    return remember(sway, blink) { FigureMotion(sway, blink) }
}

/**
 * Interpola entre quadros-chave, como os @keyframes do CSS.
 * Entre dois quadros usamos "smoothstep" (começa e termina devagar), parecido com ease-in-out.
 */
private fun keyframe(phase: Float, times: FloatArray, values: FloatArray): Float {
    for (i in 0 until times.size - 1) {
        if (phase <= times[i + 1]) {
            val local = ((phase - times[i]) / (times[i + 1] - times[i])).coerceIn(0f, 1f)
            val eased = local * local * (3f - 2f * local)
            return values[i] + (values[i + 1] - values[i]) * eased
        }
    }
    return values.last()
}

/**
 * Curva quadrática (o "Q" do SVG) feita com cubicTo, que existe em todas as versões do Compose.
 * Conta: os dois pontos de controle da cúbica ficam a 2/3 do caminho até o controle da quadrática.
 */
private fun Path.quadTo(fromX: Float, fromY: Float, ctrlX: Float, ctrlY: Float, toX: Float, toY: Float) {
    cubicTo(
        fromX + 2f / 3f * (ctrlX - fromX), fromY + 2f / 3f * (ctrlY - fromY),
        toX + 2f / 3f * (ctrlX - toX), toY + 2f / 3f * (ctrlY - toY),
        toX, toY,
    )
}

/**
 * Desenha o cubo inteiro. `blink` = altura dos olhos (1 aberto, perto de 0 fechado).
 * `lookX`/`lookY` = quanto os olhos andam (em unidades do desenho) para "olhar" para um lado.
 */
private fun DrawScope.drawCube(
    mood: Mood,
    blink: Float,
    lookX: Float = 0f,
    lookY: Float = 0f,
    skin: Skin? = null,
    mini: Boolean = false,
) {
    // `u` converte 1 unidade do SVG em pixels.
    val u = size.minDimension / VIEWBOX
    val faceSize = Size(FACE_SIDE * u, FACE_SIDE * u)
    val faceCorner = CornerRadius(FACE_RADIUS * u)
    val faceTopLeft = Offset(FACE_X * u, FACE_Y * u)

    // 0) Fantasia: o que fica ATRÁS do corpo (ex.: a bolha do astronauta).
    skin?.let { drawSkinParts(it, SkinSlot.Back, mini) }

    // 1) Espessura: várias cópias da face, deslocadas na diagonal (para cima e para a direita).
    //    Desenhamos da mais distante para a mais próxima.
    for (d in DepthSteps) {
        drawRoundRect(
            color = SideColor,
            topLeft = Offset((FACE_X + d) * u, (FACE_Y - d) * u),
            size = faceSize,
            cornerRadius = faceCorner,
        )
    }

    // (Sem "fio de luz" na aresta de trás: no fundo escuro dos modais ele aparecia como um contorno
    // fantasma ao redor do cubo.)

    // 3) Face da frente, no tom escuro do app.
    drawRoundRect(color = FaceColor, topLeft = faceTopLeft, size = faceSize, cornerRadius = faceCorner)

    // 4) Reflexo: um degradê branco bem fraco do canto de cima até o meio, dá volume à face.
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(FaceHighlight, FaceHighlightEnd),
            start = faceTopLeft,
            end = Offset((FACE_X + FACE_SIDE / 2f) * u, (FACE_Y + FACE_SIDE / 2f) * u),
        ),
        topLeft = faceTopLeft,
        size = faceSize,
        cornerRadius = faceCorner,
    )

    // 5) Brilho em arco no canto de cima à esquerda (M13 24 Q13.5 19 19 18.5).
    val glint = Path().apply {
        moveTo(13f * u, 24f * u)
        quadTo(13f * u, 24f * u, 13.5f * u, 19f * u, 19f * u, 18.5f * u)
    }
    drawPath(glint, GlintColor, style = Stroke(width = 2.4f * u, cap = StrokeCap.Round))

    // 5b) Fantasia no pescoço (gravata, lenço): em cima da face, embaixo dos olhos.
    skin?.let { drawSkinParts(it, SkinSlot.Neck, mini) }

    // 6) Olhos, conforme o humor. translate: arrasta o "papel" antes de desenhar, então os
    //    olhos saem deslocados para onde ele está olhando (o resto do cubo fica no lugar).
    //    Peças de rosto (óculos) andam junto com os olhos, por isso são desenhadas aqui dentro.
    translate(left = lookX * u, top = lookY * u) {
        when (mood) {
            Mood.Normal -> drawPillEyes(u, blink, width = 6f, height = 12f, tiltDegrees = 0f, dropY = 0f)
            // Preocupado: olhos um pouco menores, mais baixos e inclinados com o topo para dentro.
            Mood.Worried -> drawPillEyes(u, blink, width = 5f, height = 10f, tiltDegrees = 10f, dropY = 1.5f)
            Mood.Happy -> drawHappyEyes(u)
        }
        skin?.let { drawSkinParts(it, SkinSlot.Face, mini) }
    }

    // 7) Fantasia na cabeça (chapéus, boné) e o objeto ao lado (lupa, moeda...).
    skin?.let {
        drawSkinParts(it, SkinSlot.Head, mini)
        drawSkinParts(it, SkinSlot.Prop, mini)
    }
}

/** Olhos em pílula vertical. Centros em x 20,5 e 35,5, y 35 (como no SVG). */
private fun DrawScope.drawPillEyes(
    u: Float,
    blink: Float,
    width: Float,
    height: Float,
    tiltDegrees: Float,
    dropY: Float,
) {
    val centerY = 35f + dropY
    // (centro x, inclinação) de cada olho: o esquerdo gira para um lado e o direito para o outro.
    val eyes = listOf(20.5f to tiltDegrees, 35.5f to -tiltDegrees)
    // scale(1, blink): achata os olhos na vertical para piscar, em torno da linha dos olhos.
    scale(scaleX = 1f, scaleY = blink, pivot = Offset(28f * u, centerY * u)) {
        for ((centerX, tilt) in eyes) {
            rotate(degrees = tilt, pivot = Offset(centerX * u, centerY * u)) {
                drawRoundRect(
                    color = EyeColor,
                    topLeft = Offset((centerX - width / 2f) * u, (centerY - height / 2f) * u),
                    size = Size(width * u, height * u),
                    cornerRadius = CornerRadius(width / 2f * u), // raio = metade da largura = pílula
                )
            }
        }
    }
}

/** Olhos de alegria: dois arcos "^ ^" (M17 38.5 Q20.5 32.5 24 38.5 e o mesmo 15 unidades à direita). */
private fun DrawScope.drawHappyEyes(u: Float) {
    for (shift in floatArrayOf(0f, 15f)) {
        val arc = Path().apply {
            moveTo((17f + shift) * u, 38.5f * u)
            quadTo((17f + shift) * u, 38.5f * u, (20.5f + shift) * u, 32.5f * u, (24f + shift) * u, 38.5f * u)
        }
        drawPath(arc, EyeColor, style = Stroke(width = 3.2f * u, cap = StrokeCap.Round))
    }
}

@Preview(showBackground = true)
@Composable
private fun PerdidinhoFigurePreview() {
    SobraTheme {
        Row(
            modifier = Modifier
                .background(SobraColors.Background)
                .padding(Dimens.Space16),
            horizontalArrangement = Arrangement.spacedBy(Dimens.Space16),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PerdidinhoFigure(Mood.Normal)
            PerdidinhoFigure(Mood.Happy)
            PerdidinhoFigure(Mood.Worried)
            PerdidinhoFigure(Mood.Normal, size = 96.dp)
        }
    }
}

/** Olhando para cima e para a direita (como quando há um balão aberto à direita). */
@Preview(showBackground = true)
@Composable
private fun PerdidinhoFigureLookingPreview() {
    SobraTheme {
        Row(
            modifier = Modifier
                .background(SobraColors.Background)
                .padding(Dimens.Space16),
            horizontalArrangement = Arrangement.spacedBy(Dimens.Space16),
        ) {
            // Motion "parado" (sem animar) com o olhar já virado: dá para ver no @Preview estático.
            val lookRight = remember { PerdidinhoMotion(animate = false, initialLookX = 0.6f, initialLookY = -0.8f) }
            val lookLeft = remember { PerdidinhoMotion(animate = false, initialLookX = -0.6f, initialLookY = -0.8f) }
            PerdidinhoFigure(Mood.Normal, motion = lookRight)
            PerdidinhoFigure(Mood.Worried, motion = lookLeft)
        }
    }
}
