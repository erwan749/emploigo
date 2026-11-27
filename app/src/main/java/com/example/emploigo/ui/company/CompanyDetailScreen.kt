package com.example.emploigo.ui.company

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.emploigo.R
import com.example.emploigo.data.FakeCompanyRepository
import com.example.emploigo.model.Company
import com.example.emploigo.model.TransitMode
import com.example.emploigo.ui.theme.AppTheme
import com.example.emploigo.ui.theme.EmploiGoTheme

/**
 * Fiche d'informations d'une entreprise (MVI).
 * Branche le ViewModel ; tout l'affichage est dans [CompanyDetailContent], sans état.
 */
@Composable
fun CompanyDetailScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CompanyDetailViewModel = viewModel(factory = CompanyDetailViewModel.Factory),
) {
    // collectAsStateWithLifecycle : on n'écoute l'état que lorsque l'écran est visible.
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val resources = LocalResources.current

    // Écoute les événements ponctuels du ViewModel et les affiche dans une snackbar.
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is CompanyDetailEffect.ShowMessage ->
                    snackbarHostState.showSnackbar(resources.getString(effect.messageRes))
            }
        }
    }

    CompanyDetailContent(
        state = state,
        onIntent = viewModel::onIntent,
        onBackClick = onBackClick,
        snackbarHostState = snackbarHostState,
        modifier = modifier,
    )
}

/**
 * Affichage de la fiche, sans état ni ViewModel : il reçoit l'état et renvoie les actions.
 * C'est lui qu'utilisent les Previews.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CompanyDetailContent(
    state: CompanyDetailState,
    onIntent: (CompanyDetailIntent) -> Unit,
    onBackClick: () -> Unit,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    val colors = EmploiGoTheme.colors

    Scaffold(
        modifier = modifier,
        containerColor = colors.bg,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.company_detail_title)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.bg,
                    titleContentColor = colors.text,
                    navigationIconContentColor = colors.text,
                    actionIconContentColor = colors.text,
                ),
                /** Problème de pace sur la flèche
                 * (reste active l'écran suivant pendant une courte fenêtre peut provoquer un soft lock)
                 **/
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
                actions = {
                    // Le cœur n'apparaît qu'une fois la fiche chargée.
                    if (state is CompanyDetailState.Success) {
                        FavoriteButton(
                            isFavorite = state.company.isFavorite,
                            onClick = { onIntent(CompanyDetailIntent.ToggleFavorite) },
                        )
                    }
                },
            )
        },
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
        ) {
            // Un affichage par état : chargement, erreur ou fiche.
            when (state) {
                CompanyDetailState.Loading -> CircularProgressIndicator(
                    color = colors.text,
                    modifier = Modifier.align(Alignment.Center),
                )

                is CompanyDetailState.Error -> ErrorMessage(
                    messageRes = state.messageRes,
                    onRetry = { onIntent(CompanyDetailIntent.Retry) },
                )

                is CompanyDetailState.Success -> CompanyInfo(company = state.company)
            }
        }
    }
}

/** Bouton favori de la barre du haut. */
@Composable
private fun FavoriteButton(isFavorite: Boolean, onClick: () -> Unit) {
    val colors = EmploiGoTheme.colors
    IconButton(onClick = onClick) {
        // L'état n'est pas porté par la couleur seule : icône pleine / vide + description qui change
        Icon(
            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
            contentDescription = stringResource(
                if (isFavorite) R.string.company_detail_favorite_remove else R.string.company_detail_favorite_add,
            ),
            tint = if (isFavorite) colors.favorite else colors.text,
        )
    }
}

/** Message d'erreur centré avec un bouton « Réessayer ». */
@Composable
private fun ErrorMessage(messageRes: Int, onRetry: () -> Unit) {
    val colors = EmploiGoTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = stringResource(messageRes), color = colors.text)
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.primary,
                contentColor = colors.onPrimary,
            ),
        ) {
            Text(stringResource(R.string.action_retry))
        }
    }
}

