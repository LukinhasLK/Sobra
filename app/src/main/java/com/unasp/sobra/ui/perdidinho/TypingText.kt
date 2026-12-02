package com.unasp.sobra.ui.perdidinho

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import com.unasp.sobra.perdidinho.TypingPlan
import kotlinx.coroutines.delay

/**
 * Texto que aparece letra a letra, como se o Perdidinho estivesse digitando (TypeText.tsx do original).
 *
 * - Rápido: ~0,9 s por frase, seja qual for o tamanho ([TypingPlan]).
 * - O espaço da frase INTEIRA fica reservado desde o começo (a frase completa é desenhada
 *   transparente por baixo), então o balão não muda de tamanho enquanto digita.
 * - O TalkBack lê a frase inteira de uma vez: só a camada transparente tem semântica; a que
 *   "digita" é escondida do leitor de tela.
 * - Com "reduzir movimento" (ou em @Preview), mostra o texto direto, sem efeito.
 */
@Composable
fun TypingText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val enabled = !rememberReduceMotion() && !LocalInspectionMode.current
    // remember(text): uma frase nova recomeça a digitação do zero.
    var shown by remember(text) { mutableIntStateOf(if (enabled) 0 else text.length) }
    LaunchedEffect(text, enabled) {
        if (!enabled) {
            shown = text.length
            return@LaunchedEffect
        }
        shown = 0
        while (shown < text.length) {
            delay(TypingPlan.FRAME_MS)
            shown = TypingPlan.next(shown, text.length)
        }
    }
    if (shown >= text.length) {
        Text(text, style = style, color = color, modifier = modifier)
    } else {
        Box(modifier) {
            Text(text, style = style, color = Color.Transparent) // reserva o espaço e leva a semântica
            Text(text.take(shown), style = style, color = color, modifier = Modifier.clearAndSetSemantics {})
        }
    }
}
