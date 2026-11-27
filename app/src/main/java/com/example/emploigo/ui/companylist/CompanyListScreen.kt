package com.example.emploigo.ui.companylist

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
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
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.emploigo.R
import com.example.emploigo.data.FakeCompanyRepository
import com.example.emploigo.model.Company
import com.example.emploigo.ui.theme.AppTheme
import com.example.emploigo.ui.theme.EmploiGoTheme

/**
 * Liste provisoire des entreprises (MVI), ouverte depuis la carte. Un clic ouvre la fiche.
 * Elle servira de base à l'entrée « liste » de la fiche quand la vraie liste sera faite.
 */
@Composable
fun CompanyListScreen(
    onCompanyClick: (companyId: String) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CompanyListViewModel = viewModel(factory = CompanyListViewModel.Factory),
) {
    // collectAsStateWithLifecycle : on n'écoute l'état que lorsque l'écran est visible.
    val state by viewModel.state.collectAsStateWithLifecycle()
    CompanyListContent(
        state = state,
        onIntent = viewModel::onIntent,
        onCompanyClick = onCompanyClick,
        onBackClick = onBackClick,
        modifier = modifier,
    )
}

/** Affichage sans état (utilisé par les Previews) : barre du haut + chargement, erreur ou liste. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CompanyListContent(
    state: CompanyListState,
    onIntent: (CompanyListIntent) -> Unit,
    onCompanyClick: (String) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = EmploiGoTheme.colors
    Scaffold(
        modifier = modifier,
        containerColor = colors.bg,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.company_list_title)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.bg,
                    titleContentColor = colors.text,
                    navigationIconContentColor = colors.text,
                ),
            )
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (state) {
                CompanyListState.Loading -> CircularProgressIndicator(
                    color = colors.primary,
                    modifier = Modifier.align(Alignment.Center),
                )
                is CompanyListState.Error -> ErrorMessage(
                    messageRes = state.messageRes,
                    onRetry = { onIntent(CompanyListIntent.Retry) },
                    modifier = Modifier.align(Alignment.Center),
                )
                is CompanyListState.Success -> CompanyList(state, onCompanyClick)
            }
        }
    }
}

/** LazyColumn : seules les lignes visibles sont dessinées. `key` garde chaque ligne liée à son entreprise. */
@Composable
private fun CompanyList(state: CompanyListState.Success, onCompanyClick: (String) -> Unit) {
    val colors = EmploiGoTheme.colors
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Text(
                text = stringResource(
                    if (state.fromApi) R.string.company_list_source_api else R.string.company_list_source_fake,
                ),
                style = MaterialTheme.typography.labelMedium,
                color = colors.textOnSurfaceSecondary,
            )
        }
        if (state.companies.isEmpty()) {
            item { Text(stringResource(R.string.company_list_empty), color = colors.text) }
        }
        items(state.companies, key = { it.id }) { company ->
            CompanyRow(company = company, onClick = { onCompanyClick(company.id) })
        }
    }
}

/** Une entreprise : nom, secteur et commune, cœur si elle est en favori. Toute la carte est cliquable. */
@Composable
private fun CompanyRow(company: Company, onClick: () -> Unit) {
    val colors = EmploiGoTheme.colors
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = colors.surface, contentColor = colors.text),
        border = BorderStroke(1.dp, colors.border),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = company.name, style = MaterialTheme.typography.titleMedium, color = colors.text)
            val details = listOfNotNull(company.sector, company.address).filter { it.isNotBlank() }
            if (details.isNotEmpty()) {
                Text(
                    text = details.joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textOnSurfaceSecondary,
                )
            }
            if (company.isFavorite) {
                Icon(
                    Icons.Filled.Favorite,
                    contentDescription = stringResource(R.string.company_detail_favorite_remove),
                    tint = colors.favorite,
                )
            }
        }
    }
}

/** Message d'erreur centré avec un bouton « Réessayer ». */
@Composable
private fun ErrorMessage(messageRes: Int, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val colors = EmploiGoTheme.colors
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(text = stringResource(messageRes), color = colors.text, textAlign = TextAlign.Center)
        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
        ) {
            Text(stringResource(R.string.action_retry))
        }
    }
}

// Previews : la liste avec les données fictives, et l'erreur.

@Preview
@Composable
private fun CompanyListPreview() {
    EmploiGoTheme(appTheme = AppTheme.V2_SOMBRE) {
        CompanyListContent(
            state = CompanyListState.Success(FakeCompanyRepository.SAMPLE_COMPANIES, fromApi = false),
            onIntent = {},
            onCompanyClick = {},
            onBackClick = {},
        )
    }
}

@Preview
@Composable
private fun CompanyListErrorPreview() {
    EmploiGoTheme(appTheme = AppTheme.ML_CLAIR) {
        CompanyListContent(
            state = CompanyListState.Error(R.string.company_list_error),
            onIntent = {},
            onCompanyClick = {},
            onBackClick = {},
        )
    }
}