/** Contenu de la fiche : une carte par rubrique, dans une colonne qui défile. */
@Composable
private fun CompanyInfo(company: Company) {
    val colors = EmploiGoTheme.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        InfoCard {
            Text(
                text = company.name,
                style = MaterialTheme.typography.headlineMedium,
                color = colors.text,
                modifier = Modifier.semantics { heading() },
            )
            LabeledValue(label = stringResource(R.string.company_detail_sector), value = company.sector)
            LabeledValue(label = stringResource(R.string.company_detail_activity), value = company.activity)
        }

        InfoSection(title = stringResource(R.string.company_detail_address)) {
            ValueOrNotProvided(company.address)
        }

        InfoSection(title = stringResource(R.string.company_detail_professions)) {
            if (company.professions.isEmpty()) {
                ValueOrNotProvided(null)
            } else {
                company.professions.forEach { profession ->
                    Text(text = "• $profession", color = colors.text)
                }
            }
        }

        InfoSection(title = stringResource(R.string.company_detail_inclusivity)) {
            LabeledValue(
                label = stringResource(R.string.company_detail_gender_equality),
                value = when (company.inclusivity.genderEquality) {
                    true -> stringResource(R.string.company_detail_gender_equality_yes)
                    false -> stringResource(R.string.company_detail_gender_equality_no)
                    null -> null
                },
            )
            LabeledValue(
                label = stringResource(R.string.company_detail_prm),
                value = when (company.inclusivity.prmAccessible) {
                    true -> stringResource(R.string.company_detail_prm_yes)
                    false -> stringResource(R.string.company_detail_prm_no)
                    null -> null
                },
            )
        }

        InfoSection(title = stringResource(R.string.company_detail_access)) {
            // Texte différent selon le mode de transport ; null => « Non renseigné ».
            val stop = company.nearestStop
            ValueOrNotProvided(
                when (stop?.mode) {
                    TransitMode.TRAM -> stringResource(R.string.company_detail_stop_tram, stop.name, stop.distanceMeters)
                    TransitMode.BUS -> stringResource(R.string.company_detail_stop_bus, stop.name, stop.distanceMeters)
                    null -> null
                },
            )
        }

        InfoSection(title = stringResource(R.string.company_detail_contact)) {
            LabeledValue(label = stringResource(R.string.company_detail_phone), value = company.contactInfo.phone)
            LabeledValue(label = stringResource(R.string.company_detail_email), value = company.contactInfo.email)
            LabeledValue(label = stringResource(R.string.company_detail_website), value = company.contactInfo.website)
            // Fourni par l'API : seulement affiché quand il existe.
            company.jobsPageUrl?.takeIf { it.isNotBlank() }?.let { url ->
                LabeledValue(label = stringResource(R.string.company_detail_jobs_page), value = url)
            }
        }
    }
}

/** Carte aux couleurs du thème, qui contient une rubrique. */
@Composable
private fun InfoCard(content: @Composable ColumnScope.() -> Unit) {
    val colors = EmploiGoTheme.colors
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = colors.surface, contentColor = colors.text),
        border = BorderStroke(1.dp, colors.border),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content,
        )
    }
}

/** Rubrique avec un titre. `heading()` : TalkBack l'annonce comme un titre, pour naviguer de rubrique en rubrique. */
@Composable
private fun InfoSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    InfoCard {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = EmploiGoTheme.colors.text,
            modifier = Modifier.semantics { heading() },
        )
        content()
    }
}

/** Libellé : valeur , ou Libellé : Non renseigné si la valeur manque. */
@Composable
private fun LabeledValue(label: String, value: String?) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = EmploiGoTheme.colors.textOnSurfaceSecondary,
        )
        ValueOrNotProvided(value)
    }
}

/** Affiche la valeur, ou "Non renseigné" (en italique) si elle est absente ou vide. */
@Composable
private fun ValueOrNotProvided(value: String?) {
    val colors = EmploiGoTheme.colors
    if (value.isNullOrBlank()) {
        Text(
            text = stringResource(R.string.company_detail_not_provided),
            fontStyle = FontStyle.Italic,
            color = colors.textOnSurfaceSecondary,
        )
    } else {
        Text(text = value, color = colors.text)
    }
}

// Previews : une fiche complète, une fiche vide (« Non renseigné ») et une erreur, sur 3 thèmes différents.

@Preview
@Composable
private fun CompanyDetailContentPreview() {
    EmploiGoTheme(appTheme = AppTheme.V2_SOMBRE) {
        CompanyDetailContent(
            state = CompanyDetailState.Success(FakeCompanyRepository.SAMPLE_COMPANIES.first()),
            onIntent = {},
            onBackClick = {},
            snackbarHostState = remember { SnackbarHostState() },
        )
    }
}

@Preview
@Composable
private fun CompanyDetailContentNotProvidedPreview() {
    EmploiGoTheme(appTheme = AppTheme.ML_CLAIR) {
        CompanyDetailContent(
            state = CompanyDetailState.Success(FakeCompanyRepository.SAMPLE_COMPANIES.last()),
            onIntent = {},
            onBackClick = {},
            snackbarHostState = remember { SnackbarHostState() },
        )
    }
}

@Preview
@Composable
private fun CompanyDetailContentErrorPreview() {
    EmploiGoTheme(appTheme = AppTheme.V2_CLAIR) {
        CompanyDetailContent(
            state = CompanyDetailState.Error(R.string.company_detail_error_not_found),
            onIntent = {},
            onBackClick = {},
            snackbarHostState = remember { SnackbarHostState() },
        )
    }
}
