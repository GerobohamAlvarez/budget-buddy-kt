package com.budgetbuddy.frontend.screens

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.budgetbuddy.api.ApiException
import com.budgetbuddy.api.ErrorCodes
import com.budgetbuddy.api.LoginRequest
import com.budgetbuddy.api.PreferencesDto
import com.budgetbuddy.api.RegisterRequest
import com.budgetbuddy.frontend.AppState
import com.budgetbuddy.frontend.i18n.Language
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.i18n.error
import com.budgetbuddy.frontend.theme.LocalPalette
import com.budgetbuddy.frontend.ui.Brand
import com.budgetbuddy.frontend.ui.ErrorBanner
import com.budgetbuddy.frontend.ui.Heading
import com.budgetbuddy.frontend.ui.LabeledField
import com.budgetbuddy.frontend.ui.Muted
import com.budgetbuddy.frontend.ui.PrimaryButton
import com.budgetbuddy.frontend.ui.SelectField

/** What a visitor without a session sees: the brand on one side and the form on the other. */
@Composable
fun AuthScreen(state: AppState) {
    BoxWithConstraints {
        val wide = maxWidth >= 900.dp
        Row {
            if (wide) BrandSide(Modifier.weight(0.47f))
            Box(
                Modifier
                    .weight(0.53f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 48.dp),
                contentAlignment = Alignment.Center,
            ) { if (state.location == REGISTER) RegisterForm(state) else LoginForm(state) }
        }
    }
}

@Composable
private fun BrandSide(modifier: Modifier) {
    val texts = LocalTexts.current
    val palette = LocalPalette.current
    Column(
        modifier.fillMaxHeight().background(palette.sidebar).padding(56.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Brand(40.dp, 24.sp)
        Column(Modifier.widthIn(max = 440.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Heading(texts.claim, size = 40.sp, color = Color.White)
            Text(texts.claimDetail, color = Color(0xFFD1D5DB), fontSize = 16.sp, lineHeight = 26.sp)
        }
        Text(texts.localOnly, color = Color(0xFF9CA3AF), fontSize = 13.sp)
    }
}

/** A form that calls the API: what failed, and whether it is waiting. */
private class Submission(
    private val state: AppState,
    private val scope: CoroutineScope,
) {
    var running by mutableStateOf(false)
        private set
    var failure by mutableStateOf<Exception?>(null)
        private set

    /** Code of the error, to show it next to its field. */
    val code: String? get() = (failure as? ApiException)?.code

    fun run(call: suspend () -> Unit) {
        if (running) return
        running = true
        scope.launch {
            failure = state.attempt(call)
            running = false
        }
    }
}

@Composable
private fun rememberSubmission(state: AppState): Submission {
    val scope = rememberCoroutineScope()
    return remember { Submission(state, scope) }
}

@Composable
private fun LoginForm(state: AppState) {
    val texts = LocalTexts.current
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var checked by remember { mutableStateOf(false) }
    val submission = rememberSubmission(state)

    fun submit() {
        checked = true
        if (email.isBlank() || password.isEmpty()) return
        submission.run { state.signIn(LoginRequest(email, password)) }
    }

    fun missing(value: String) = texts.required.takeIf { checked && value.isBlank() }
    AuthForm {
        Heading(texts.signIn, size = 30.sp)
        SwitchForm(texts.noAccount, texts.registerLink) { state.goTo(REGISTER) }
        val failure = submission.failure
        if (failure != null) {
            ErrorBanner(texts.error(failure))
        } else if (state.sessionExpired) {
            ErrorBanner(texts.sessionExpired)
        }
        LabeledField(texts.email, email, { email = it }, "email", error = missing(email))
        LabeledField(
            texts.password,
            password,
            { password = it },
            "password",
            password = true,
            error = missing(password),
            onSubmit = ::submit,
        )
        PrimaryButton(texts.enter, ::submit, Modifier.fillMaxWidth().testTag("submit"), !submission.running)
        LanguagePicker(state)
    }
}

@Composable
private fun RegisterForm(state: AppState) {
    val texts = LocalTexts.current
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf("EUR") }
    var checked by remember { mutableStateOf(false) }
    val submission = rememberSubmission(state)
    val weak = password.length < MIN_PASSWORD_LENGTH

    fun submit() {
        checked = true
        if (name.isBlank() || email.isBlank() || weak) return
        val preferences = PreferencesDto(language = state.language.code, baseCurrency = currency)
        submission.run { state.register(RegisterRequest(email, password, name, preferences)) }
    }

    fun errorOf(vararg codes: String) = submission.code?.takeIf { it in codes }?.let { texts.error(it) }
    AuthForm {
        Heading(texts.createYourAccount, size = 30.sp)
        SwitchForm(texts.haveAccount, texts.signIn) { state.goTo(LOGIN) }
        submission.failure?.takeIf { submission.code !in FIELD_CODES }?.let { ErrorBanner(texts.error(it)) }
        LabeledField(
            texts.name,
            name,
            { name = it },
            "name",
            error = texts.required.takeIf { checked && name.isBlank() } ?: errorOf(ErrorCodes.INVALID_NAME),
        )
        LabeledField(
            texts.email,
            email,
            { email = it },
            "email",
            error =
                texts.required.takeIf { checked && email.isBlank() }
                    ?: errorOf(ErrorCodes.INVALID_EMAIL, ErrorCodes.EMAIL_ALREADY_REGISTERED),
        )
        LabeledField(
            texts.password,
            password,
            { password = it },
            "password",
            password = true,
            error = texts.errorWeakPassword.takeIf { checked && weak } ?: errorOf(ErrorCodes.WEAK_PASSWORD),
            onSubmit = ::submit,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SelectField(
                texts.language,
                Language.entries.map { it to it.label },
                state.language,
                state::chooseLanguage,
                "language",
                Modifier.weight(1f),
            )
            SelectField(
                texts.baseCurrency,
                currencyOptions(),
                currency,
                { currency = it },
                "currency",
                Modifier.weight(1f),
            )
        }
        Muted(texts.defaultCategoriesNote, size = 13.sp)
        PrimaryButton(texts.createAccount, ::submit, Modifier.fillMaxWidth().testTag("submit"), !submission.running)
    }
}

@Composable
private fun AuthForm(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.widthIn(max = 420.dp).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        content = content,
    )
}

