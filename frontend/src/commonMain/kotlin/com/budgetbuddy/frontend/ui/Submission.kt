package com.budgetbuddy.frontend.ui

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import io.ktor.client.request.get

import com.budgetbuddy.api.ApiException
import com.budgetbuddy.frontend.AppState
import com.budgetbuddy.frontend.Notice

/** A form that calls the API: what failed, and whether it is waiting. */
class Submission(
    private val state: AppState,
    private val scope: CoroutineScope,
) {
    var running by mutableStateOf(false)
        private set
    var failure by mutableStateOf<Exception?>(null)
        private set

    /** Code of the error, to show it next to its field. */
    val code: String? get() = (failure as? ApiException)?.code

    /** Runs [call] unless another one is running, and tells the user [done] if it worked. */
    fun run(
        done: Notice? = null,
        call: suspend () -> Unit,
    ) {
        if (running) return
        running = true
        scope.launch {
            failure = state.attempt(call)
            if (failure == null && done != null) state.tell(done)
            running = false
        }
    }
}

@Composable
fun rememberSubmission(state: AppState): Submission {
    val scope = rememberCoroutineScope()
    return remember { Submission(state, scope) }
}
