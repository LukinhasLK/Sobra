package com.unasp.sobra.ui.perdidinho

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.progressSemantics
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unasp.sobra.R
import com.unasp.sobra.perdidinho.Answer
import com.unasp.sobra.perdidinho.Challenge
import com.unasp.sobra.perdidinho.ChallengeProgress
import com.unasp.sobra.perdidinho.ChallengeStatus
import com.unasp.sobra.perdidinho.ChallengeType
import com.unasp.sobra.perdidinho.Mood
import com.unasp.sobra.perdidinho.PerdidinhoAction
import com.unasp.sobra.perdidinho.PerdidinhoLevels
import com.unasp.sobra.perdidinho.Question
import com.unasp.sobra.perdidinho.SaverLevel
import com.unasp.sobra.ui.components.CompactButton
import com.unasp.sobra.ui.components.ProgressTrack
import com.unasp.sobra.ui.components.ProgressTrackHeight
import com.unasp.sobra.ui.components.SecondaryButton
import com.unasp.sobra.ui.components.WhiteMoneyField
import com.unasp.sobra.ui.components.sobraCard
import com.unasp.sobra.ui.format.toBrl
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraTheme
import com.unasp.sobra.ui.theme.manrope
import com.unasp.sobra.ui.viewmodel.PerdidinhoHub
import java.math.BigDecimal
import java.time.LocalDate

// Partes da "central" do Perdidinho (a folha que abre ao tocar nele): nível de poupador, abas,
// perguntas prontas e desafio da semana. A folha em si fica em PerdidinhoTipsSheet.kt.
// Tudo aqui só desenha: as contas e os textos dinâmicos vêm prontos do PerdidinhoViewModel.

private val LevelTitleStyle = manrope(14, FontWeight.W700)
private val LevelNextStyle = manrope(12, FontWeight.W500)
private val TabStyle = manrope(14, FontWeight.W700)
private val HintStyle = manrope(13, FontWeight.W500, lineHeight = 18.sp)
private val QuestionStyle = manrope(14, FontWeight.W600, lineHeight = 20.sp)
private val CardTitleStyle = manrope(15, FontWeight.W700, lineHeight = 21.sp)
private val CardTextStyle = manrope(14, FontWeight.W400, lineHeight = 20.sp)
private val CardLabelStyle = manrope(12, FontWeight.W600)
private val LinkStyle = manrope(14, FontWeight.W600)

private val TabIndicatorHeight = 3.dp
private val AnswerFigureSize = 40.dp

/** As abas da folha. [label] é o texto da aba (strings.xml). */
internal enum class HubTab(@StringRes val label: Int) {
    Tips(R.string.perdidinho_tab_tips),
    Ask(R.string.perdidinho_tab_ask),
    Challenge(R.string.perdidinho_tab_challenge),
}

// ---------------------------------------------------------------------------------------
// Nível de poupador
// ---------------------------------------------------------------------------------------

/**
 * "Nível 3 · Poupador", a barrinha até o próximo nível e "Faltam R$ X para Guardião".
 * Usado no cabeçalho da folha e no card da tela de Conquistas. O TalkBack lê tudo de uma vez.
 */
@Composable
fun SaverLevelSummary(level: SaverLevel, modifier: Modifier = Modifier) {
    val title = stringResource(R.string.perdidinho_level_title, level.number, level.name)
    val next = level.nextAt?.let { at ->
        stringResource(R.string.perdidinho_level_next, (at - level.saved).toBrl(), PerdidinhoLevels.levelName(level.number + 1))
    } ?: stringResource(R.string.perdidinho_level_max)
    // "·" seria lido como "ponto": a descrição falada usa vírgula.
    val description = stringResource(R.string.perdidinho_level_description, level.number, level.name, next)
    Column(
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(Dimens.Space6),
    ) {
        Text(title, style = LevelTitleStyle, color = SobraColors.TextPrimary)
        ProgressTrack(progress = level.progressToNext, height = ProgressTrackHeight.Step)
        Text(next, style = LevelNextStyle, color = SobraColors.TextSecondary)
    }
}

/** O mesmo resumo dentro de um card branco, com o Perdidinho ao lado (tela de Conquistas). */
@Composable
fun SaverLevelCard(level: SaverLevel, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .sobraCard(Dimens.Radius20)
            .padding(Dimens.Space16),
        horizontalArrangement = Arrangement.spacedBy(Dimens.Space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PerdidinhoFigure(mood = Mood.Happy, size = AnswerFigureSize, contentDescription = null)
        SaverLevelSummary(level, Modifier.weight(1f))
    }
}

// ---------------------------------------------------------------------------------------
// Abas
// ---------------------------------------------------------------------------------------

