package com.example.emploigo.ui.map

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.emploigo.R
import com.example.emploigo.data.model.MapFilters
import com.example.emploigo.ui.components.CheckRow
import com.example.emploigo.ui.theme.AppTheme
import com.example.emploigo.ui.theme.EmploiGoTheme
import com.example.emploigo.ui.theme.Inter
import com.example.emploigo.ui.theme.JetBrainsMono

private val SheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
private val FieldShape = RoundedCornerShape(16.dp)

/**
 * Écran 14 « Filtres » : une feuille qui monte sur la carte, avec un voile derrière.
 * Secteurs d'activité (liste à cocher qui se déplie) et métiers (recherche, puis cases à cocher).
 * Rien ne s'applique avant « Appliquer » ; la croix, le chevron ou le voile ferment sans appliquer.
 *
 * Taille de l'entreprise, distance et note de la maquette ne sont pas là : hors du périmètre de
 * l'US #33 (secteur + métier, voir la note de cadrage).
 *
 * @param top marge au-dessus de la feuille (sous l'en-tête « EMPLOI GO », comme la maquette).
 */
@Composable
fun FiltersSheet(sheet: FilterSheet, onIntent: (MapIntent) -> Unit, top: Dp, modifier: Modifier = Modifier) {
    val colors = EmploiGoTheme.colors
    val dismiss = { onIntent(MapIntent.FiltersDismissed) }
    Box(modifier.fillMaxSize()) {
        // Voile : toucher la carte derrière ferme les filtres.
        Box(
            Modifier
                .fillMaxSize()
                .background(colors.scrim)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = dismiss),
        )
        Column(
            Modifier
                .fillMaxSize()
                .padding(top = top)
                .clip(SheetShape)
                .background(colors.surface)
                // Bloque les touchers pour qu'ils n'atteignent pas le voile.
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
                .navigationBarsPadding()
                .imePadding(),
        ) {
            SheetTitle(onClose = dismiss)
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
            ) {
                SectorField(selected = sheet.draft.sectors, onToggle = { onIntent(MapIntent.FilterSectorToggled(it)) })
                Spacer(Modifier.height(28.dp))
                JobField(sheet = sheet, onIntent = onIntent)
                Spacer(Modifier.height(24.dp))
            }
            SheetButtons(
                onReset = { onIntent(MapIntent.FiltersResetClicked) },
                onApply = { onIntent(MapIntent.FiltersApplied) },
            )
        }
    }
}

/** Chevron (toucher = fermer), titre « Filtres » et croix de fermeture (zone de 44 dp). */
@Composable
private fun SheetTitle(onClose: () -> Unit) {
    val colors = EmploiGoTheme.colors
    val close = stringResource(R.string.filters_close)
    Column(Modifier.fillMaxWidth()) {
        Box(
            Modifier.fillMaxWidth().clickable(onClickLabel = close, onClick = onClose).padding(top = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.width(28.dp).height(20.dp))
        }
        Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 14.dp, bottom = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.filters_title),
                color = colors.text,
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 22.sp,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            IconButton(onClick = onClose, modifier = Modifier.size(44.dp)) {
                Icon(Icons.Filled.Close, contentDescription = close, tint = colors.text)
            }
        }
    }
}

/** Intitulé d'un bloc (« Secteur d'activité », « Métier »). */
@Composable
private fun FieldLabel(text: String) {
    Text(
        text,
        color = EmploiGoTheme.colors.text,
        fontFamily = Inter,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        modifier = Modifier.padding(bottom = 10.dp),
    )
}

/**
 * « Secteur d'activité » : un champ qui résume le choix (« Tous les secteurs », « Santé »,
 * « 3 secteurs ») et déplie la liste des secteurs à cocher.
 */
