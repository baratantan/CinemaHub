package com.cinemahub.app.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import com.cinemahub.app.presentation.components.MovieCard
import com.cinemahub.app.presentation.viewmodel.FavoritesViewModel
import com.cinemahub.app.ui.theme.BackgroundPrimary
import com.cinemahub.app.ui.theme.TextSecondary

@Composable
fun FavoritesScreen(viewModel: FavoritesViewModel = hiltViewModel(), onItemClick: (String, String) -> Unit = { _, _ -> }) {
    val favorites by viewModel.favorites.collectAsState()
    if (favorites.isEmpty()) {
        Box(Modifier.fillMaxSize().background(BackgroundPrimary), contentAlignment = Alignment.Center) {
            Text("لا توجد عناصر مفضلة", color = TextSecondary)
        }
    } else {
        LazyColumn(Modifier.fillMaxSize().background(BackgroundPrimary)) {
            items(favorites, key = { "${it.itemType}:${it.id}" }) { item ->
                MovieCard(title = item.title, posterUrl = item.posterUrl, rating = 0.0, onClick = { onItemClick(item.id, item.itemType) })
            }
        }
    }
}
