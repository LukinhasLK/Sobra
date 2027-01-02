package com.unasp.sobra.ui.screens.auth

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.autofill.ContentType
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.unasp.sobra.R
import com.unasp.sobra.perdidinho.Mood
import com.unasp.sobra.ui.components.ErrorText
import com.unasp.sobra.ui.components.InfoText
import com.unasp.sobra.ui.components.FooterActions
import com.unasp.sobra.ui.components.FormScreen
import com.unasp.sobra.ui.components.PrimaryButton
import com.unasp.sobra.ui.components.SoftField
import com.unasp.sobra.ui.components.TextLink
import com.unasp.sobra.ui.components.TopBar
import com.unasp.sobra.ui.perdidinho.PerdidinhoFigure
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraTheme
import com.unasp.sobra.ui.theme.SobraType
import com.unasp.sobra.ui.theme.Spacing

// TODO: regras de validação (e-mail válido, tamanho mínimo da senha, senhas iguais) e a
//  aparência das mensagens de erro não foram definidas no design.

// Teclados: "Próximo" leva ao campo seguinte e "Concluir" no último campo envia o formulário.
// Sem autocorreção em e-mail e senha (o corretor estraga endereços e senhas).
private val EmailNextKeyboard = KeyboardOptions(
    keyboardType = KeyboardType.Email, imeAction = ImeAction.Next, autoCorrectEnabled = false,
)
private val EmailDoneKeyboard = EmailNextKeyboard.copy(imeAction = ImeAction.Done)
private val PasswordNextKeyboard = KeyboardOptions(
    keyboardType = KeyboardType.Password, imeAction = ImeAction.Next, autoCorrectEnabled = false,
)
private val PasswordDoneKeyboard = PasswordNextKeyboard.copy(imeAction = ImeAction.Done)
private val NameKeyboard = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next)

// Redesign v2 (pacote C, proposta 3.2): mini-Perdidinho à esquerda, título TitleL, corpo Body.
private val AuthFigureSize = 56.dp

/**
 * Cabeçalho das telas de entrada (redesign v2): TopBar com voltar → 8 → mini-Perdidinho 56 →
 * 16 → título TitleL + subtítulo Body → 32. O humor do mascote acompanha a tela: preocupado
 * quando há erro, feliz quando há aviso bom (ex.: link enviado), normal no resto.
 */
@Composable
private fun AuthIntro(
    title: String,
    description: String,
    onBack: () -> Unit,
    mood: Mood,
) {
    TopBar(title = null, onBack = onBack)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = Dimens.ScreenMargin, top = Spacing.xs, end = Dimens.ScreenMargin, bottom = Spacing.xl),
    ) {
        // Decorativo: o título já diz onde a pessoa está.
        PerdidinhoFigure(mood = mood, size = AuthFigureSize, contentDescription = null)
        Spacer(Modifier.height(Spacing.md))
        Text(
            title, style = SobraType.TitleL, color = SobraColors.TextPrimary,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(Spacing.xs))
        Text(description, style = SobraType.Body, color = SobraColors.TextSecondary)
    }
}

private fun authMood(errorMessage: String?, infoMessage: String? = null): Mood = when {
    errorMessage != null -> Mood.Worried
    infoMessage != null -> Mood.Happy
    else -> Mood.Normal
}

/**
 * Linha "Pergunta? **Ação**" do rodapé (ex.: "Já tenho conta. Fazer login"). A linha inteira é um
 * botão com 48 de altura mínima; o texto da ação fica em TealDark (contraste AA sobre o fundo).
 */
@Composable
private fun ColumnScope.FooterPrompt(question: String, action: String, onClick: () -> Unit) {
    val text = buildAnnotatedString {
        withStyle(SpanStyle(color = SobraColors.TextSecondary)) { append(question) }
        append(" ")
        withStyle(SpanStyle(color = SobraColors.TealDark, fontWeight = FontWeight.W700)) { append(action) }
    }
    Text(
        text = text,
        style = SobraType.Body,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .align(Alignment.CenterHorizontally)
            .heightIn(min = Dimens.MinTouchTarget)
            .clip(RoundedCornerShape(Dimens.RadiusFull))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.md, vertical = Spacing.sm),
    )
}

/** Coluna dos campos: padding horizontal 24, gap 16. */
@Composable
private fun AuthForm(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.ScreenMargin),
        verticalArrangement = Arrangement.spacedBy(Dimens.Space16),
    ) { content() }
}