@Composable
private fun SectorField(selected: Set<String>, onToggle: (String) -> Unit) {
    val colors = EmploiGoTheme.colors
    var open by rememberSaveable { mutableStateOf(false) }
    val summary = when (selected.size) {
        0 -> stringResource(R.string.filters_all_sectors)
        1 -> sectorLabel(selected.first())
        else -> stringResource(R.string.filters_sectors_count, selected.size)
    }
    FieldLabel(stringResource(R.string.filters_sector))
    Row(
        Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(FieldShape)
            .background(colors.bg)
            .border(1.dp, colors.textSecondary.copy(alpha = 0.35f), FieldShape)
            .clickable(role = Role.DropdownList, onClick = { open = !open })
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(summary, color = colors.text, fontFamily = Inter, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Icon(
            if (open) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(20.dp),
        )
    }
    if (open) Column(Modifier.padding(top = 6.dp)) {
        MapFilters.ALL_SECTORS.forEach { code ->
            CheckRow(sectorLabel(code), checked = code in selected, onToggle = { onToggle(code) })
        }
    }
}

/**
 * « Métier » : on tape au moins 2 lettres, l'app propose des métiers à cocher. Les métiers déjà
 * cochés restent en haut, même s'ils ne correspondent plus au texte tapé.
 */
@Composable
private fun JobField(sheet: FilterSheet, onIntent: (MapIntent) -> Unit) {
    val colors = EmploiGoTheme.colors
    FieldLabel(stringResource(R.string.filters_job))
    Row(
        Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(FieldShape)
            .background(colors.bg)
            .border(1.dp, colors.textSecondary.copy(alpha = 0.35f), FieldShape)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(Icons.Outlined.Search, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(20.dp))
        Box(Modifier.weight(1f)) {
            val placeholder = if (sheet.draft.jobs.isEmpty()) R.string.filters_all_jobs else R.string.filters_job_search
            if (sheet.jobQuery.isEmpty()) {
                Text(stringResource(placeholder), color = colors.text.copy(alpha = 0.7f), fontFamily = Inter, fontSize = 15.sp)
            }
            BasicTextField(
                value = sheet.jobQuery,
                onValueChange = { onIntent(MapIntent.FilterJobQueryChanged(it)) },
                singleLine = true,
                textStyle = TextStyle(color = colors.text, fontFamily = Inter, fontSize = 15.sp),
                cursorBrush = SolidColor(colors.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (sheet.suggestionsLoading) CircularProgressIndicator(color = colors.primary, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
    }
    Column(Modifier.padding(top = 6.dp)) {
        // Cochés d'abord, puis les propositions qui ne le sont pas encore.
        sheet.draft.jobs.sorted().forEach { job ->
            CheckRow(job, checked = true, onToggle = { onIntent(MapIntent.FilterJobToggled(job)) })
        }
        sheet.suggestions.filter { it !in sheet.draft.jobs }.forEach { job ->
            CheckRow(job, checked = false, onToggle = { onIntent(MapIntent.FilterJobToggled(job)) })
        }
        val hint = when {
            sheet.suggestionsFailed -> R.string.filters_jobs_error
            sheet.jobQuery.trim().length in 1 until 2 -> R.string.filters_jobs_hint
            sheet.jobQuery.trim().length >= 2 && !sheet.suggestionsLoading && sheet.suggestions.isEmpty() -> R.string.filters_jobs_none
            else -> null
        }
        hint?.let {
            Text(stringResource(it), color = colors.textOnSurfaceSecondary, fontFamily = Inter, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

/** « Réinitialiser » (contour) et « Appliquer » (plein), en bas de la feuille. */
@Composable
private fun SheetButtons(onReset: () -> Unit, onApply: () -> Unit) {
    val colors = EmploiGoTheme.colors
    Row(
        Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedButton(
            onClick = onReset,
            shape = FieldShape,
            border = BorderStroke(2.dp, colors.textSecondary),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.text),
            modifier = Modifier.weight(150f).height(52.dp),
        ) {
            Text(stringResource(R.string.filters_reset), fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1)
        }
        Button(
            onClick = onApply,
            shape = FieldShape,
            colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
            modifier = Modifier.weight(183f).height(52.dp),
        ) {
            Text(stringResource(R.string.filters_apply), fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1)
        }
    }
}

@Preview(widthDp = 393, heightDp = 852)
@Composable
private fun FiltersSheetPreview() {
    EmploiGoTheme(appTheme = AppTheme.V2_SOMBRE) {
        FiltersSheet(
            sheet = FilterSheet(
                draft = MapFilters(sectors = setOf("HEALTH"), jobs = setOf("Boulanger / Boulangère")),
                jobQuery = "bou",
                suggestions = listOf("Boulanger / Boulangère", "Boucher / Bouchère"),
            ),
            onIntent = {},
            top = 110.dp,
        )
    }
}
