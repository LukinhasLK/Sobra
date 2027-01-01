package com.unasp.sobra.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.SobraColors

/**
 * Distância da base da tela (acima da barra de gestos) até o topo da barra flutuante, com folga
 * de 16: 64 + 12 + 16 = 92. O FAB e o Perdidinho flutuante ficam acima desta altura.
 */
val FloatingBarClearance: Dp = FloatingBarHeight + FloatingBarBottomMargin + 16.dp

/**
 * Espaço que uma lista deve deixar no fim para a barra flutuante não cobrir o último item:
 * [Dimens.BottomBarReserve] (112) + a altura da barra de gestos do sistema. Vale isso dentro de
 * um [SobraScreen] com `bottomTab`; fora dele, 0. Use no `contentPadding`/último Spacer das telas.
 */
val LocalBottomBarReserve = staticCompositionLocalOf { 0.dp }

/**
 * Esqueleto de tela: fundo, espaço da status bar, conteúdo, FAB opcional e navegação opcional.
 *
 * Redesign v2 (C20): com [bottomTab], a [FloatingBottomBar] flutua presa embaixo.
 * - [drawBehindBar] = `true` (telas já migradas, ex.: Home): o conteúdo ocupa a tela inteira e
 *   passa POR BAIXO da barra; a tela reserva o fim da lista com [LocalBottomBarReserve].
 * - `false` (padrão, compatível com as telas antigas): o conteúdo termina logo acima da barra e
 *   [LocalBottomBarReserve] vale 0 (nada fica escondido atrás dela).
 * O FAB fica acima da barra ([FloatingBarClearance]).
 *
 * A status bar e o indicador de gestos NÃO são desenhados: são do sistema.
 *
 * @param bottomTab aba ativa; `null` = tela sem navegação inferior.
 */
@Composable
fun SobraScreen(
    modifier: Modifier = Modifier,
    bottomTab: BottomTab? = null,
    onTabSelected: (BottomTab) -> Unit = {},
    floatingAction: (@Composable () -> Unit)? = null,
    drawBehindBar: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val behind = bottomTab != null && drawBehindBar
    val reserve = if (behind) Dimens.BottomBarReserve + navBarBottom else 0.dp
    CompositionLocalProvider(LocalBottomBarReserve provides reserve) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(SobraColors.Background)
                .statusBarsPadding(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        when {
                            // Sem navegação, é a própria tela que precisa respeitar a barra de gestos.
                            bottomTab == null -> Modifier.navigationBarsPadding()
                            // Tela que ainda não reserva o espaço: o conteúdo termina acima da barra.
                            !drawBehindBar -> Modifier
                                .navigationBarsPadding()
                                .padding(bottom = FloatingBarHeight + FloatingBarBottomMargin)
                            else -> Modifier
                        },
                    ),
                content = content,
            )
            if (floatingAction != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(
                            end = Dimens.ScreenMargin,
                            bottom = if (bottomTab != null) FloatingBarClearance else Dimens.Space24,
                        ),
                ) { floatingAction() }
            }
            if (bottomTab != null) {
                FloatingBottomBar(
                    selected = bottomTab,
                    onSelect = onTabSelected,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }
    }
}

/**
 * Rolagem (em px) do formulário visível. O Perdidinho é desenhado FORA das telas (no NavHost), então
 * o formulário publica a rolagem aqui e o mascote sobe junto com o conteúdo, como parte do cabeçalho.
 * `null` = ninguém escutando (prévias e testes).
 */
val LocalFormScroll = staticCompositionLocalOf<MutableIntState?> { null }

/**
 * Esqueleto das telas de formulário: parte de cima rolável e ações presas no rodapé.
 * `imePadding()` sobe o conteúdo quando o teclado abre.
 * TODO: comportamento com teclado além do imePadding() não definido (ex.: rolar até o campo focado?).
 */
@Composable
fun FormScreen(
    modifier: Modifier = Modifier,
    footer: @Composable ColumnScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    // rememberScrollState guarda a posição da rolagem entre recomposições.
    val scroll = rememberScrollState()
    val published = LocalFormScroll.current
    if (published != null) {
        // snapshotFlow transforma a leitura do estado em um fluxo: cada mudança de rolagem é publicada.
        LaunchedEffect(scroll) { snapshotFlow { scroll.value }.collect { published.intValue = it } }
        DisposableEffect(published) { onDispose { published.intValue = 0 } } // ao sair, o mascote volta ao topo
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SobraColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scroll),
            content = content,
        )
        footer()
    }
}

/** Bloco de ações do rodapé: padding 24 e o gap informado entre os botões. */
@Composable
fun FooterActions(
    gap: Dp,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(SobraColors.Background)
            .padding(Dimens.Space24),
        verticalArrangement = Arrangement.spacedBy(gap),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content,
    )
}
