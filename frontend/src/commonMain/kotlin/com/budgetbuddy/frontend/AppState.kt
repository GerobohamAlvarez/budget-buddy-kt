package com.budgetbuddy.frontend

import kotlin.time.Duration.Companion.minutes
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlinx.coroutines.CancellationException

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

import com.budgetbuddy.api.ApiException
import com.budgetbuddy.api.BudgetBuddyClient
import com.budgetbuddy.api.ErrorCodes
import com.budgetbuddy.api.LoginRequest
import com.budgetbuddy.api.PasswordRequest
import com.budgetbuddy.api.PreferencesDto
import com.budgetbuddy.api.ProfileDto
import com.budgetbuddy.api.RegisterRequest
import com.budgetbuddy.api.UpdateProfileRequest
import com.budgetbuddy.frontend.i18n.Formats
import com.budgetbuddy.frontend.i18n.Language
import com.budgetbuddy.frontend.i18n.Period
import com.budgetbuddy.frontend.i18n.Texts
import com.budgetbuddy.frontend.theme.ThemeMode

/** The pages behind the login, with their path in the address. */
enum class Page(
    val path: String,
    val title: (Texts) -> String,
) {
    DASHBOARD("/dashboard", Texts::dashboard),
    TRANSACTIONS("/transactions", Texts::transactions),
    ACCOUNTS("/accounts", Texts::accounts),
    INVESTMENTS("/investments", Texts::investments),
    CATEGORIES("/categories", Texts::categories),
    RECURRING("/recurring", Texts::recurring),
    BUDGETS("/budgets", Texts::budgets),
    GOALS("/goals", Texts::goals),
    IMPORT("/import", Texts::import),
    PROFILE("/profile", Texts::profile),
    MORE("/more", Texts::more),
    ;

    companion object {
        fun of(location: String): Page = entries.firstOrNull { it.path == location.substringBefore('?') } ?: DASHBOARD
    }
}

/** Something that has just been done. [undo] puts it back as it was, if that can be done. */
class Notice(
    val text: String,
    val undo: (suspend () -> Unit)? = null,
)

