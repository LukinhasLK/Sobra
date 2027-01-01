package com.unasp.sobra.ui.screens.expenses

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.unasp.sobra.R
import com.unasp.sobra.domain.ExpenseSplit
import com.unasp.sobra.domain.MAX_INSTALLMENTS
import com.unasp.sobra.domain.MIN_INSTALLMENTS
import com.unasp.sobra.domain.ReceivableItem
import com.unasp.sobra.domain.buildExpensesCsv
import com.unasp.sobra.domain.csvFileName
import com.unasp.sobra.domain.groupByPerson
import com.unasp.sobra.domain.receivableTotal
import com.unasp.sobra.domain.splitInstallments
import com.unasp.sobra.ui.components.PickerDialog
import com.unasp.sobra.ui.components.PrimaryButton
import com.unasp.sobra.ui.components.SectionCard
import com.unasp.sobra.ui.components.SobraDivider
import com.unasp.sobra.ui.components.SecondaryButton
import com.unasp.sobra.ui.components.SelectChip
import com.unasp.sobra.ui.components.SobraSwitch
import com.unasp.sobra.ui.components.WhiteMoneyField
import com.unasp.sobra.ui.components.WhiteTextField
import com.unasp.sobra.ui.components.sobraCard
import com.unasp.sobra.ui.theme.SobraType
import com.unasp.sobra.ui.format.toBrl
import com.unasp.sobra.ui.format.toDayMonth
import com.unasp.sobra.ui.model.Expense
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.viewmodel.DeleteScope
import com.unasp.sobra.ui.viewmodel.ExpensesViewModel
import com.unasp.sobra.ui.viewmodel.NewExpenseViewModel
import java.io.File
import java.math.BigDecimal
import java.time.YearMonth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.unasp.sobra.ui.components.MessageDialog
import com.unasp.sobra.ui.components.DialogBody
import com.unasp.sobra.ui.theme.manrope

// Parcelas, divisão de conta ("A receber") e exportar planilha: tudo o que a tela de Gastos e o formulário
// de despesa ganharam, num arquivo só.

// ---------------------------------------------------------------------------------------
// Ações da tela Gastos
// ---------------------------------------------------------------------------------------

/**
 * O que a tela Gastos precisa além da lista: o que falta receber e as ações (Recebi, apagar parcelas).
 * Os valores padrão são vazios, para as prévias e os testes não precisarem de ViewModel.
 */
class ExpensesActions(
    val receivable: List<ReceivableItem> = emptyList(),
    val actionError: String? = null,
    val onReceived: (Long) -> Unit = {},
    val onDeleteInstallment: (Expense, DeleteScope) -> Unit = { _, _ -> },
    val onDismissError: () -> Unit = {},
)

/**
 * Liga a tela ao [ExpensesViewModel]. `viewModel()` dentro da rota devolve a MESMA instância que o
 * NavHost usa (os dois leem o mesmo dono: a entrada da rota), então não há parâmetro novo no NavHost.
 * Na prévia do Android Studio não existe ViewModel: usa as ações vazias.
 */
@Composable
fun rememberExpensesActions(): ExpensesActions {
    if (LocalInspectionMode.current) return ExpensesActions()
    val vm: ExpensesViewModel = viewModel()
    return ExpensesActions(
        receivable = vm.receivable,
        actionError = vm.actionError,
        onReceived = vm::markReceived,
        onDeleteInstallment = vm::deleteInstallment,
        onDismissError = vm::dismissActionError,
    )
}

// ---------------------------------------------------------------------------------------
// Lista: linha de divisão, chip "A receber" e diálogos
// ---------------------------------------------------------------------------------------

private val PersonStyle = manrope(15, FontWeight.W700)
private val ItemTitleStyle = manrope(14, FontWeight.W600)
private val ItemMetaStyle = manrope(12, FontWeight.W500)
private val ItemValueStyle = manrope(14, FontWeight.W700)