/** 05 Login. Tela sem estado: tudo que muda chega por parâmetro e sai por callback. */
@Composable
fun LoginScreen(
    email: String,
    onEmailChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    passwordVisible: Boolean,
    onTogglePasswordVisibility: () -> Unit,
    onBack: () -> Unit,
    onForgotPassword: () -> Unit,
    onLogin: () -> Unit,
    onCreateAccount: () -> Unit,
    modifier: Modifier = Modifier,
    errorMessage: String? = null,
    loading: Boolean = false,
    // Aviso em Teal (ex.: "Sua conta foi excluída."), no mesmo lugar do erro.
    infoMessage: String? = null,
) {
    FormScreen(
        modifier = modifier,
        footer = {
            FooterActions(gap = Spacing.xs) {
                // Enquanto a API responde, o texto mostra que o toque foi recebido.
                PrimaryButton(stringResource(if (loading) R.string.action_logging_in else R.string.action_login), onLogin)
                FooterPrompt(
                    question = stringResource(R.string.rd_c_login_no_account),
                    action = stringResource(R.string.action_create_account),
                    onClick = onCreateAccount,
                )
            }
        },
    ) {
        AuthIntro(
            title = stringResource(R.string.login_title),
            description = stringResource(R.string.login_description),
            onBack = onBack,
            mood = authMood(errorMessage, infoMessage),
        )
        AuthForm {
            SoftField(
                label = stringResource(R.string.field_email),
                value = email,
                onValueChange = onEmailChange,
                placeholder = stringResource(R.string.login_email_placeholder),
                keyboardOptions = EmailNextKeyboard,
                contentType = ContentType.EmailAddress,
            )
            SoftField(
                label = stringResource(R.string.field_password),
                value = password,
                onValueChange = onPasswordChange,
                placeholder = stringResource(R.string.login_password_placeholder),
                keyboardOptions = PasswordDoneKeyboard,
                keyboardActions = KeyboardActions(onDone = { onLogin() }),
                contentType = ContentType.Password,
                // Esconde os caracteres com bolinhas enquanto a senha não está visível.
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailing = {
                    TextLink(
                        text = stringResource(if (passwordVisible) R.string.action_hide else R.string.action_show),
                        onClick = onTogglePasswordVisibility,
                    )
                },
            )
            TextLink(
                text = stringResource(R.string.login_forgot_password),
                onClick = onForgotPassword,
                modifier = Modifier
                    .align(Alignment.End)
                    .clip(RoundedCornerShape(Dimens.RadiusFull))
                    .padding(vertical = Spacing.xxs),
                textAlign = TextAlign.End,
            )
            ErrorText(errorMessage)
            InfoText(infoMessage)
        }
    }
}

/** 06 Cadastro. */
@Composable
fun RegisterScreen(
    name: String,
    onNameChange: (String) -> Unit,
    email: String,
    onEmailChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    confirmPassword: String,
    onConfirmPasswordChange: (String) -> Unit,
    onBack: () -> Unit,
    onCreateAccount: () -> Unit,
    onGoToLogin: () -> Unit,
    modifier: Modifier = Modifier,
    errorMessage: String? = null,
    loading: Boolean = false,
    passwordVisible: Boolean = false,
    onTogglePasswordVisibility: () -> Unit = {},
) {
    val passwordTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation()
    FormScreen(
        modifier = modifier,
        footer = {
            FooterActions(gap = Spacing.xs) {
                PrimaryButton(
                    stringResource(if (loading) R.string.action_creating_account else R.string.action_create_account),
                    onCreateAccount,
                )
                FooterPrompt(
                    question = stringResource(R.string.register_have_account),
                    action = stringResource(R.string.register_login_link),
                    onClick = onGoToLogin,
                )
            }
        },
    ) {
        AuthIntro(
            title = stringResource(R.string.register_title),
            description = stringResource(R.string.register_description),
            onBack = onBack,
            mood = authMood(errorMessage),
        )
        AuthForm {
            SoftField(
                label = stringResource(R.string.field_full_name),
                value = name,
                onValueChange = onNameChange,
                placeholder = stringResource(R.string.register_name_placeholder),
                keyboardOptions = NameKeyboard,
                contentType = ContentType.PersonFullName,
            )
            SoftField(
                label = stringResource(R.string.field_email),
                value = email,
                onValueChange = onEmailChange,
                placeholder = stringResource(R.string.register_email_placeholder),
                keyboardOptions = EmailNextKeyboard,
                contentType = ContentType.EmailAddress,
            )
            SoftField(
                label = stringResource(R.string.field_password),
                value = password,
                onValueChange = onPasswordChange,
                placeholder = stringResource(R.string.register_password_placeholder),
                keyboardOptions = PasswordNextKeyboard,
                visualTransformation = passwordTransformation,
                contentType = ContentType.NewPassword,
                // A regra aparece antes do erro, não depois (a API exige 8 a 64 caracteres).
                helper = stringResource(R.string.register_password_hint),
                trailing = {
                    TextLink(
                        text = stringResource(if (passwordVisible) R.string.action_hide else R.string.action_show),
                        onClick = onTogglePasswordVisibility,
                    )
                },
            )
            SoftField(
                label = stringResource(R.string.field_confirm_password),
                value = confirmPassword,
                onValueChange = onConfirmPasswordChange,
                placeholder = stringResource(R.string.register_confirm_placeholder),
                keyboardOptions = PasswordDoneKeyboard,
                keyboardActions = KeyboardActions(onDone = { onCreateAccount() }),
                visualTransformation = passwordTransformation,
                contentType = ContentType.NewPassword,
            )
            ErrorText(errorMessage)
        }
    }
}