@Composable
private fun SwitchForm(
    question: String,
    link: String,
    onClick: () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Muted(question, size = 15.sp)
        Text(
            link,
            Modifier.clickable(role = Role.Button, onClick = onClick).testTag("switch-form"),
            color = LocalPalette.current.accent,
            fontSize = 15.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/** Currencies a user can choose, the same in every language. */
fun currencyOptions(): List<Pair<String, String>> =
    listOf("EUR" to "EUR · €", "USD" to "USD · $", "GBP" to "GBP · £", "CHF" to "CHF")

private const val LOGIN = "/login"
private const val REGISTER = "/register"
private const val MIN_PASSWORD_LENGTH = 10
private val FIELD_CODES =
    setOf(
        ErrorCodes.INVALID_NAME,
        ErrorCodes.INVALID_EMAIL,
        ErrorCodes.EMAIL_ALREADY_REGISTERED,
        ErrorCodes.WEAK_PASSWORD,
    )

@Composable
private fun LanguagePicker(state: AppState) {
    val palette = LocalPalette.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)) {
        Text("${LocalTexts.current.language}:", color = palette.textMuted, fontSize = 14.sp)
        Language.entries.forEach { language ->
            val selected = language == state.language
            Text(
                language.label,
                Modifier
                    .clickable(role = Role.Button) { state.chooseLanguage(language) }
                    .testTag("language-${language.code}"),
                color = if (selected) palette.accent else palette.textMuted,
                fontSize = 14.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            )
        }
    }
}
