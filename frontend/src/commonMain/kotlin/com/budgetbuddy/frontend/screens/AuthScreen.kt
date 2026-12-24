package com.budgetbuddy.frontend.screens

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.budgetbuddy.api.ErrorCodes
import com.budgetbuddy.api.LoginRequest
import com.budgetbuddy.api.PreferencesDto
import com.budgetbuddy.api.RegisterRequest
import com.budgetbuddy.frontend.AppState
import com.budgetbuddy.frontend.i18n.Language
import com.budgetbuddy.frontend.i18n.LocalFormats
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.i18n.error
import com.budgetbuddy.frontend.theme.LocalPalette
import com.budgetbuddy.frontend.theme.categoryColor
import com.budgetbuddy.frontend.ui.AreaChart
import com.budgetbuddy.frontend.ui.Brand
import com.budgetbuddy.frontend.ui.Disc
import com.budgetbuddy.frontend.ui.ErrorBanner
import com.budgetbuddy.frontend.ui.Glyph
import com.budgetbuddy.frontend.ui.Heading
import com.budgetbuddy.frontend.ui.LabeledField
import com.budgetbuddy.frontend.ui.ListRow
import com.budgetbuddy.frontend.ui.Muted
import com.budgetbuddy.frontend.ui.PillShape
import com.budgetbuddy.frontend.ui.PrimaryButton
import com.budgetbuddy.frontend.ui.RowAmount
import com.budgetbuddy.frontend.ui.SecondaryButton
import com.budgetbuddy.frontend.ui.SelectField
import com.budgetbuddy.frontend.ui.color
import com.budgetbuddy.frontend.ui.rememberSubmission

/** What a visitor without a session sees: the brand on one side and the form on the other. */
@Composable
fun AuthScreen(state: AppState) {
    val texts = LocalTexts.current
    BoxWithConstraints {
        val wide = maxWidth >= 900.dp
        Row {
            if (wide) BrandSide(Modifier.weight(0.47f))
            Box(
                Modifier
                    .weight(0.53f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .testTag("page")
                    .padding(horizontal = 24.dp, vertical = if (wide) 24.dp else 48.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(40.dp)) {
                    if (!wide) {
                        Brand()
                        if (state.location != REGISTER) Heading(texts.claim, size = 32.sp)
                    }
                    if (state.location == REGISTER) RegisterForm(state) else LoginForm(state)
                }
            }
        }
    }
}

@Composable
private fun BrandSide(modifier: Modifier) {
    val texts = LocalTexts.current
    Column(
        modifier
            .fillMaxHeight()
            .background(LocalPalette.current.surface)
            .padding(48.dp),
        verticalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        Brand()
        Heading(texts.claim, Modifier.widthIn(max = 460.dp), size = 38.sp)
        // The example gives up what the window does not have.
        Sample(Modifier.weight(1f, fill = false))
        Muted(texts.localOnly)
    }
}

/** What the app looks like with data, all of it invented. */
@Composable
private fun Sample(modifier: Modifier) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    val palette = LocalPalette.current
    val worth = listOf(230_000L, 307_700L, 385_200L, 464_400L, 543_900L, 621_900L, 696_630L)
    val (food, work) = "#BE185D" to "#15803D"
    Column(
        modifier
            .widthIn(max = 440.dp)
            .background(palette.background, PillShape)
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Muted("${texts.yourMoney} · ${texts.sample}")
        Heading(formats.money(worth.last()), size = 34.sp)
        AreaChart(worth, palette.positive, texts.sample, Modifier.weight(1f, fill = false).height(150.dp))
        ListRow("Mercadona", texts.iconNames["food"].orEmpty(), icon = {
            Disc(Glyph.CART, categoryColor(food, palette))
        }) { RowAmount(formats.money(-26_435)) }
        ListRow(texts.iconNames["work"].orEmpty(), texts.income, icon = {
            Disc(Glyph.BRIEFCASE, categoryColor(work, palette))
        }) { RowAmount(formats.money(185_000, signed = true), palette.positive) }
    }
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
        val failure = submission.failure
        if (failure != null) {
            ErrorBanner(texts.error(failure))
        } else if (state.sessionExpired) {
            ErrorBanner(texts.sessionExpired)
        }
        if (state.restored) Muted(texts.restored, Modifier.testTag("restored"))
        LabeledField(texts.email, email, {
            email = it
        }, "email", error = missing(email), keyboard = KeyboardType.Email, startsFocused = true)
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
        SecondaryButton(texts.registerLink, { state.goTo(REGISTER) }, Modifier.fillMaxWidth().testTag("switch-form"))
        state.installation?.let { RestoreFileButton(state, it, Modifier.fillMaxWidth()) }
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
        submission.failure?.takeIf { submission.code !in FIELD_CODES }?.let { ErrorBanner(texts.error(it)) }
        LabeledField(
            texts.name,
            name,
            { name = it },
            "name",
            startsFocused = true,
            error = texts.required.takeIf { checked && name.isBlank() } ?: errorOf(ErrorCodes.INVALID_NAME),
        )
        LabeledField(
            texts.email,
            email,
            { email = it },
            "email",
            keyboard = KeyboardType.Email,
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
            note = texts.passwordHint,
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
        SecondaryButton(texts.haveAccount, { state.goTo(LOGIN) }, Modifier.fillMaxWidth().testTag("switch-form"))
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

/** Currencies a user can choose, the same in every language. */
fun currencyOptions(): List<Pair<String, String>> =
    listOf("EUR" to "EUR · €", "USD" to "USD · $", "GBP" to "GBP · £", "CHF" to "CHF")

private const val LOGIN = "/login"
private const val REGISTER = "/register"
internal const val MIN_PASSWORD_LENGTH = 10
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
                color = if (selected) palette.text else palette.textMuted,
                fontSize = 14.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            )
        }
    }
}
