package com.unasp.sobra.ui.perdidinho

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.unasp.sobra.R
import com.unasp.sobra.data.Graph
import com.unasp.sobra.perdidinho.Mood
import com.unasp.sobra.perdidinho.PT_BR
import com.unasp.sobra.perdidinho.PerdidinhoSkins
import com.unasp.sobra.perdidinho.PerdidinhoVoice
import com.unasp.sobra.perdidinho.Persona
import com.unasp.sobra.perdidinho.Skin
import com.unasp.sobra.perdidinho.SkinGroup
import com.unasp.sobra.ui.components.CompactButton
import com.unasp.sobra.ui.components.figmaShadow
import com.unasp.sobra.ui.components.sobraCard
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraTheme
import com.unasp.sobra.ui.theme.manrope
import java.time.LocalDate
import java.time.Month
import java.time.format.TextStyle

// ---------------------------------------------------------------------------------------
// Seletor de aparência (Perfil → "Aparência do Perdidinho"): jeito de falar (personalidade) e
// fantasia. Fica numa folha (Dialog, como a central), então não precisa de rota nova no NavHost.
// A escolha vai direto para o PerdidinhoLook, que guarda no aparelho e muda o Perdidinho do app
// inteiro na hora.
// ---------------------------------------------------------------------------------------

private val SheetMaxWidth = 480.dp
private val SheetShadowBlur = 24.dp
private val SheetShadowOffsetY = 10.dp
private val PreviewFigureSize = 96.dp
private val ThumbFigureSize = 56.dp
private const val GRID_COLUMNS = 3

private val TitleStyle = manrope(18, FontWeight.W800)
private val SubtitleStyle = manrope(13, FontWeight.W500)
private val SectionStyle = manrope(15, FontWeight.W700)
private val GroupStyle = manrope(12, FontWeight.W600)
private val OptionNameStyle = manrope(14, FontWeight.W700)
private val OptionDescStyle = manrope(12, FontWeight.W400, lineHeight = 17.sp)
private val SkinNameStyle = manrope(12, FontWeight.W600)
private val SkinHintStyle = manrope(11, FontWeight.W400, lineHeight = 14.sp)
private val SampleStyle = manrope(13, FontWeight.W500, lineHeight = 18.sp)

@StringRes
private fun SkinGroup.titleRes(): Int = when (this) {
    SkinGroup.Classic -> R.string.perdidinho_skin_group_classic
    SkinGroup.Finance -> R.string.perdidinho_skin_group_finance
    SkinGroup.Fun -> R.string.perdidinho_skin_group_fun
    SkinGroup.Dates -> R.string.perdidinho_skin_group_dates
}

/**
 * Folha de aparência do Perdidinho. Abra a partir do Perfil; fecha com "Fechar", tocando fora ou
 * com o voltar do sistema.
 */
@Composable
fun PerdidinhoStyleSheet(onDismiss: () -> Unit) {
    // Garante que o PerdidinhoLook está ligado ao armazenamento (já está, se o app passou pelo NavHost).
    // attach é idempotente (sai na hora se já está ligado), então pode ser chamado direto na composição.
    if (Graph.isInitialized) PerdidinhoLook.attach(Graph.perdidinho)
    Dialog(onDismissRequest = onDismiss, properties = PerdidinhoDialogProperties) {
        ZeroDialogDim()
        StyleSheetContent(onDismiss = onDismiss)
    }
}

@Composable
internal fun StyleSheetContent(onDismiss: () -> Unit) {
    // O estado observável é lido AQUI, dentro desta função: a escolha nova redesenha a prévia na hora
    // (antes, o valor vinha pronto de fora e o cabeçalho ainda mostrava a fantasia anterior).
    val skinChoice = PerdidinhoLook.skinChoice
    val persona = PerdidinhoLook.persona
    val onSkin: (String) -> Unit = PerdidinhoLook::chooseSkin
    val onPersona: (Persona) -> Unit = PerdidinhoLook::choosePersona
    val today = remember { LocalDate.now() }
    val current = PerdidinhoSkins.resolve(skinChoice, today)
    val paneName = stringResource(R.string.perdidinho_style_title)

    Box(Modifier.fillMaxSize()) {
        // Scrim: tocar fora fecha (mesmo padrão da central do Perdidinho).
        Box(
            Modifier
                .fillMaxSize()
                .background(SobraColors.Scrim)
                .pointerInput(onDismiss) { detectTapGestures(onTap = { onDismiss() }) },
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(Dimens.Space12)
                .widthIn(max = SheetMaxWidth)
                .fillMaxWidth()
                .figmaShadow(SobraColors.ModalShadow, SheetShadowBlur, SheetShadowOffsetY, Dimens.Radius32)
                .sobraCard(Dimens.Radius32, borderColor = null)
                .pointerInput(Unit) { detectTapGestures { } } // engole toques no card
                .semantics { paneTitle = paneName }
                .padding(Dimens.Space20),
            verticalArrangement = Arrangement.spacedBy(Dimens.Space16),
        ) {
            Text(
                paneName,
                style = TitleStyle,
                color = SobraColors.TextPrimary,
                modifier = Modifier.semantics { heading() },
            )

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Dimens.Space16),
            ) {
                PreviewRow(current, persona)
                PersonaSection(persona, current, today, onPersona, onSkin)
                SkinSection(skinChoice, today, onSkin)
            }

            CompactButton(
                text = stringResource(R.string.perdidinho_close),
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.CenterHorizontally),
                height = Dimens.MinTouchTarget,
                radius = Dimens.Radius24,
            )
        }
    }
}

