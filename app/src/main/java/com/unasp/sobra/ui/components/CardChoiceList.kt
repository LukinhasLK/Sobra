package com.unasp.sobra.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.unasp.sobra.R
import com.unasp.sobra.data.CreditCardCatalog
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.manrope

private val MiniCardWidth = 64.dp
private val OptionName = manrope(14, FontWeight.W700)
private val OptionDetail = manrope(12, FontWeight.W400)

/**
 * Lista escolhível "qual cartão você usa": os cartões do catálogo (com a arte pequena) mais
 * "Outro cartão" e "Não tenho cartão". [selectedId] é um id do catálogo, "outro", "nenhum" ou null.
 */
@Composable
fun CardChoiceList(
    selectedId: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Dimens.Space10)) {
        CreditCardCatalog.cards.forEach { card ->
            ChoiceRow(
                selected = selectedId == card.id,
                onClick = { onSelect(card.id) },
                title = card.name,
                detail = card.bank,
                leading = { CreditCardArt(card, compact = true, radius = Dimens.Radius8, modifier = Modifier.width(MiniCardWidth)) },
            )
        }
        ChoiceRow(
            selected = selectedId == CreditCardCatalog.CURRENT_OTHER,
            onClick = { onSelect(CreditCardCatalog.CURRENT_OTHER) },
            title = stringResource(R.string.card_choice_other),
            detail = stringResource(R.string.card_choice_other_hint),
        )
        ChoiceRow(
            selected = selectedId == CreditCardCatalog.CURRENT_NONE,
            onClick = { onSelect(CreditCardCatalog.CURRENT_NONE) },
            title = stringResource(R.string.card_choice_none),
            detail = null,
        )
    }
}

/** Uma linha da lista; a selecionada ganha borda Teal. */
@Composable
private fun ChoiceRow(
    selected: Boolean,
    onClick: () -> Unit,
    title: String,
    detail: String?,
    leading: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .sobraCard(Dimens.Radius16, borderColor = if (selected) SobraColors.Teal else SobraColors.Border)
            // selectable + Role.RadioButton: o leitor de tela anuncia "selecionado" corretamente.
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(Dimens.Space12),
        horizontalArrangement = Arrangement.spacedBy(Dimens.Space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading?.invoke()
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.Space2)) {
            Text(title, style = OptionName, color = SobraColors.TextPrimary)
            if (detail != null) Text(detail, style = OptionDetail, color = SobraColors.TextSecondary)
        }
        if (selected) Text("✓", style = OptionName, color = SobraColors.TealDark)
    }
}