/** 07 Recuperar senha. */
@Composable
fun RecoverPasswordScreen(
    email: String,
    onEmailChange: (String) -> Unit,
    onBack: () -> Unit,
    onSend: () -> Unit,
    onBackToLogin: () -> Unit,
    modifier: Modifier = Modifier,
    errorMessage: String? = null,
    infoMessage: String? = null,
    loading: Boolean = false,
) {
    // TODO: o estado depois do envio (confirmação, erro) não existe no Figma.
    FormScreen(
        modifier = modifier,
        footer = {
            FooterActions(gap = Spacing.xs) {
                PrimaryButton(stringResource(if (loading) R.string.action_sending else R.string.recover_send), onSend)
                Text(
                    text = stringResource(R.string.recover_back_to_login),
                    style = SobraType.Body.copy(fontWeight = FontWeight.W700),
                    color = SobraColors.TealDark,
                    modifier = Modifier
                        .heightIn(min = Dimens.MinTouchTarget)
                        .clip(RoundedCornerShape(Dimens.RadiusFull))
                        .clickable(role = Role.Button, onClick = onBackToLogin)
                        .padding(horizontal = Spacing.md, vertical = Spacing.sm),
                )
            }
        },
    ) {
        AuthIntro(
            title = stringResource(R.string.recover_title),
            description = stringResource(R.string.recover_description),
            onBack = onBack,
            mood = authMood(errorMessage, infoMessage),
        )
        AuthForm {
            SoftField(
                label = stringResource(R.string.recover_email_label),
                value = email,
                onValueChange = onEmailChange,
                placeholder = stringResource(R.string.register_email_placeholder),
                keyboardOptions = EmailDoneKeyboard,
                keyboardActions = KeyboardActions(onDone = { onSend() }),
                contentType = ContentType.EmailAddress,
            )
            ErrorText(errorMessage)
            // Confirmação do envio (o design não define o estado pós-envio).
            InfoText(infoMessage)
        }
    }
}

@Preview(widthDp = 402, heightDp = 874)
@Composable
private fun LoginScreenPreview() {
    SobraTheme {
        LoginScreen(
            email = "", onEmailChange = {}, password = "", onPasswordChange = {},
            passwordVisible = false, onTogglePasswordVisibility = {},
            onBack = {}, onForgotPassword = {}, onLogin = {}, onCreateAccount = {},
        )
    }
}

@Preview(widthDp = 402, heightDp = 874)
@Composable
private fun RegisterScreenPreview() {
    SobraTheme {
        RegisterScreen(
            name = "", onNameChange = {}, email = "", onEmailChange = {},
            password = "", onPasswordChange = {}, confirmPassword = "", onConfirmPasswordChange = {},
            onBack = {}, onCreateAccount = {}, onGoToLogin = {},
        )
    }
}

@Preview(widthDp = 402, heightDp = 874)
@Composable
private fun RecoverPasswordScreenPreview() {
    SobraTheme {
        RecoverPasswordScreen(email = "", onEmailChange = {}, onBack = {}, onSend = {}, onBackToLogin = {})
    }
}