/** Prévia grande (fantasia + personalidade) e uma fala de exemplo digitando. */
@Composable
private fun PreviewRow(skin: Skin, persona: Persona) {
    val skinName = stringResource(SkinTexts.getValue(skin.id).first)
    val personaName = stringResource(PersonaTexts.getValue(persona).first)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.Space16),
    ) {
        PerdidinhoFigure(
            mood = Mood.Happy,
            size = PreviewFigureSize,
            contentDescription = null,
            skin = skin,
            modifier = Modifier.padding(top = Dimens.Space8),
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.Space6)) {
            Text(
                stringResource(R.string.perdidinho_style_preview, skinName, personaName),
                style = SubtitleStyle,
                color = SobraColors.TextSecondary,
            )
            // Muda de frase quando a personalidade muda: o efeito de digitação recomeça.
            TypingText(PerdidinhoVoice.sample(persona), style = SampleStyle, color = SobraColors.TextPrimary)
        }
    }
}

@Composable
private fun PersonaSection(
    persona: Persona,
    current: Skin,
    today: LocalDate,
    onPersona: (Persona) -> Unit,
    onSkin: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space8)) {
        SectionTitle(R.string.perdidinho_persona_section)
        Persona.entries.forEach { option ->
            val (nameRes, descRes) = PersonaTexts.getValue(option)
            val name = stringResource(nameRes)
            val desc = stringResource(descRes)
            OptionCard(
                selected = option == persona,
                description = "$name: $desc",
                onClick = { onPersona(option) },
            ) {
                Text(name, style = OptionNameStyle, color = SobraColors.TextPrimary)
                Text(desc, style = OptionDescStyle, color = SobraColors.TextSecondary)
            }
        }
        // Sugestão de fantasia que combina com o jeito dele (some se já está usando ou não está liberada).
        val suggested = PerdidinhoSkins.byId(persona.suggestedSkin)
        if (suggested.id != current.id && PerdidinhoSkins.isAvailable(suggested, today)) {
            val label = stringResource(R.string.perdidinho_persona_suggest, stringResource(SkinTexts.getValue(suggested.id).first))
            Box(
                modifier = Modifier
                    .heightIn(min = Dimens.MinTouchTarget)
                    .clip(RoundedCornerShape(Dimens.Radius8))
                    .clickable(role = Role.Button) { onSkin(suggested.id) }
                    .padding(horizontal = Dimens.Space4),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(label, style = OptionNameStyle, color = SobraColors.TealDark)
            }
        }
    }
}

