package pl.hedrzak.awarefit.ui.exercise

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.ui.component.PageIndicator
import pl.hedrzak.awarefit.ui.component.assetUri
import pl.hedrzak.awarefit.ui.component.isPhoto
import pl.hedrzak.awarefit.ui.theme.AwareColors

/** Rysunki ćwiczenia albo zdjęcie własnego. Początek i koniec ruchu, po jednym rysunku na stronie; strzałka i kropki pokazują, że jest drugi. */
@Composable
fun ExerciseDrawings(name: String, paths: List<String>) {
    paths.singleOrNull()?.takeIf { isPhoto(it) }?.let {
        ExercisePhoto(it, name)
        return
    }
    val pager = rememberPagerState { paths.size }
    val scope = rememberCoroutineScope()
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box {
            HorizontalPager(pager, beyondViewportPageCount = 1) { page ->
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    AsyncImage(
                        assetUri(paths[page]),
                        contentDescription = stringResource(R.string.details_drawing_frame, page + 1, name),
                        colorFilter = AwareColors.drawingFilter,
                        modifier = Modifier.fillMaxWidth(0.72f).aspectRatio(1f),
                    )
                }
            }
            if (pager.currentPage > 0) {
                IconButton({ scope.launch { pager.animateScrollToPage(0) } }, Modifier.align(Alignment.CenterStart)) {
                    Icon(painterResource(R.drawable.ic_chevron_left), stringResource(R.string.details_drawing_previous))
                }
            } else if (paths.size > 1) {
                IconButton({ scope.launch { pager.animateScrollToPage(1) } }, Modifier.align(Alignment.CenterEnd)) {
                    Icon(painterResource(R.drawable.ic_chevron_right), stringResource(R.string.details_drawing_next))
                }
            }
        }
        if (paths.size > 1) {
            PageIndicator(
                pager.currentPage,
                paths.size,
                stringResource(R.string.details_drawing_page, pager.currentPage + 1, paths.size),
            )
        }
    }
}