/**
 * Linha de abas: texto + traço embaixo (Teal na aba escolhida). Cada aba tem 48 de altura e
 * Role.Tab, e o leitor de tela anuncia qual está selecionada.
 */
@Composable
internal fun HubTabRow(selected: HubTab, onSelect: (HubTab) -> Unit, modifier: Modifier = Modifier) {
    val groupName = stringResource(R.string.perdidinho_tabs_description)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = groupName }
            .selectableGroup(),
    ) {
        HubTab.entries.forEach { tab ->
            val isSelected = tab == selected
            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = Dimens.MinTouchTarget)
                    .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(tab) }),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
            ) {
                Text(
                    stringResource(tab.label),
                    style = TabStyle,
                    color = if (isSelected) SobraColors.TealDark else SobraColors.TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = Dimens.Space12),
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(TabIndicatorHeight)
                        .background(if (isSelected) SobraColors.Teal else SobraColors.Border),
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------
// Aba "Perguntar"
// ---------------------------------------------------------------------------------------

/**
 * Perguntas prontas, uma por linha. "Posso gastar R$ ...?" abre o campo de valor e o botão
 * "Perguntar"; as outras respondem na hora. A resposta aparece num card embaixo.
 */
@Composable
internal fun HubAskTab(
    hub: PerdidinhoHub,
    onAsk: (Question, BigDecimal?) -> Unit,
    onAction: (PerdidinhoAction) -> Unit,
) {
    if (!hub.ready) {
        NotReady()
        return
    }
    // Estado só da tela (não precisa sobreviver no ViewModel): o campo de valor aberto e o valor.
    var spendOpen by rememberSaveable { mutableStateOf(hub.question == Question.CanISpend) }
    var amount by remember { mutableStateOf(BigDecimal.ZERO) }

    Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space8)) {
        Text(stringResource(R.string.perdidinho_ask_hint), style = HintStyle, color = SobraColors.TextSecondary)
        Question.entries.forEach { question ->
            val isSelected = if (question == Question.CanISpend) spendOpen else hub.question == question && !spendOpen
            QuestionButton(question.label, isSelected) {
                if (question == Question.CanISpend) {
                    spendOpen = true
                } else {
                    spendOpen = false
                    onAsk(question, null)
                }
            }
            if (question == Question.CanISpend && spendOpen) {
                Column(
                    modifier = Modifier.padding(vertical = Dimens.Space4),
                    verticalArrangement = Arrangement.spacedBy(Dimens.Space12),
                ) {
                    WhiteMoneyField(stringResource(R.string.perdidinho_ask_amount_label), amount, { amount = it })
                    CompactButton(
                        text = stringResource(R.string.perdidinho_ask_button),
                        onClick = { onAsk(Question.CanISpend, amount) },
                        height = Dimens.MinTouchTarget,
                        radius = Dimens.Radius24,
                    )
                }
            }
        }
        hub.answer?.let { answer ->
            AnswerCard(answer, onAction, Modifier.padding(top = Dimens.Space8))
        }
    }
}

/** Uma pergunta: linha inteira tocável, 48 de altura no mínimo. Escolhida: fundo TealLight. */
@Composable
private fun QuestionButton(text: String, isSelected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.MinTouchTarget)
            .sobraCard(
                Dimens.Radius16,
                background = if (isSelected) SobraColors.TealLight else SobraColors.Surface,
                borderColor = if (isSelected) null else SobraColors.Border,
            )
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { selected = isSelected }
            .padding(horizontal = Dimens.Space16, vertical = Dimens.Space10),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(text, style = QuestionStyle, color = if (isSelected) SobraColors.TealDark else SobraColors.TextPrimary)
    }
}

/**
 * Resposta do Perdidinho: figura com o humor da resposta, título, linhas e o botão opcional.
 * Live region educada: o TalkBack lê a resposta nova sem interromper.
 */
@Composable
internal fun AnswerCard(answer: Answer, onAction: (PerdidinhoAction) -> Unit, modifier: Modifier = Modifier) {
    val action = answer.action
    val actionLabel = answer.actionLabel
    Row(
        modifier = modifier
            .fillMaxWidth()
            .sobraCard(Dimens.Radius20, background = SobraColors.Background)
            .semantics { liveRegion = LiveRegionMode.Polite }
            .padding(Dimens.Space16),
        horizontalArrangement = Arrangement.spacedBy(Dimens.Space12),
    ) {
        PerdidinhoFigure(mood = answer.mood, size = AnswerFigureSize, contentDescription = null)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.Space6)) {
            // Textos juntos num nó só (o botão continua separado, por ser clicável).
            Column(
                modifier = Modifier.semantics(mergeDescendants = true) {},
                verticalArrangement = Arrangement.spacedBy(Dimens.Space6),
            ) {
                Text(answer.title, style = CardTitleStyle, color = SobraColors.TextPrimary)
                answer.lines.forEach { line -> Text(line, style = CardTextStyle, color = SobraColors.TextSecondary) }
            }
            if (action != null && actionLabel != null) LinkButton(actionLabel, onClick = { onAction(action) })
        }
    }
}

