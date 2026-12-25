package pl.hedrzak.awarefit.ui

import android.database.SQLException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Zapis, który kończy się także po wyjściu z ekranu, a nieudany czeka na „Ponów”. */
class RetryableWrite(private val scope: CoroutineScope) {
    private val failed = MutableStateFlow<(suspend () -> Unit)?>(null)

    val hasFailed: Flow<Boolean> = failed.map { it != null }

    fun run(block: suspend () -> Unit) {
        failed.value = null
        scope.launch {
            try {
                block()
            } catch (_: SQLException) {
                failed.value = block
            }
        }
    }

    fun retry() {
        failed.value?.let(::run)
    }

    fun dismiss() {
        failed.value = null
    }
}
