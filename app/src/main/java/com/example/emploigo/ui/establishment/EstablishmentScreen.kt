package com.example.emploigo.ui.establishment

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.NearMe
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.emploigo.R
import com.example.emploigo.data.LoadFailure
import com.example.emploigo.data.model.EstablishmentDetail
import com.example.emploigo.data.model.Rating
import com.example.emploigo.data.model.RatingCriterion
import com.example.emploigo.ui.components.BackButton
import com.example.emploigo.ui.components.ChoiceTag
import com.example.emploigo.ui.components.CompanyBanner
import com.example.emploigo.ui.components.CompanyLogo
import com.example.emploigo.ui.components.ErrorBanner
import com.example.emploigo.ui.components.FavoriteButton
import com.example.emploigo.ui.components.InfoRow
import com.example.emploigo.ui.components.PrimaryButton
import com.example.emploigo.ui.components.RatingPill
import com.example.emploigo.ui.components.ScoreGauge
import com.example.emploigo.ui.map.entrepriseGroup
import com.example.emploigo.ui.map.sectorLabel
import com.example.emploigo.ui.theme.AppTheme
import com.example.emploigo.ui.theme.EmploiGoColors
import com.example.emploigo.ui.theme.EmploiGoTheme
import com.example.emploigo.ui.theme.Inter
import com.example.emploigo.ui.theme.JetBrainsMono
import java.util.Locale
import kotlin.math.ceil

/** Écran 13 branché sur son ViewModel : collecte l'état et exécute les effets. */
@Composable
fun EstablishmentRoute(viewModel: EstablishmentViewModel, appTheme: AppTheme, onBack: () -> Unit) {
    val state by viewModel.state.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                EstablishmentEffect.GoBack -> onBack()
                is EstablishmentEffect.OpenUrl ->
                    runCatching { uriHandler.openUri(effect.url) }
                        .onFailure { snackbar.showSnackbar(context.getString(R.string.establishment_link_error)) }
                is EstablishmentEffect.ShowMessage -> snackbar.showSnackbar(context.getString(effect.text))
            }
        }
    }
    Box(Modifier.fillMaxSize()) {
        EstablishmentScreen(state, appTheme, viewModel::onIntent)
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }
}

/** Écran 13 « Page entreprise (défilable) » de Final v2 ; sans état, pour les aperçus. */
@Composable
fun EstablishmentScreen(state: EstablishmentUiState, appTheme: AppTheme, onIntent: (EstablishmentIntent) -> Unit) {
    val colors = EmploiGoTheme.colors
    Column(Modifier.fillMaxSize().background(colors.bg).statusBarsPadding()) {
        // Barre du haut : retour à gauche, cœur à droite (une fois la fiche chargée).
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BackButton(onClick = { onIntent(EstablishmentIntent.BackClicked) })
            Spacer(Modifier.weight(1f))
            if (state.detail != null) {
                FavoriteButton(
                    isFavorite = state.isFavorite,
                    enabled = !state.favoritePending,
                    onClick = { onIntent(EstablishmentIntent.ToggleFavorite) },
                )
            }
        }
        when {
            state.detail != null -> Content(state.detail, state.distanceMeters, onIntent)
            state.failure != null -> ErrorState(state.failure, appTheme, onIntent)
            else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = colors.primary)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Content(detail: EstablishmentDetail, distanceMeters: Int?, onIntent: (EstablishmentIntent) -> Unit) {
    val colors = EmploiGoTheme.colors
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        CompanyBanner()
        Identity(detail)

        // Infos pratiques : l'adresse et la taille sont toujours là (« Non renseigné » si absentes),
        // la distance seulement si le jeune a partagé sa position.
        Column(
            Modifier
                .fillMaxWidth()
                .background(colors.surface, RoundedCornerShape(16.dp))
                .border(1.dp, colors.borderSubtle, RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            InfoRow(Icons.Outlined.Place, fullAddress(detail), stringResource(R.string.establishment_address_label))
            if (distanceMeters != null) {
                InfoRow(
                    Icons.Outlined.NearMe,
                    stringResource(R.string.establishment_distance, formatDistance(distanceMeters)),
                    stringResource(R.string.establishment_walk_time, walkMinutes(distanceMeters)),
                )
            }
            InfoRow(Icons.Outlined.Apartment, detail.headcount, stringResource(R.string.establishment_headcount_label))
        }

        // Présentation : la description, à défaut l'activité principale (NAF).
        val about = detail.description ?: detail.activity
        Text(
            text = about ?: "${stringResource(R.string.establishment_about)} : ${stringResource(R.string.establishment_not_specified)}",
            color = if (about == null) colors.textSecondary else colors.text,
            fontFamily = Inter,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            lineHeight = 21.sp,
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionTitle(stringResource(R.string.establishment_jobs_title))
            if (detail.jobs.isEmpty()) {
                Text(stringResource(R.string.establishment_not_specified), color = colors.textSecondary, fontFamily = Inter, fontSize = 14.sp)
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    detail.jobs.forEach { ChoiceTag(it) }
                }
            }
        }

        // La note n'apparaît que si l'API en fournit une (ses critères sont encore à définir).
        detail.rating?.let { RatingCard(it) }

        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (detail.contactUrl != null) {
                PrimaryButton(
                    text = stringResource(R.string.establishment_contact),
                    onClick = { onIntent(EstablishmentIntent.ContactClicked) },
                    trailing = { Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp)) },
                )
                Text(
                    stringResource(R.string.establishment_contact_hint, detail.name),
                    color = colors.textSecondary,
                    fontFamily = Inter,
                    fontSize = 12.sp,
                )
            } else {
                Text(stringResource(R.string.establishment_contact_missing), color = colors.textSecondary, fontFamily = Inter, fontSize = 13.sp)
            }
        }
    }
}