/** State shared by every screen: session, preferences and current page. */
class AppState(
    private val platform: ClientPlatform,
) {
    var token: String? by mutableStateOf(platform.read(TOKEN))
        private set

    /** The signed-in user; null while it loads. */
    var profile: ProfileDto? by mutableStateOf(null)
        private set

    /** The last session ended by itself, not because the user signed out. */
    var sessionExpired: Boolean by mutableStateOf(false)
        private set

    var language: Language by mutableStateOf(Language.of(platform.read(LANGUAGE)))
        private set

    var theme: ThemeMode by mutableStateOf(ThemeMode.of(platform.read(THEME)))
        private set

    var location: String by mutableStateOf(platform.location)
        private set

    /** Grows when something is recorded from outside the page in sight, so that it loads again. */
    var changes: Int by mutableIntStateOf(0)
        private set

    /** What the user reads for a few seconds at the bottom of the app. */
    var notice: Notice? by mutableStateOf(null)
        private set

    /** The user asked to record something from outside the pages. */
    var recording: Boolean by mutableStateOf(false)

    /** Null until this visit renews the session it found. */
    private var renewedAt: TimeMark? = null

    /** The part in sight of each page that has several. */
    val tabs = mutableStateMapOf<Page, String>()

    /** The days that the chart of the funds shows. */
    var fundsPeriod: Period by mutableStateOf(Period.All)

    private val visited = mutableMapOf<Page, String>()

    /** Today in the calendar of the user, as `2026-12-23`. */
    val today: String get() = platform.today()

    val page: Page get() = Page.of(location)

    val preferences: PreferencesDto get() = profile?.preferences ?: PreferencesDto(language = language.code)

    val formats: Formats get() = Formats(language, preferences.dateFormat, preferences.baseCurrency)

    val api = BudgetBuddyClient(platform.http, token = { token })

    init {
        platform.onLocationChange(::show)
        platform.onNewTransaction { recording = token != null }
    }

    /** Goes to [target] as the user left it, with its filters. The investments always start with all the funds. */
    fun open(target: Page) = goTo(visited[target].takeIf { target != Page.INVESTMENTS } ?: target.path)

    fun tell(done: Notice?) {
        notice = done
    }

    fun reload() {
        changes++
    }

    fun goTo(path: String) {
        platform.location = path
        show(path)
    }

    fun chooseLanguage(choice: Language) {
        language = choice
        platform.write(LANGUAGE, choice.code)
    }

    suspend fun signIn(request: LoginRequest) = start(api.login(request).token)

    suspend fun register(request: RegisterRequest) = start(api.register(request).token)

    suspend fun loadProfile() = show(api.profile())

    suspend fun rename(name: String) {
        api.updateProfile(UpdateProfileRequest(name))
        profile = profile?.copy(name = name.trim())
    }

    /** Applies [preferences] at once, and puts back the previous ones if the server refuses them. */
    suspend fun changePreferences(preferences: PreferencesDto) {
        val before = profile ?: return
        show(before.copy(preferences = preferences))
        try {
            api.changePreferences(preferences)
        } catch (failure: Exception) {
            show(before)
            throw failure
        }
    }

    /** Changes the password; the server ends the other sessions and gives this one a new token. */
    suspend fun changePassword(request: PasswordRequest) {
        keepSession(api.changePassword(request).token)
    }

    suspend fun pickFile(): PickedFile? = platform.pickFile()

    fun saveFile(
        name: String,
        text: String,
    ) = platform.saveFile(name, text)

    /** [instant], in UTC, in the clock of the user, as `2026-12-23T09:41`. */
    fun localTime(instant: String): String = platform.localTime(instant)

    fun copy(text: String) = platform.copy(text)

    /** Something this browser keeps for the screens, like the columns of a statement. */
    fun recall(key: String): String? = platform.read("bb.$key")

    fun keep(
        key: String,
        value: String,
    ) = platform.write("bb.$key", value)

    val installation: Installation? get() = platform.installation

    val mcpUrl: String get() = platform.mcpUrl

    /** All the data have just been replaced with those of a backup. */
    var restored: Boolean by mutableStateOf(false)
        private set

    /** Who was signed in may not exist in the data that were restored. */
    fun endRestored() {
        signOut()
        restored = true
    }

    fun signOut() {
        end()
        sessionExpired = false
    }

    /**
     * Runs a call to the API and returns what failed, or null. A session that is no longer valid ends
     * here, so every screen goes back to the login.
     */
    suspend fun attempt(call: suspend () -> Unit): Exception? =
        try {
            renewSession()
            call()
            null
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            if (failure is ApiException && failure.code == ErrorCodes.UNAUTHORIZED && token != null) {
                end()
                sessionExpired = true
            }
            failure
        }

    /** While the user works, a session that would end within the hour goes on. If it fails, it is not a problem yet. */
    private suspend fun renewSession() {
        if (token == null || renewedAt.let { it != null && it.elapsedNow() < RENEW_AFTER }) return
        renewedAt = TimeSource.Monotonic.markNow()
        val before = token
        try {
            val renewed = api.renewSession().token
            // The user may have signed out, or changed the password, in the meantime.
            if (token == before) keepSession(renewed)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // The call that follows says what happens.
        }
    }

    private fun keepSession(newToken: String) {
        token = newToken
        renewedAt = TimeSource.Monotonic.markNow()
        platform.write(TOKEN, newToken)
    }

    private fun show(path: String) {
        location = path
        if (token != null) visited[page] = path
    }

    private fun start(newToken: String) {
        sessionExpired = false
        restored = false
        profile = null
        keepSession(newToken)
        open(Page.DASHBOARD)
    }

    private fun end() {
        token = null
        profile = null
        visited.clear()
        notice = null
        recording = false
        platform.write(TOKEN, null)
        goTo("/login")
    }

    private fun show(loaded: ProfileDto) {
        profile = loaded
        chooseLanguage(Language.of(loaded.preferences.language))
        theme = ThemeMode.of(loaded.preferences.theme)
        platform.write(THEME, theme.code)
    }

    private companion object {
        val RENEW_AFTER = 15.minutes
        const val TOKEN = "bb.token"
        const val LANGUAGE = "bb.language"
        const val THEME = "bb.theme"
    }
}
