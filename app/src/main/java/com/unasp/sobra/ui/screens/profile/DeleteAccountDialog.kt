package com.unasp.sobra.ui.screens.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import com.unasp.sobra.R
import com.unasp.sobra.ui.components.DestructiveButton
import com.unasp.sobra.ui.components.DialogBody
import com.unasp.sobra.ui.components.ErrorText
import com.unasp.sobra.ui.components.PickerDialog
import com.unasp.sobra.ui.components.PrimaryButton
import com.unasp.sobra.ui.components.SoftField
import com.unasp.sobra.ui.components.TextLink
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.SobraTheme

private val PasswordKeyboard = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done)

/**
 * Confirmação de "Excluir conta": explica que é para sempre e pede a senha.
 * Mesmo padrão do "Sair da conta": o botão em destaque é o seguro (Cancelar); o de excluir fica
 * em vermelho, desligado enquanto a senha está vazia ou a API responde.
 */
@Composable
fun DeleteAccountDialog(
    deleting: Boolean,
    passwordError: String?,
    errorMessage: String?,
    onConfirm: (password: String) -> Unit,
    onPasswordChange: () -> Unit,
    onDismiss: () -> Unit,
) {
    // A senha fica só em memória (remember, não rememberSaveable), como no login.
    var password by remember { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    val canDelete = password.isNotEmpty() && !deleting
    // Enquanto exclui, tocar fora ou "voltar" não fecha o diálogo (a resposta ainda vai chegar).
    val dismiss = { if (!deleting) onDismiss() }

    PickerDialog(stringResource(R.string.profile_delete_title), dismiss) {
        DialogBody(stringResource(R.string.profile_delete_body))
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space8)) {
            SoftField(
                label = stringResource(R.string.field_password),
                value = password,
                onValueChange = { password = it; onPasswordChange() },
                placeholder = stringResource(R.string.login_password_placeholder),
                keyboardOptions = PasswordKeyboard,
                keyboardActions = KeyboardActions(
                    onDone = { if (canDelete) onConfirm(password) },
                ),
                contentType = ContentType.Password,
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                helper = if (passwordError == null) stringResource(R.string.profile_delete_password_hint) else null,
                trailing = {
                    TextLink(
                        text = stringResource(if (passwordVisible) R.string.action_hide else R.string.action_show),
                        onClick = { passwordVisible = !passwordVisible },
                    )
                },
            )
            // "Senha incorreta." aparece logo abaixo do campo, no lugar da dica.
            ErrorText(passwordError)
        }
        ErrorText(errorMessage)
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.Space12)) {
            PrimaryButton(stringResource(R.string.action_cancel), dismiss)
            DestructiveButton(
                text = stringResource(if (deleting) R.string.profile_deleting_account else R.string.profile_delete_account),
                onClick = { onConfirm(password) },
                enabled = canDelete,
            )
        }
    }
}

@Preview
@Composable
private fun DeleteAccountDialogPreview() {
    SobraTheme {
        DeleteAccountDialog(
            deleting = false, passwordError = "Senha incorreta.", errorMessage = null,
            onConfirm = {}, onPasswordChange = {}, onDismiss = {},
        )
    }
}