@Composable
private fun SkinSection(skinChoice: String, today: LocalDate, onSkin: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space8)) {
        SectionTitle(R.string.perdidinho_skin_section)

        // "Automática": fantasia da data, ou Clássico.
        val autoName = stringResource(R.string.perdidinho_skin_auto)
        val autoDesc = stringResource(R.string.perdidinho_skin_auto_desc)
        val todaySkin = PerdidinhoSkins.resolve(PerdidinhoSkins.AUTO, today)
        val todayName = stringResource(R.string.perdidinho_skin_auto_today, stringResource(SkinTexts.getValue(todaySkin.id).first))
        OptionCard(
            selected = skinChoice == PerdidinhoSkins.AUTO,
            description = "$autoName: $autoDesc $todayName",
            onClick = { onSkin(PerdidinhoSkins.AUTO) },
        ) {
            Text(autoName, style = OptionNameStyle, color = SobraColors.TextPrimary)
            Text(autoDesc, style = OptionDescStyle, color = SobraColors.TextSecondary)
            Text(todayName, style = SkinHintStyle, color = SobraColors.TealDark)
        }

        SkinGroup.entries.forEach { group ->
            val skins = PerdidinhoSkins.all.filter { it.group == group }
            Text(
                stringResource(group.titleRes()),
                style = GroupStyle,
                color = SobraColors.TextSecondary,
                modifier = Modifier
                    .padding(top = Dimens.Space8)
                    .semantics { heading() },
            )
            skins.chunked(GRID_COLUMNS).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.Space8)) {
                    row.forEach { skin ->
                        Box(Modifier.weight(1f)) {
                            SkinCard(skin, selected = skinChoice == skin.id, today = today, onClick = { onSkin(skin.id) })
                        }
                    }
                    // Completa a última linha para as colunas manterem a mesma largura.
                    repeat(GRID_COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(@StringRes title: Int) {
    Text(
        stringResource(title),
        style = SectionStyle,
        color = SobraColors.TextPrimary,
        modifier = Modifier.semantics { heading() },
    )
}

/** Cartão de escolha única (rádio): borda Teal quando selecionado. */
@Composable
private fun OptionCard(
    selected: Boolean,
    description: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(Dimens.Radius16)
    val selectedLabel = stringResource(R.string.perdidinho_skin_selected)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.MinTouchTarget)
            .clip(shape)
            .border(if (selected) 2.dp else Dimens.BorderWidth, if (selected) SobraColors.Teal else SobraColors.Border, shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics(mergeDescendants = true) {
                // trimEnd: a descrição já pode terminar em ponto; sem isso saía "..", duplicado.
                contentDescription = if (selected) "${description.trimEnd('.', ' ')}. $selectedLabel" else description
            }
            .padding(horizontal = Dimens.Space14, vertical = Dimens.Space10),
        verticalArrangement = Arrangement.spacedBy(Dimens.Space2),
    ) {
        content()
    }
}

/** Prévia da fantasia + nome. Fantasia de data fora da época fica apagada, com o motivo, e não seleciona. */
@Composable
private fun SkinCard(skin: Skin, selected: Boolean, today: LocalDate, onClick: () -> Unit) {
    val (nameRes, piecesRes) = SkinTexts.getValue(skin.id)
    val name = stringResource(nameRes)
    val description = stringResource(R.string.perdidinho_skin_description, name, stringResource(piecesRes))
    val reason = lockReason(skin, today)
    val locked = reason != null
    val selectedLabel = stringResource(R.string.perdidinho_skin_selected)
    val shape = RoundedCornerShape(Dimens.Radius16)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.MinTouchTarget)
            .clip(shape)
            .border(if (selected) 2.dp else Dimens.BorderWidth, if (selected) SobraColors.Teal else SobraColors.Border, shape)
            .selectable(selected = selected, enabled = !locked, role = Role.RadioButton, onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = buildString {
                    append(description)
                    if (reason != null) append(". ").append(reason)
                    if (selected) append(". ").append(selectedLabel)
                }
            }
            .padding(horizontal = Dimens.Space4, vertical = Dimens.Space8),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimens.Space4),
    ) {
        // Prévia parada (animate = false): são 20 desenhos, sem loops. Folga em cima para os chapéus.
        PerdidinhoFigure(
            mood = Mood.Normal,
            size = ThumbFigureSize,
            contentDescription = null,
            skin = skin,
            animate = false,
            modifier = Modifier
                .padding(top = Dimens.Space6)
                .alpha(if (locked) 0.45f else 1f),
        )
        Text(name, style = SkinNameStyle, color = SobraColors.TextPrimary, textAlign = TextAlign.Center)
        if (reason != null) {
            Text(reason, style = SkinHintStyle, color = SobraColors.TextSecondary, textAlign = TextAlign.Center)
        }
    }
}

/** Motivo de uma fantasia de data estar bloqueada hoje ("Disponível em dezembro"), ou null se está liberada. */
@Composable
private fun lockReason(skin: Skin, today: LocalDate): String? {
    val season = skin.season ?: return null
    if (season.contains(today)) return null
    val months = season.months.sorted()
        .map { Month.of(it).getDisplayName(TextStyle.FULL, PT_BR) }
        .joinToString(" e ")
    val res = if (season.cycleEvery != null) R.string.perdidinho_skin_locked_cup else R.string.perdidinho_skin_locked_months
    return stringResource(res, months)
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun PerdidinhoStyleSheetPreview() {
    SobraTheme {
        StyleSheetContent(onDismiss = {})
    }
}