// ---------------------------------------------------------------------------------------
// Aba "Desafio"
// ---------------------------------------------------------------------------------------

/**
 * Sem desafio: as ofertas com "Aceitar". Com desafio valendo: título, barra, texto do progresso,
 * dias que faltam e "Desistir" (pede confirmação ali mesmo). Terminado: resultado + novas ofertas.
 */
@Composable
internal fun HubChallengeTab(
    hub: PerdidinhoHub,
    onAccept: (Challenge) -> Unit,
    onGiveUp: () -> Unit,
) {
    if (!hub.ready) {
        NotReady()
        return
    }
    val challenge = hub.challenge
    val progress = hub.progress
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space12)) {
        if (challenge != null && progress != null) {
            ActiveChallengeCard(challenge, progress, hub.daysLeft, onGiveUp)
        }
        val running = progress?.status == ChallengeStatus.Running
        if (!running) {
            if (hub.offers.isEmpty()) {
                Text(stringResource(R.string.perdidinho_challenge_empty), style = HintStyle, color = SobraColors.TextSecondary)
            } else {
                Text(
                    stringResource(if (challenge != null) R.string.perdidinho_challenge_next else R.string.perdidinho_challenge_intro),
                    style = HintStyle,
                    color = SobraColors.TextSecondary,
                )
                hub.offers.forEach { offer -> OfferCard(offer, onAccept) }
            }
        }
    }
}

@Composable
private fun ActiveChallengeCard(challenge: Challenge, progress: ChallengeProgress, daysLeft: Int, onGiveUp: () -> Unit) {
    // remember(challenge.id): a confirmação some se o desafio mudar.
    var confirming by remember(challenge.id) { mutableStateOf(false) }
    val status = when (progress.status) {
        ChallengeStatus.Running -> if (daysLeft == 0) {
            stringResource(R.string.perdidinho_challenge_last_day)
        } else {
            pluralStringResource(R.plurals.perdidinho_challenge_days_left, daysLeft, daysLeft)
        }
        ChallengeStatus.Won -> stringResource(R.string.perdidinho_challenge_won)
        ChallengeStatus.Lost -> stringResource(R.string.perdidinho_challenge_lost)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .sobraCard(Dimens.Radius20, background = SobraColors.Background)
            .padding(Dimens.Space16),
        verticalArrangement = Arrangement.spacedBy(Dimens.Space8),
    ) {
        // Card lido de uma vez: rótulo, título, descrição, barra (com a porcentagem) e textos.
        Column(
            modifier = Modifier.semantics(mergeDescendants = true) {},
            verticalArrangement = Arrangement.spacedBy(Dimens.Space8),
        ) {
            Text(stringResource(R.string.perdidinho_challenge_running), style = CardLabelStyle, color = SobraColors.TextSecondary)
            Text(challenge.title, style = CardTitleStyle, color = SobraColors.TextPrimary, modifier = Modifier.semantics { heading() })
            Text(challenge.description, style = CardTextStyle, color = SobraColors.TextSecondary)
            ProgressTrack(
                progress = progress.fraction,
                height = ProgressTrackHeight.Category,
                modifier = Modifier.progressSemantics(progress.fraction),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.Space8)) {
                Text(progress.text, style = CardTextStyle, color = SobraColors.TextPrimary, modifier = Modifier.weight(1f))
                Text(status, style = CardLabelStyle, color = SobraColors.TealDark)
            }
        }
        if (progress.status == ChallengeStatus.Running) {
            if (!confirming) {
                LinkButton(stringResource(R.string.perdidinho_challenge_give_up), onClick = { confirming = true })
            } else {
                Text(stringResource(R.string.perdidinho_challenge_give_up_title), style = CardTitleStyle, color = SobraColors.TextPrimary)
                Text(stringResource(R.string.perdidinho_challenge_give_up_text), style = CardTextStyle, color = SobraColors.TextSecondary)
                CompactButton(
                    text = stringResource(R.string.perdidinho_challenge_keep),
                    onClick = { confirming = false },
                    height = Dimens.MinTouchTarget,
                    radius = Dimens.Radius24,
                )
                SecondaryButton(stringResource(R.string.perdidinho_challenge_give_up_confirm), onClick = {
                    confirming = false
                    onGiveUp()
                })
            }
        }
    }
}