/** Texto da linha sob a despesa dividida: "Dividido com Ana · deve R$ 80,00" ou "já recebido" (vai DENTRO do card). */
@Composable
internal fun splitCaptionText(split: ExpenseSplit): String = if (split.received) {
    stringResource(R.string.split_line_received, split.person)
} else {
    stringResource(R.string.split_line_pending, split.person, split.amount.toBrl())
}

/**
 * Moldura dos diálogos de Gastos. Redesign v2: a mesma folha inferior dos outros diálogos
 * ([PickerDialog]: raio 32, alça, tocar fora fecha). A lógica de cada diálogo não muda.
 */
@Composable
private fun ExtrasDialog(title: String, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    PickerDialog(title, onDismiss, content)
}

/** "A receber": quem deve quanto, agrupado por pessoa, com o botão "Recebi" em cada item. */
@Composable
internal fun ReceivableDialog(items: List<ReceivableItem>, onReceived: (Long) -> Unit, onDismiss: () -> Unit) {
    ExtrasDialog(stringResource(R.string.receivable_title), onDismiss) {
        if (items.isEmpty()) {
            DialogBody(stringResource(R.string.receivable_empty))
        } else {
            Text(
                stringResource(R.string.receivable_total, items.receivableTotal().toBrl()),
                style = PersonStyle, color = SobraColors.TextPrimary,
            )
            // Rolagem própria: com muitas dívidas o diálogo não pode passar da tela.
            Column(
                modifier = Modifier
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Dimens.Space12),
            ) {
                // Um card por pessoa (R4): nome e total no topo, cada item com o "Recebi".
                groupByPerson(items).forEach { debt ->
                    SectionCard(contentPadding = PaddingValues(Dimens.Space16)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(debt.person, style = PersonStyle, color = SobraColors.TextPrimary)
                            Text(debt.total.toBrl(), style = PersonStyle, color = SobraColors.TextPrimary)
                        }
                        debt.items.forEach { item ->
                            SobraDivider(Modifier.padding(vertical = Dimens.Space8))
                            ReceivableRow(item, onReceived)
                        }
                    }
                }
            }
        }
        SecondaryButton(stringResource(R.string.action_close), onDismiss)
    }
}

@Composable
private fun ReceivableRow(item: ReceivableItem, onReceived: (Long) -> Unit) {
    val description = stringResource(R.string.receivable_received_description, item.person, item.amount.toBrl())
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.Space8),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(item.title, style = ItemTitleStyle, color = SobraColors.TextPrimary, maxLines = 1)
            Text(
                stringResource(R.string.receivable_item_meta, item.date.toDayMonth(), item.amount.toBrl()),
                style = ItemMetaStyle, color = SobraColors.TextSecondary,
            )
        }
        // Chip de 44 de altura; a descrição diz a quem e quanto (o texto "Recebi" sozinho não bastaria).
        Box(modifier = Modifier.semantics { contentDescription = description }) {
            SelectChip(stringResource(R.string.receivable_received), selected = false, onClick = { onReceived(item.expenseId) })
        }
    }
}

/** Tocou numa parcela: editar, ou apagar só esta / esta e as próximas / a compra toda. */
@Composable
internal fun InstallmentDialog(
    expense: Expense,
    onEdit: () -> Unit,
    onDelete: (DeleteScope) -> Unit,
    onDismiss: () -> Unit,
) {
    val installment = expense.installment ?: return
    ExtrasDialog(expense.title, onDismiss) {
        DialogBody(stringResource(R.string.installment_dialog_body, installment.label, expense.amount.toBrl()))
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space12)) {
            PrimaryButton(stringResource(R.string.installment_edit), onEdit)
            SecondaryButton(stringResource(R.string.installment_delete_one), onClick = { onDelete(DeleteScope.OnlyThis) })
            SecondaryButton(stringResource(R.string.installment_delete_next), onClick = { onDelete(DeleteScope.ThisAndNext) })
            SecondaryButton(stringResource(R.string.installment_delete_all), onClick = { onDelete(DeleteScope.WholePurchase) })
            SecondaryButton(stringResource(R.string.action_cancel), onClick = onDismiss)
        }
    }
}

