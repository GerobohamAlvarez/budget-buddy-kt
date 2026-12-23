package com.budgetbuddy.frontend.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.budgetbuddy.frontend.AppState
import com.budgetbuddy.frontend.i18n.Language
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.theme.LocalPalette
import com.budgetbuddy.frontend.ui.Brand
import com.budgetbuddy.frontend.ui.Heading
import com.budgetbuddy.frontend.ui.LabeledField
import com.budgetbuddy.frontend.ui.PrimaryButton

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
            ) { LoginForm(state) }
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

@Composable
private fun LoginForm(state: AppState) {
    val texts = LocalTexts.current
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    Column(Modifier.widthIn(max = 400.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Heading(texts.signIn, size = 30.sp)
        LabeledField(texts.email, email, { email = it }, "email")
        LabeledField(texts.password, password, { password = it }, "password", password = true, onSubmit = {})
        PrimaryButton(texts.enter, {}, Modifier.fillMaxWidth().testTag("submit"))
        LanguagePicker(state)
    }
}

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
