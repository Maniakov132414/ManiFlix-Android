package bond.maniakov.maniflix

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import bond.maniakov.maniflix.player.PlayerEngine
import bond.maniakov.maniflix.player.findActivity
import bond.maniakov.maniflix.ui.theme.ManiFlixColors

internal data class DividerBounds(val vertical: Boolean, val start: Int, val end: Int)

@Composable
internal fun windowDivider(width: Int, height: Int): DividerBounds? {
    val activity = LocalContext.current.findActivity() ?: return null
    val info by remember(activity) {
        WindowInfoTracker.getOrCreate(activity).windowLayoutInfo(activity)
    }.collectAsState(initial = null)
    val fold = info?.displayFeatures?.filterIsInstance<FoldingFeature>()?.firstOrNull { it.isSeparating }
    val bounds = if (fold != null) {
        val rect = fold.bounds
        if (fold.orientation == FoldingFeature.Orientation.VERTICAL)
            DividerBounds(true, rect.left, rect.right)
        else DividerBounds(false, rect.top, rect.bottom)
    } else if (BuildConfig.DEBUG && activity.intent.hasExtra("previewFold") && maxOf(width, height) == 2784) {
        DividerBounds(width > height, 1350, 1434)
    } else return null
    val extent = if (bounds.vertical) width else height
    return bounds.takeIf { it.start > 0 && it.end >= it.start && it.end < extent }
}

@Composable
internal fun BoxWithConstraintsScope.pane(bounds: DividerBounds?, first: Boolean): Modifier {
    if (bounds == null) return Modifier
    val offset = with(LocalDensity.current) { bounds.end.toDp() }
    val size = with(LocalDensity.current) { bounds.start.toDp() }
    return when {
        bounds.vertical && first -> Modifier.absolutePadding(right = maxWidth - size)
        bounds.vertical -> Modifier.absolutePadding(left = offset)
        first -> Modifier.absolutePadding(bottom = maxHeight - size)
        else -> Modifier.absolutePadding(top = offset)
    }
}

@Composable
internal fun CompanionControls(engine: PlayerEngine) {
    val episodes = engine.servers.getOrNull(engine.serverIndex)?.serverData.orEmpty()
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(engine.movie.name, style = MaterialTheme.typography.headlineMedium, color = ManiFlixColors.textPrimary(), maxLines = 2)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = { engine.previousEpisode() }, enabled = engine.hasPreviousEpisode) { Text("◀◀") }
            Button(onClick = { engine.togglePlayPause() }) { Text(if (engine.isPlaying) "Ⅱ" else "▶") }
            OutlinedButton(onClick = { engine.nextEpisode() }, enabled = engine.hasNextEpisode) { Text("▶▶") }
        }
        LazyVerticalGrid(columns = GridCells.Adaptive(108.dp), horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            itemsIndexed(episodes) { index, ep ->
                val active = engine.episodeIndex == index
                Button(onClick = { if (!active) engine.selectEpisode(engine.serverIndex, index) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (active) ManiFlixColors.accent() else ManiFlixColors.surfaceElevated(),
                        contentColor = if (active) androidx.compose.ui.graphics.Color.White else ManiFlixColors.textPrimary())) {
                    Text(ep.name.ifBlank { (index + 1).toString() })
                }
            }
        }
    }
}
