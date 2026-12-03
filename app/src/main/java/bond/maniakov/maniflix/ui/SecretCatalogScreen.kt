package bond.maniakov.maniflix.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import bond.maniakov.maniflix.data.AppPreferences
import bond.maniakov.maniflix.data.AppState
import bond.maniakov.maniflix.data.ManiFlixApi
import bond.maniakov.maniflix.model.MovieItem
import kotlinx.coroutines.CancellationException

@Composable
internal fun SecretCatalogScreen(
    bottomContentPadding: Dp,
    onMovieClick: (String, MovieItem) -> Unit
) {
    if (!AppState.secretMode) return

    var genre by rememberSaveable { mutableStateOf("") }
    var genreQuery by remember { mutableStateOf("") }
    var showGenres by remember { mutableStateOf(false) }
    var tags by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var genreFailed by remember { mutableStateOf(false) }
    LaunchedEffect(showGenres, genreQuery) {
        if (showGenres) {
            tags = emptyList()
            genreFailed = false
            try {
                kotlinx.coroutines.delay(220)
                tags = ManiFlixApi.fetchSecretGenres(genreQuery)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                genreFailed = true
            }
        }
    }
    var page by rememberSaveable { mutableIntStateOf(1) }
    var retry by remember { mutableIntStateOf(0) }
    var result by remember(page, retry, genre) { mutableStateOf<Pair<List<MovieItem>, Int>?>(null) }
    var failed by remember(page, retry, genre) { mutableStateOf(false) }
    val gridState = rememberLazyGridState()

    LaunchedEffect(page, retry, genre) {
        gridState.scrollToItem(0)
        try {
            result = ManiFlixApi.fetchSecretMovies(page, genre)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            failed = true
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(148.dp),
        state = gridState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = bottomContentPadding + 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Text(AppPreferences.tr("Bí mật", "Secret"))
                Button(onClick = { showGenres = !showGenres }) { Text("Thể loại") }
                if (showGenres) {
                    androidx.compose.material3.OutlinedTextField(
                        value = genreQuery,
                        onValueChange = { genreQuery = it },
                        label = { Text("Tìm thể loại") },
                        singleLine = true
                    )
                    Button(onClick = { genre = ""; page = 1; showGenres = false }) { Text("Tất cả") }
                    if (genreFailed) Text("Không tải được thể loại.")
                    for ((slug, label) in tags.take(60)) {
                        Button(onClick = { genre = slug; page = 1; showGenres = false }) { Text(label) }
                    }
                }
                when {
                    failed -> Button(onClick = { retry++ }) {
                        Text(AppPreferences.tr("Thử lại", "Retry"))
                    }
                    result == null -> Text(AppPreferences.tr("Đang tải…", "Loading…"))
                    result?.first.isNullOrEmpty() -> Text(AppPreferences.tr("Chưa có nội dung.", "No titles."))
                }
            }
        }
        val movies = result?.first.orEmpty().distinctBy { it.slug }
        items(movies, key = { it.slug }) { movie ->
            MoviePosterCard(movie) { onMovieClick(movie.slug, movie) }
        }
        val totalPages = result?.second ?: 1
        if (totalPages > 1) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(onClick = { page-- }, enabled = page > 1) {
                        Text(AppPreferences.tr("Trang trước", "Previous"))
                    }
                    Text("$page / $totalPages")
                    Button(onClick = { page++ }, enabled = page < totalPages) {
                        Text(AppPreferences.tr("Trang sau", "Next"))
                    }
                }
            }
        }
    }
}

@Composable
internal fun rememberSecretModeChange(): (Boolean) -> Unit {
    var step by remember { mutableIntStateOf(-1) }
    val prompts = listOf(
        Triple("Một góc riêng của ManiFlix", "Danh mục này có nội dung dành cho người trưởng thành.", "Tiếp tục"),
        Triple("Hiện trên thiết bị này?", "Phim từ đây có thể xuất hiện trong Tiếp tục xem khi Bí mật đang bật.", "Mình hiểu"),
        Triple("Mở cửa nhé?", "Bạn có thể đóng lại bất cứ lúc nào trong Cài đặt.", "Mở Bí mật")
    )
    if (step >= 0) {
        val (title, message, action) = prompts[step]
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { step = -1 },
            title = { Text(title) },
            text = { Text(message) },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { step = -1 }) { Text("Để sau") } },
            confirmButton = {
                Button(onClick = {
                    if (step == prompts.lastIndex) {
                        AppState.setSecretModeEnabled(true)
                        step = -1
                    } else step++
                }) { Text(action) }
            }
        )
    }
    return { enabled ->
        if (enabled) step = 0 else AppState.setSecretModeEnabled(false)
    }
}