/** Uma oferta de desafio: título e descrição (lidos juntos) + "Aceitar". */
@Composable
private fun OfferCard(offer: Challenge, onAccept: (Challenge) -> Unit) {
    val acceptDescription = stringResource(R.string.perdidinho_challenge_accept_description, offer.title)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .sobraCard(Dimens.Radius20, borderColor = SobraColors.Border)
            .padding(Dimens.Space16),
        verticalArrangement = Arrangement.spacedBy(Dimens.Space12),
    ) {
        Column(
            modifier = Modifier.semantics(mergeDescendants = true) {},
            verticalArrangement = Arrangement.spacedBy(Dimens.Space4),
        ) {
            Text(offer.title, style = CardTitleStyle, color = SobraColors.TextPrimary)
            Text(offer.description, style = CardTextStyle, color = SobraColors.TextSecondary)
        }
        CompactButton(
            text = stringResource(R.string.perdidinho_challenge_accept),
            onClick = { onAccept(offer) },
            height = Dimens.MinTouchTarget,
            radius = Dimens.Radius24,
            // "Aceitar" sozinho não diz qual: o leitor de tela ouve o nome do desafio.
            modifier = Modifier.semantics { contentDescription = acceptDescription },
        )
    }
}

// ---------------------------------------------------------------------------------------
// Pedaços comuns
// ---------------------------------------------------------------------------------------

/** Sem foto do mês ainda (a Home não carregou): não dá para responder nem sugerir. */
@Composable
private fun NotReady() {
    Text(stringResource(R.string.perdidinho_not_ready), style = HintStyle, color = SobraColors.TextSecondary)
}

/** Botão de texto TealDark com área de toque de 48 de altura (como "Desligar o Perdidinho"). */
@Composable
internal fun LinkButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .heightIn(min = Dimens.MinTouchTarget)
            .clip(RoundedCornerShape(Dimens.Radius8))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Dimens.Space4),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(text, style = LinkStyle, color = SobraColors.TealDark)
    }
}

// ---- Dados de exemplo para os @Preview ----

private val PreviewToday: LocalDate = LocalDate.of(2026, 11, 20)

internal val PreviewLevel = SaverLevel(3, "Poupador", BigDecimal("820.00"), BigDecimal("2000"), 0.21f)

internal val PreviewOffers = listOf(
    Challenge(
        "desafio:SaveAmount:2026-11-20", ChallengeType.SaveAmount, "Guarde R$ 150,00 na semana",
        "Mande R$ 150,00 para seus objetivos até 26/11. Vale juntar vários aportes pequenos.",
        PreviewToday, PreviewToday.plusDays(6), target = BigDecimal("150"),
    ),
    Challenge(
        "desafio:CategoryCap:2026-11-20", ChallengeType.CategoryCap, "Semana leve em Alimentação",
        "Gaste no máximo R$ 180,00 em Alimentação até 26/11. É um pouco menos que sua média.",
        PreviewToday, PreviewToday.plusDays(6), "ALIMENTACAO", BigDecimal("180"),
    ),
    Challenge(
        "desafio:NoSpendDays:2026-11-20", ChallengeType.NoSpendDays, "2 dias sem gastar",
        "Fique 2 dias, até 26/11, sem nenhum gasto. Vale levar lanche de casa!",
        PreviewToday, PreviewToday.plusDays(6), target = BigDecimal("2"),
    ),
)

internal val PreviewAnswer = Answer(
    title = "Dá para guardar uns R$ 300,00",
    lines = listOf(
        "Sobram R$ 1.150,00 no mês. Separando o que você costuma gastar até o fim do mês, ainda ficam R$ 300,00.",
        "Que tal mandar para \"Viagem\"?",
    ),
    mood = Mood.Happy,
    actionLabel = "Ver objetivos",
    action = PerdidinhoAction.OpenGoals,
)

internal val PreviewHubOffers = PerdidinhoHub(level = PreviewLevel, offers = PreviewOffers, ready = true)

internal val PreviewHubRunning = PerdidinhoHub(
    level = PreviewLevel,
    challenge = PreviewOffers.first(),
    progress = ChallengeProgress(0.4f, ChallengeStatus.Running, "Faltam R$ 90,00 para vencer"),
    daysLeft = 3,
    ready = true,
)

internal val PreviewHubAnswered = PerdidinhoHub(
    level = PreviewLevel,
    question = Question.HowMuchCanISave,
    answer = PreviewAnswer,
    ready = true,
)

@Preview(widthDp = 360, showBackground = true)
@Composable
private fun SaverLevelCardPreview() {
    SobraTheme {
        Column(
            Modifier
                .background(SobraColors.Background)
                .padding(Dimens.Space16),
            verticalArrangement = Arrangement.spacedBy(Dimens.Space12),
        ) {
            SaverLevelCard(PreviewLevel)
            SaverLevelCard(SaverLevel(5, "Mestre da Sobra", BigDecimal("12500"), null, 1f))
        }
    }
}
