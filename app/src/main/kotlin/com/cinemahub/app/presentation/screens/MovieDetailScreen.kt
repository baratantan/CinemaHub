package com.cinemahub.app.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.cinemahub.app.data.network.stremio.AddonStream
import com.cinemahub.app.presentation.viewmodel.MovieDetailViewModel
import com.cinemahub.app.ui.theme.BackgroundPrimary
import com.cinemahub.app.ui.theme.BackgroundSecondary
import com.cinemahub.app.ui.theme.BackgroundTertiary
import com.cinemahub.app.ui.theme.ErrorColor
import com.cinemahub.app.ui.theme.PrimaryRed
import com.cinemahub.app.ui.theme.TextPrimary
import com.cinemahub.app.ui.theme.TextSecondary

@Composable
fun MovieDetailScreen(
    movieId: String,
    itemType: String = "movie",
    viewModel: MovieDetailViewModel = hiltViewModel(),
    onBackClick: () -> Unit = {},
    onPlayClick: (String, String) -> Unit = { _, _ -> }
) {
    LaunchedEffect(movieId, itemType) { viewModel.loadMovie(movieId, itemType) }
    val isLoading by viewModel.isLoading.collectAsState()
    val isLoadingVideo by viewModel.isLoadingVideo.collectAsState()
    val movie by viewModel.movie.collectAsState()
    val isFavorite by viewModel.isFavorite.collectAsState()
    val videoLinks by viewModel.videoLinks.collectAsState()
    val selectedVideoLink by viewModel.selectedVideoLink.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    if (isLoading && movie == null) {
        Box(Modifier.fillMaxSize().background(BackgroundPrimary), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = PrimaryRed)
        }
    } else if (movie != null) {
        LazyColumn(Modifier.fillMaxSize().background(BackgroundPrimary)) {
            item {
                Box(Modifier.fillMaxWidth().height(250.dp)) {
                    AsyncImage(
                        model = movie?.backdropUrl.takeUnless { it.isNullOrBlank() } ?: movie?.posterUrl,
                        contentDescription = movie?.title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    IconButton(onClick = onBackClick, modifier = Modifier.align(Alignment.TopStart).padding(8.dp)) {
                        Icon(Icons.Filled.ArrowBack, "رجوع", tint = Color.White)
                    }
                }
            }
            item {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(movie?.title.orEmpty(), color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            Text(movie?.releaseDate.orEmpty(), color = TextSecondary, fontSize = 14.sp)
                        }
                        IconButton(onClick = viewModel::toggleFavorite) {
                            Icon(if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                if (isFavorite) "إزالة من المفضلة" else "إضافة للمفضلة",
                                tint = if (isFavorite) PrimaryRed else TextSecondary)
                        }
                    }
                    Text("⭐ ${movie?.rating ?: 0.0}", color = PrimaryRed)
                    Text(movie?.genre?.joinToString(", ").orEmpty(), color = TextSecondary, modifier = Modifier.padding(vertical = 8.dp))
                    Divider(color = BackgroundTertiary)
                    Text("الوصف", color = TextPrimary, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 12.dp))
                    Text(movie?.description.orEmpty(), color = TextSecondary)
                }
            }
            item {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text("مصادر التشغيل من إضافات Stremio", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    if (isLoadingVideo) CircularProgressIndicator(color = PrimaryRed, modifier = Modifier.padding(12.dp))
                    if (errorMessage != null && !isLoadingVideo) {
                        Card(Modifier.fillMaxWidth().padding(vertical = 8.dp), colors = CardDefaults.cardColors(containerColor = BackgroundSecondary)) {
                            Column(Modifier.padding(12.dp)) {
                                Text(errorMessage.orEmpty(), color = ErrorColor)
                                TextButton(onClick = viewModel::retryLoad) { Text("إعادة المحاولة", color = PrimaryRed) }
                            }
                        }
                    }
                    videoLinks.forEach { stream ->
                        AddonStreamCard(
                            stream = stream,
                            selected = selectedVideoLink?.url == stream.url,
                            onSelect = { viewModel.selectVideoLink(stream) },
                            onPlay = { onPlayClick(stream.url, movie?.title.orEmpty()) }
                        )
                    }
                }
            }
            item {
                Button(
                    onClick = { selectedVideoLink?.let { onPlayClick(it.url, movie?.title.orEmpty()) } },
                    modifier = Modifier.fillMaxWidth().padding(16.dp).height(48.dp),
                    enabled = selectedVideoLink != null,
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed)
                ) {
                    Icon(Icons.Filled.PlayArrow, null, tint = Color.White)
                    Text("مشاهدة الآن", color = Color.White)
                }
            }
        }
    } else {
        Column(Modifier.fillMaxSize().background(BackgroundPrimary).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(errorMessage ?: "لم يتم العثور على العنوان في الإضافات المثبتة", color = if (errorMessage != null) ErrorColor else TextSecondary)
            TextButton(onClick = viewModel::retryLoad) { Text("إعادة المحاولة", color = PrimaryRed) }
        }
    }
}

@Composable
private fun AddonStreamCard(stream: AddonStream, selected: Boolean, onSelect: () -> Unit, onPlay: () -> Unit) {
    Card(Modifier.fillMaxWidth().padding(vertical = 6.dp),
        colors = CardDefaults.cardColors(containerColor = if (selected) BackgroundTertiary else BackgroundSecondary),
        shape = RoundedCornerShape(8.dp)) {
        Column(Modifier.padding(12.dp)) {
            Text(stream.name, color = TextPrimary, fontWeight = FontWeight.Bold)
            if (stream.description.isNotBlank()) Text(stream.description, color = TextSecondary, fontSize = 12.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onSelect, modifier = Modifier.weight(1f)) { Text(if (selected) "مختار" else "اختيار") }
                Button(onClick = onPlay, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed)) { Text("تشغيل") }
            }
        }
    }
}