/** Erro de uma ação (Recebi, apagar). */
@Composable
internal fun ActionErrorDialog(message: String, onDismiss: () -> Unit) {
    MessageDialog(
        title = stringResource(R.string.expenses_action_error_title),
        primaryText = stringResource(R.string.action_ok),
        onPrimary = onDismiss,
        onDismiss = onDismiss,
    ) { DialogBody(message) }
}

// ---------------------------------------------------------------------------------------
// Exportar planilha (CSV local, compartilhado pelo Android)
// ---------------------------------------------------------------------------------------

/**
 * Grava o CSV do mês no cache do app e abre o compartilhamento do Android (ACTION_SEND). Nada sai do
 * aparelho por conta do app: quem recebe é o app que a pessoa escolher. Devolve false se não deu.
 *
 * O arquivo fica em `cache/exports/` (declarado em res/xml/file_paths.xml) e é entregue por FileProvider,
 * que dá ao outro app uma permissão temporária de leitura, sem abrir o armazenamento inteiro.
 */
internal fun shareExpensesCsv(context: Context, month: YearMonth, expenses: List<Expense>): Boolean = try {
    val csv = buildExpensesCsv(expenses) { context.getString(it.label) }
    val dir = File(context.cacheDir, "exports").apply { mkdirs() }
    val file = File(dir, csvFileName(month))
    file.writeBytes(csv.toByteArray(Charsets.UTF_8)) // o BOM (U+FEFF) vira os 3 bytes EF BB BF
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/csv"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.export_subject, month))
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(send, context.getString(R.string.export_chooser_title))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) // seguro se o contexto não for uma Activity
    context.startActivity(chooser)
    true
} catch (e: java.io.IOException) {
    false
} catch (e: IllegalArgumentException) {
    false // FileProvider não achou o arquivo nos paths declarados
} catch (e: android.content.ActivityNotFoundException) {
    false
}

// ---------------------------------------------------------------------------------------
// Formulário: Parcelado e Dividi com alguém
// ---------------------------------------------------------------------------------------

/** Estado e ações das duas opções extras do formulário de despesa. */
class ExpenseFormExtras(
    /** Só ao criar: editar uma parcela não muda o parcelamento. */
    val canInstall: Boolean = true,
    val installmentsOn: Boolean = false,
    val installments: Int = MIN_INSTALLMENTS,
    val onInstallmentsOn: (Boolean) -> Unit = {},
    val onInstallments: (Int) -> Unit = {},
    val installmentNote: String? = null,
    val splitOn: Boolean = false,
    val splitPerson: String = "",
    val splitAmount: BigDecimal = BigDecimal.ZERO.setScale(2),
    val onSplitOn: (Boolean) -> Unit = {},
    val onSplitPerson: (String) -> Unit = {},
    val onSplitAmount: (BigDecimal) -> Unit = {},
    val onSplitHalf: () -> Unit = {},
)

/** Liga o formulário ao [NewExpenseViewModel] da rota (mesma instância do NavHost, como em [rememberExpensesActions]). */
@Composable
fun rememberExpenseFormExtras(): ExpenseFormExtras {
    if (LocalInspectionMode.current) return ExpenseFormExtras()
    val vm: NewExpenseViewModel = viewModel()
    return ExpenseFormExtras(
        canInstall = !vm.isEditing,
        installmentsOn = vm.installmentsOn,
        installments = vm.installments,
        onInstallmentsOn = vm::changeInstallmentsOn,
        onInstallments = vm::changeInstallments,
        installmentNote = vm.installmentLabel?.let { stringResource(R.string.installments_edit_note, it) },
        splitOn = vm.splitOn,
        splitPerson = vm.splitPerson,
        splitAmount = vm.splitAmount,
        onSplitOn = vm::changeSplitOn,
        onSplitPerson = vm::changeSplitPerson,
        onSplitAmount = vm::changeSplitAmount,
        onSplitHalf = vm::splitInHalf,
    )
}

