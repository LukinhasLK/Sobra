package com.unasp.sobra.ui.perdidinho

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.unasp.sobra.perdidinho.IdleAction
import com.unasp.sobra.perdidinho.IdleLifePlanner
import com.unasp.sobra.perdidinho.IdleScheduler
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Vida própria: enquanto [active], o Perdidinho pisca, olha em volta e às vezes se espreguiça, em
 * intervalos aleatórios (o sorteio está em perdidinho/PerdidinhoIdleLife.kt, testado).
 *
 * Para por completo:
 * - com "reduzir movimento" ligado no aparelho;
 * - quando o app sai da tela (repeatOnLifecycle cancela a rotina ao parar e recomeça ao voltar);
 * - quando [active] é falso (ex.: há um balão aberto: ele olha para o balão, não em volta).
 *
 * @param motion os músculos do mascote (os mesmos passados para a figura).
 */
@Composable
fun PerdidinhoIdleLife(motion: PerdidinhoMotion, active: Boolean) {
    val reduceMotion = rememberReduceMotion()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(motion, active, reduceMotion) {
        if (!active || reduceMotion) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            val scheduler = IdleScheduler(IdleLifePlanner(), System.nanoTime() / NANOS_PER_MS)
            try {
                while (true) {
                    delay(scheduler.nextWaitMs(System.nanoTime() / NANOS_PER_MS))
                    when (scheduler.due(System.nanoTime() / NANOS_PER_MS)) {
                        IdleAction.Blink -> motion.blink()
                        IdleAction.DoubleBlink -> motion.doubleBlink()
                        IdleAction.LookAround -> motion.lookAround()
                        IdleAction.Peek -> motion.peek()
                        IdleAction.Stretch -> motion.stretch()
                        null -> Unit // ainda não era a hora; espera de novo
                    }
                }
            } finally {
                // Cancelado no meio de um gesto (app saiu da tela, apareceu um balão): não deixa olhos
                // fechados nem o corpo esticado. NonCancellable = roda mesmo com a coroutine cancelada.
                withContext(NonCancellable) { motion.resetIdlePose() }
            }
        }
    }
}

private const val NANOS_PER_MS = 1_000_000L
