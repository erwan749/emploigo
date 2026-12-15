package com.example.emploigo.ui.appearance

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.emploigo.R
import com.example.emploigo.data.theme.ThemeFamily
import com.example.emploigo.data.theme.appThemeOf
import com.example.emploigo.ui.theme.AppTheme
import com.example.emploigo.ui.theme.EmploiGoColors
import com.example.emploigo.ui.theme.EmploiGoTheme
import com.example.emploigo.ui.theme.Inter
import com.example.emploigo.ui.theme.JetBrainsMono

@Composable
fun AppearanceRoute(onBack: () -> Unit, viewModel: AppearanceViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    AppearanceScreen(state, onBack, viewModel::onIntent)
}

/**
 * Écran 20 « Apparence » (Figma 382:914) : mode clair / sombre, thème (V2, Mission Locale),
 * puis accessibilité (taille du texte, police de lecture, mode daltonien). Pas encore faite :
 * la couleur d'accent.
 */
@Composable
fun AppearanceScreen(state: AppearanceUiState, onBack: () -> Unit, onIntent: (AppearanceIntent) -> Unit) {
    val colors = EmploiGoTheme.colors
    Column(
        Modifier
            .fillMaxSize()
            .background(colors.bg)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(bottom = 24.dp),
    ) {
        IconButton(onClick = onBack, modifier = Modifier.padding(start = 14.dp, top = 10.dp).size(44.dp)) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.auth_back), tint = colors.text)
        }
        Column(Modifier.padding(horizontal = 24.dp)) {
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.appearance_title), color = colors.text, fontFamily = JetBrainsMono, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp)
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.appearance_subtitle), color = colors.textSecondary, fontFamily = Inter, fontSize = 14.sp)
            Spacer(Modifier.height(20.dp))

            // Clair / Sombre du thème choisi : la même bascule que le bouton de l'en-tête.
            Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(15.dp)) {
                listOf(false to R.string.appearance_light, true to R.string.appearance_dark).forEach { (dark, label) ->
                    PreviewChoice(
                        palette = appThemeOf(state.family, dark).palette,
                        label = stringResource(label),
                        selected = state.dark == dark,
                        height = 220.dp,
                        onClick = { onIntent(AppearanceIntent.ModeSelected(dark)) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Spacer(Modifier.height(28.dp))
            Text(stringResource(R.string.appearance_theme), color = colors.text, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(15.dp)) {
                listOf(ThemeFamily.V2 to R.string.appearance_theme_v2, ThemeFamily.MISSION_LOCALE to R.string.appearance_theme_ml).forEach { (family, label) ->
                    PreviewChoice(
                        palette = appThemeOf(family, state.dark).palette,
                        label = stringResource(label),
                        selected = state.family == family,
                        height = 150.dp,
                        onClick = { onIntent(AppearanceIntent.FamilySelected(family)) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Spacer(Modifier.height(32.dp))
            AccessibilitySection(state.accessibility, onIntent)
        }
    }
}

/**
 * Aperçu d'un thème (« Aperçu - Clair / Sombre » de la maquette) : un en-tête et des blocs aux
 * couleurs de [palette], le libellé dessous. Choisi : contour `selection` et coche.
 */
@Composable
private fun PreviewChoice(
    palette: EmploiGoColors,
    label: String,
    selected: Boolean,
    height: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = EmploiGoTheme.colors
    val shape = RoundedCornerShape(18.dp)
    val block = if (palette.isDark) palette.panel else palette.textSecondary.copy(alpha = 0.45f)
    Column(
        modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(height)
                .clip(shape)
                .background(palette.bg)
                .border(if (selected) 2.dp else 3.dp, if (selected) colors.selection else colors.textSecondary, shape)
                .padding(horizontal = 11.dp, vertical = 15.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.fillMaxWidth().height(24.dp).background(block, RoundedCornerShape(12.dp)))
                Box(Modifier.fillMaxWidth().weight(1f).background(block.copy(alpha = block.alpha * 0.6f), RoundedCornerShape(12.dp)))
                Box(Modifier.fillMaxWidth().weight(1f).background(block.copy(alpha = block.alpha * 0.6f), RoundedCornerShape(12.dp)))
            }
            if (selected) {
                Box(
                    Modifier.align(Alignment.TopEnd).size(26.dp).background(colors.selection, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.Check, contentDescription = null, tint = colors.onSelection, modifier = Modifier.size(16.dp))
                }
            }
        }
        Text(label, color = colors.text, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, textAlign = TextAlign.Center)
    }
}

@Preview(heightDp = 852)
@Composable
private fun AppearanceDarkPreview() {
    EmploiGoTheme(appTheme = AppTheme.V2_SOMBRE) {
        AppearanceScreen(AppearanceUiState(ThemeFamily.V2, dark = true), {}, {})
    }
}

@Preview(heightDp = 852)
@Composable
private fun AppearanceLightPreview() {
    EmploiGoTheme(appTheme = AppTheme.ML_CLAIR) {
        Box(Modifier.background(Color.White)) { AppearanceScreen(AppearanceUiState(ThemeFamily.MISSION_LOCALE, dark = false), {}, {}) }
    }
}
