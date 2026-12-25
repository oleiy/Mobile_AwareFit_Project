package pl.hedrzak.awarefit.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp

/** Kropki pod stronami przewijanymi w bok; bieżąca jest dłuższa i w kolorze akcentu. */
@Composable
fun PageIndicator(currentPage: Int, count: Int, description: String) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        repeat(count) { page ->
            val isCurrent = page == currentPage
            Box(
                Modifier
                    .size(width = if (isCurrent) 24.dp else 8.dp, height = 8.dp)
                    .background(if (isCurrent) colors.primary else colors.outline, CircleShape),
            )
        }
    }
}
