package com.cinemahub.app.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.cinemahub.app.domain.model.Movie
import com.cinemahub.app.presentation.components.MovieCard
import com.cinemahub.app.presentation.components.MovieFilterPanel
import com.cinemahub.app.presentation.components.MovieSortOrder
import com.cinemahub.app.presentation.components.filterAndSortMovies
import com.cinemahub.app.presentation.viewmodel.SearchViewModel
import com.cinemahub.app.ui.theme.BackgroundPrimary
import com.cinemahub.app.ui.theme.BackgroundSecondary
import com.cinemahub.app.ui.theme.BackgroundTertiary
import com.cinemahub.app.ui.theme.ErrorColor
import com.cinemahub.app.ui.theme.PrimaryRed
import com.cinemahub.app.ui.theme.TextPrimary
import com.cinemahub.app.ui.theme.TextSecondary

@Composable
fun SearchScreen(viewModel: SearchViewModel = hiltViewModel(), onMovieClick: (Movie) -> Unit = {}, onBackClick: () -> Unit = {}) {
    val query by viewModel.searchQuery.collectAsState()
    val results by viewModel.searchResults.collectAsState()
    val loading by viewModel.isLoading.collectAsState()
    val error by viewModel.errorMessage.collectAsState()
    var genre by remember { mutableStateOf("الكل") }
    var year by remember { mutableStateOf("") }
    var minimum by remember { mutableFloatStateOf(0f) }
    var order by remember { mutableStateOf(MovieSortOrder.NEWEST) }
    val visible = remember(results, genre, year, minimum, order) { filterAndSortMovies(results, genre, year, minimum, order) }

    Column(Modifier.fillMaxSize().background(BackgroundPrimary)) {
        OutlinedTextField(
            value = query,
            onValueChange = viewModel::updateSearchQuery,
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            placeholder = { Text("ابحث في إضافات Stremio...", color = TextSecondary) },
            leadingIcon = { Icon(Icons.Filled.Search, "بحث", tint = TextSecondary) },
            colors = TextFieldDefaults.colors(unfocusedContainerColor = BackgroundTertiary, focusedContainerColor = BackgroundTertiary, unfocusedTextColor = TextPrimary, focusedTextColor = TextPrimary),
            singleLine = true
        )
        MovieFilterPanel(genre, { genre = it }, year, { year = it }, minimum, { minimum = it }, order, { order = it }, {
            genre = "الكل"; year = ""; minimum = 0f; order = MovieSortOrder.NEWEST
        })
        when {
            loading && results.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = PrimaryRed) }
            error != null -> Column(Modifier.fillMaxWidth().padding(20.dp)) {
                Surface(color = BackgroundSecondary, shape = MaterialTheme.shapes.medium) {
                    Column(Modifier.padding(16.dp)) {
                        Text(error.orEmpty(), color = ErrorColor)
                        TextButton(onClick = viewModel::retrySearch) { Text("إعادة المحاولة", color = PrimaryRed) }
                    }
                }
            }
            query.isNotBlank() && visible.isEmpty() -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) { Text("لا توجد نتائج من الإضافات المثبتة.", color = TextSecondary) }
            else -> LazyColumn(Modifier.fillMaxSize().padding(horizontal = 8.dp)) {
                items(visible, key = { "${it.type}:${it.id}" }) { item -> MovieCard(item.title, item.posterUrl, item.rating, onClick = { onMovieClick(item) }) }
            }
        }
    }
}