private val SwitchLabel = SobraType.BodyL
private val StepperValue = manrope(20, FontWeight.W800)
private val StepperSign = manrope(22, FontWeight.W700)
private val HintStyle = SobraType.Caption
private val StepperButtonSize = Dimens.MinTouchTarget

/** Linha "texto + interruptor", com altura mínima de 48; o leitor de tela lê o texto junto do estado. */
@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = Dimens.MinTouchTarget)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = SwitchLabel, color = SobraColors.TextPrimary)
        SobraSwitch(checked, onChange)
    }
}

/** Botão "−" ou "+" do seletor de parcelas (48×48 de toque). */
@Composable
private fun StepperButton(sign: String, description: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(StepperButtonSize)
            .sobraCard(Dimens.RadiusFull, background = SobraColors.Soft, borderColor = null)
            .then(if (enabled) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(sign, style = StepperSign, color = if (enabled) SobraColors.TextPrimary else SobraColors.TextSecondary)
    }
}

/**
 * Seções "Parcelado" (2 a 24x, com a prévia do valor de cada parcela) e "Dividi com alguém" (nome, quanto
 * a pessoa deve e o atalho "Metade"). [amount] é o valor digitado no formulário.
 */
@Composable
internal fun ExpenseFormExtrasSection(amount: BigDecimal, extras: ExpenseFormExtras) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space12)) {
        extras.installmentNote?.let { Text(it, style = HintStyle, color = SobraColors.TextSecondary) }

        if (extras.canInstall) {
            SwitchRow(stringResource(R.string.installments_switch), extras.installmentsOn, extras.onInstallmentsOn)
            if (extras.installmentsOn) {
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space8)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Dimens.Space16, Alignment.CenterHorizontally),
                    ) {
                        StepperButton(
                            "−", stringResource(R.string.installments_less),
                            enabled = extras.installments > MIN_INSTALLMENTS,
                        ) { extras.onInstallments(extras.installments - 1) }
                        Text(
                            stringResource(R.string.installments_count, extras.installments),
                            style = StepperValue, color = SobraColors.TextPrimary,
                            modifier = Modifier.defaultMinSize(minWidth = 64.dp),
                        )
                        StepperButton(
                            "+", stringResource(R.string.installments_more),
                            enabled = extras.installments < MAX_INSTALLMENTS,
                        ) { extras.onInstallments(extras.installments + 1) }
                    }
                    InstallmentPreview(amount, extras.installments)
                }
            }
        }

        SwitchRow(stringResource(R.string.split_switch), extras.splitOn, extras.onSplitOn)
        if (extras.splitOn) {
            WhiteTextField(
                label = stringResource(R.string.split_person_label),
                value = extras.splitPerson,
                onValueChange = extras.onSplitPerson,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
            )
            WhiteMoneyField(
                label = stringResource(R.string.split_amount_label),
                amount = extras.splitAmount,
                onAmountChange = extras.onSplitAmount,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.Space8)) {
                SelectChip(stringResource(R.string.split_half), selected = false, onClick = extras.onSplitHalf)
            }
            Text(stringResource(R.string.split_hint), style = HintStyle, color = SobraColors.TextSecondary)
        }
    }
}

/** "10x de R$ 100,00, uma por mês..." (ou com a 1ª parcela diferente, quando sobram centavos). */
@Composable
private fun InstallmentPreview(amount: BigDecimal, n: Int) {
    if (amount.signum() <= 0) return
    val parts = splitInstallments(amount, n)
    val text = if (parts.first().compareTo(parts.last()) == 0) {
        stringResource(R.string.installments_each, n, parts.first().toBrl())
    } else {
        stringResource(R.string.installments_each_first, parts.first().toBrl(), n - 1, parts.last().toBrl())
    }
    Text(text, style = HintStyle, color = SobraColors.TextSecondary, modifier = Modifier.fillMaxWidth())
}