/** Pastille avec l'initiale, nom, secteur et note (si elle existe). */
@Composable
private fun Identity(detail: EstablishmentDetail) {
    val colors = EmploiGoTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        CompanyLogo(detail.name, detail.sector)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                detail.name,
                color = colors.text,
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 22.sp,
                modifier = Modifier.semantics { heading() },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(sectorLabel(detail.sector), color = colors.textSecondary, fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 13.sp)
                detail.rating?.let { RatingPill(it.score) }
            }
        }
    }
}

@Composable
private fun RatingCard(rating: Rating) {
    val colors = EmploiGoTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .background(colors.surface, RoundedCornerShape(16.dp))
            .border(1.dp, colors.borderSubtle, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionTitle(stringResource(R.string.establishment_rating_title), Modifier.weight(1f))
            RatingPill(rating.score)
        }
        Text(stringResource(R.string.establishment_rating_hint), color = colors.text, fontFamily = Inter, fontSize = 12.sp, lineHeight = 17.sp)
        rating.criteria.forEach { ScoreGauge(it.label, it.score) }
    }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        color = EmploiGoTheme.colors.text,
        fontFamily = Inter,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        modifier = modifier.semantics { heading() },
    )
}

/** Écran d'erreur : message clair, « Réessayer », et le retour reste possible (barre du haut). */
@Composable
private fun ErrorState(failure: LoadFailure, appTheme: AppTheme, onIntent: (EstablishmentIntent) -> Unit) {
    val message = when (failure) {
        LoadFailure.OFFLINE -> R.string.establishment_error_offline
        LoadFailure.TIMEOUT -> R.string.establishment_error_timeout
        LoadFailure.SERVER -> R.string.establishment_error_server
        LoadFailure.NOT_FOUND -> R.string.establishment_error_not_found
    }
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        ErrorBanner(
            title = stringResource(R.string.establishment_error_title),
            message = stringResource(message),
            appTheme = appTheme,
            icon = if (failure == LoadFailure.OFFLINE) Icons.Outlined.CloudOff else Icons.Outlined.ErrorOutline,
            // Une entreprise retirée de la carte ne reviendra pas en réessayant.
            actionLabel = if (failure == LoadFailure.NOT_FOUND) null else stringResource(R.string.map_retry),
            onAction = { onIntent(EstablishmentIntent.Retry) },
            modifier = Modifier.offset(y = (-40).dp),
        )
    }
}

/** « 12 rue des Godrans, Dijon » ; null si ni la rue ni la commune ne sont connues. */
internal fun fullAddress(detail: EstablishmentDetail): String? =
    listOfNotNull(detail.address, detail.commune).joinToString(", ").ifBlank { null }

/** 480 → « 480 m », 1 250 → « 1,3 km ». */
internal fun formatDistance(meters: Int): String =
    if (meters < 1000) "$meters m" else String.format(Locale.FRANCE, "%.1f km", meters / 1000.0)

/** Temps de marche à 80 m par minute (≈ 4,8 km/h), arrondi à la minute supérieure, 1 min au moins. */
internal fun walkMinutes(meters: Int): Int = ceil(meters / 80.0).toInt().coerceAtLeast(1)

private val PreviewDetail = EstablishmentDetail(
    siret = "99900000300013", name = "TechNova", sector = "IT_DIGITAL", activity = "Programmation informatique",
    address = "12 rue des Godrans", commune = "Dijon", longitude = 5.04, latitude = 47.32,
    description = "Entreprise spécialisée dans le développement de solutions numériques.",
    imageUrl = null, contactUrl = "https://example.org", jobs = listOf("Développeur web", "Technicien support", "Chef de projet"),
    headcount = "100 à 199 salariés", nearestStop = null,
    rating = Rating(4.5, listOf(RatingCriterion("Temps de réponse", 4.8), RatingCriterion("Bien-être des salariés", 4.2))),
    isFavorite = true,
)

@Preview(heightDp = 1150)
@Composable
private fun EstablishmentScreenPreview() {
    EmploiGoTheme(appTheme = AppTheme.V2_SOMBRE) {
        EstablishmentScreen(EstablishmentUiState(loading = false, detail = PreviewDetail, isFavorite = true, distanceMeters = 500), AppTheme.V2_SOMBRE) {}
    }
}

@Preview(heightDp = 800)
@Composable
private fun EstablishmentScreenEmptyPreview() {
    val empty = PreviewDetail.copy(activity = null, address = null, commune = null, description = null, contactUrl = null, jobs = emptyList(), headcount = null, rating = null, isFavorite = false)
    EmploiGoTheme(appTheme = AppTheme.V2_CLAIR) {
        EstablishmentScreen(EstablishmentUiState(loading = false, detail = empty), AppTheme.V2_CLAIR) {}
    }
}

@Preview(heightDp = 600)
@Composable
private fun EstablishmentScreenErrorPreview() {
    EmploiGoTheme(appTheme = AppTheme.V2_SOMBRE) {
        EstablishmentScreen(EstablishmentUiState(loading = false, failure = LoadFailure.OFFLINE), AppTheme.V2_SOMBRE) {}
    }
}
