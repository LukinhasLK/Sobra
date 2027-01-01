package com.unasp.sobra.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.unasp.sobra.R
import com.unasp.sobra.domain.Bill
import com.unasp.sobra.domain.BillStatus
import com.unasp.sobra.domain.daysUntilDue
import com.unasp.sobra.ui.format.toBrl
import com.unasp.sobra.ui.format.toDayMonth
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraType
import com.unasp.sobra.ui.theme.manrope
import java.time.LocalDate

private val BillBadgeIndent = 52.dp // ícone 40 + gap 12: a etiqueta alinha com o texto
private val BadgeText = manrope(12, FontWeight.W700)
private val ActionText = manrope(13, FontWeight.W700)
private val StatusDotSize = 8.dp

/** Fundo e cor do pontinho de cada situação. O texto da etiqueta é sempre TextPrimary (contraste). */
private data class StatusLook(val background: Color, val dot: Color)

private fun BillStatus.look(): StatusLook = when (this) {
    BillStatus.Paid -> StatusLook(SobraColors.TealLight, SobraColors.Teal)
    BillStatus.Upcoming -> StatusLook(SobraColors.Soft, SobraColors.TextSecondary)
    BillStatus.DueToday -> StatusLook(SobraColors.Amber.copy(alpha = 0.25f), SobraColors.Amber)
    BillStatus.Overdue -> StatusLook(SobraColors.ErrorBg, SobraColors.Red)
}

private fun BillStatus.labelRes(): Int = when (this) {
    BillStatus.Paid -> R.string.bill_status_paid
    BillStatus.Upcoming -> R.string.bill_status_upcoming
    BillStatus.DueToday -> R.string.bill_status_due_today
    BillStatus.Overdue -> R.string.bill_status_overdue
}

/** Etiqueta de situação: fundo colorido, pontinho da cor e o nome por extenso (a cor não é o único sinal). */
@Composable
fun BillStatusBadge(status: BillStatus, modifier: Modifier = Modifier) {
    val look = status.look()
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(Dimens.RadiusFull))
            .background(look.background)
            .padding(horizontal = Dimens.Space10, vertical = Dimens.Space4),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.Space6),
    ) {
        Box(modifier = Modifier.size(StatusDotSize).clip(CircleShape).background(look.dot))
        Text(stringResource(status.labelRes()), style = BadgeText, color = SobraColors.TextPrimary, maxLines = 1)
    }
}

/** "Vence hoje", "Vence amanhã", "Vence em 5 dias" ou "Venceu há 2 dias": a frase curta do vencimento. */
@Composable
fun billDueText(bill: Bill, today: LocalDate): String {
    val days = daysUntilDue(bill, today).toInt()
    return when {
        days < 0 -> pluralStringResource(R.plurals.bill_overdue_days, -days, -days)
        days == 0 -> stringResource(R.string.bill_due_today)
        days == 1 -> stringResource(R.string.bill_due_tomorrow)
        else -> stringResource(R.string.bill_due_in_days, days)
    }
}

/**
 * Linha de conta: ícone da categoria em círculo 40, descrição, vencimento e valor; embaixo a
 * etiqueta de situação e, se [onToggle] vier, o botão "Marcar como paga" / "Desfazer". Tocar na
 * linha abre a edição. Na Home só mostra (sem botão): [onToggle] = null.
 *
 * Redesign v2: estilo [TransactionRow], sem borda própria. Coloque dentro de um [SectionCard]
 * (com [SectionDivider] entre as linhas).
 */
@Composable
fun BillRow(
    bill: Bill,
    today: LocalDate,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onToggle: (() -> Unit)? = null,
    busy: Boolean = false,
) {
    val dueLabel = bill.paidOn?.let { stringResource(R.string.bill_paid_on, it.toDayMonth()) }
        ?: stringResource(R.string.bill_due_on, bill.dueDate.toDayMonth())
    val description = stringResource(
        R.string.bill_row_description,
        bill.description, stringResource(bill.category.label), bill.dueDate.toDayMonth(),
        bill.amount.toBrl(), stringResource(bill.status.labelRes()),
    )
    val editLabel = stringResource(R.string.bill_row_edit_action)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClickLabel = editLabel, role = Role.Button, onClick = onClick)
            .padding(horizontal = Dimens.Space16, vertical = Dimens.Space12),
        verticalArrangement = Arrangement.spacedBy(Dimens.Space8),
    ) {
        Row(
            // Uma frase só para o leitor de tela; o botão de pagar fica fora desta área (abaixo).
            modifier = Modifier.clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                onClick(label = editLabel) { onClick(); true }
            },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.Space12),
        ) {
            CategoryIconCircle(bill.category.icon16, bill.category.color)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.Space2)) {
                Text(
                    bill.description, style = SobraType.BodyL, color = SobraColors.TextPrimary,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(dueLabel, style = SobraType.Caption, color = SobraColors.TextSecondary)
            }
            Text(bill.amount.toBrl(), style = SobraType.AmountRow, color = SobraColors.TextPrimary)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = BillBadgeIndent),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BillStatusBadge(bill.status)
            if (onToggle != null) {
                val text = when {
                    busy -> R.string.bill_action_working
                    bill.isPaid -> R.string.bill_action_undo
                    else -> R.string.bill_action_mark_paid
                }
                // Box de no mínimo 48 de altura: área de toque confortável sem aumentar o texto.
                Box(
                    modifier = Modifier
                        .heightIn(min = Dimens.MinTouchTarget)
                        .clickable(enabled = !busy, role = Role.Button, onClick = onToggle)
                        .padding(horizontal = Dimens.Space8),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stringResource(text), style = ActionText, color = SobraColors.TealDark)
                }
            }
        }
    }
}
