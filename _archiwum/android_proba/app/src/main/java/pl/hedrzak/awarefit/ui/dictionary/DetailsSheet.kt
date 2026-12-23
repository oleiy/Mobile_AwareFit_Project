package pl.hedrzak.awarefit.ui.dictionary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.data.ExerciseDetails
import pl.hedrzak.awarefit.ui.assetUri

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailsSheet(details: ExerciseDetails, onDismiss: () -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(Modifier.fillMaxHeight(0.95f)) {
            Text(
                details.exercise.name,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            PrimaryTabRow(selectedTabIndex = tab, containerColor = Color.Transparent) {
                listOf(R.string.info, R.string.history).forEachIndexed { index, title ->
                    Tab(
                        selected = tab == index,
                        onClick = { tab = index },
                        text = { Text(stringResource(title)) },
                        unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (tab == 0) Info(details) else Text(stringResource(R.string.no_history))
            }
        }
    }
}

@Composable
private fun Info(details: ExerciseDetails) {
    val missing = stringResource(R.string.missing)

    if (details.imagePaths.isEmpty()) {
        Text(stringResource(R.string.drawing_missing))
    } else {
        Frames(details.imagePaths, details.exercise.name)
    }

    val muscles = details.exercise.muscles
    Heading(R.string.main_muscle)
    Text(muscles.filter { it.primary }.joinToString { it.label }.ifEmpty { missing })
    Heading(R.string.secondary_muscles)
    Text(muscles.filterNot { it.primary }.joinToString { it.label }.ifEmpty { missing })

    Heading(R.string.instruction)
    if (details.instructionSteps.isEmpty()) Text(missing)
    details.instructionSteps.forEachIndexed { index, step -> Text("${index + 1}. $step") }

    Heading(R.string.tip)
    Text(details.tip ?: missing)
}

/** Klatki rysunku przesuwane palcem, z numerem klatki pod spodem. */
@Composable
private fun Frames(paths: List<String>, name: String) {
    val pager = rememberPagerState { paths.size }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        HorizontalPager(pager) { page ->
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                AsyncImage(
                    model = assetUri(paths[page]),
                    contentDescription = stringResource(R.string.drawing_of, name),
                    modifier = Modifier.fillMaxWidth().height(220.dp),
                )
            }
        }
        if (paths.size > 1) {
            Text(
                stringResource(R.string.frame_of, pager.currentPage + 1, paths.size),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Heading(text: Int) {
    Text(stringResource(text), style = MaterialTheme.typography.titleMedium)
}
