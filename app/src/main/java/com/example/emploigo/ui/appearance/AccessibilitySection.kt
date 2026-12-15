package com.example.emploigo.ui.appearance

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.emploigo.R
import com.example.emploigo.data.accessibility.AccessibilitySettings
import com.example.emploigo.data.accessibility.ColorBlindness
import com.example.emploigo.data.accessibility.ReadingFont
import com.example.emploigo.data.accessibility.TextSize
import com.example.emploigo.ui.theme.AppTheme
import com.example.emploigo.ui.theme.EmploiGoTheme
import com.example.emploigo.ui.theme.Inter
import com.example.emploigo.ui.theme.InterFamily
import com.example.emploigo.ui.theme.JetBrainsMono
import com.example.emploigo.ui.theme.LexendFamily
import com.example.emploigo.ui.theme.colorBlindGroupColors

/**
 * Section « Accessibilité » de l'écran 20 (Figma 530:7662) : taille du texte, police de lecture
 * et mode daltonien. Les palettes ne s'affichent que si le mode daltonien est activé.
 */
@Composable
fun AccessibilitySection(settings: AccessibilitySettings, onIntent: (AppearanceIntent) -> Unit, modifier: Modifier = Modifier) {
    val colors = EmploiGoTheme.colors
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(28.dp)) {
        Text(stringResource(R.string.a11y_title), color = colors.text, fontFamily = JetBrainsMono, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(stringResource(R.string.a11y_text_size), color = colors.text, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Text(stringResource(R.string.a11y_text_size_hint), color = colors.textSecondary, fontFamily = Inter, fontSize = 12.sp)
            }
            TextSizeSelector(settings.textSize) { onIntent(AppearanceIntent.TextSizeSelected(it)) }
            Column(
                Modifier.fillMaxWidth().card().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(stringResource(R.string.a11y_preview), color = colors.text, fontFamily = Inter, fontSize = 11.sp)
                Text(stringResource(R.string.a11y_preview_text), color = colors.text, fontFamily = Inter, fontSize = 16.sp)
            }
        }

        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.a11y_font), color = colors.text, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            FontOption(InterFamily, R.string.a11y_font_standard, R.string.a11y_font_standard_hint, settings.font == ReadingFont.STANDARD) {
                onIntent(AppearanceIntent.FontSelected(ReadingFont.STANDARD))
            }
            FontOption(LexendFamily, R.string.a11y_font_dyslexia, R.string.a11y_font_dyslexia_hint, settings.font == ReadingFont.DYSLEXIA) {
                onIntent(AppearanceIntent.FontSelected(ReadingFont.DYSLEXIA))
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ColorBlindSwitch(settings.colorBlindMode) { onIntent(AppearanceIntent.ColorBlindModeChanged(it)) }
            if (settings.colorBlindMode) {
                Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(
                        Triple(ColorBlindness.PROTANOPIA, R.string.a11y_protanopia, R.string.a11y_protanopia_hint),
                        Triple(ColorBlindness.DEUTERANOPIA, R.string.a11y_deuteranopia, R.string.a11y_deuteranopia_hint),
                        Triple(ColorBlindness.TRITANOPIA, R.string.a11y_tritanopia, R.string.a11y_tritanopia_hint),
                    ).forEach { (type, title, hint) ->
                        OptionCard(
                            title = stringResource(title),
                            subtitle = stringResource(hint),
                            selected = settings.colorBlindness == type,
                            onClick = { onIntent(AppearanceIntent.ColorBlindnessSelected(type)) },
                            leading = { PaletteDots(colorBlindGroupColors(type)) },
                        )
                    }
                }
            }
        }
    }
}

/** Fond `surface`, contour fin et coins de 14 : cartes de la section. */
@Composable
private fun Modifier.card(): Modifier {
    val colors = EmploiGoTheme.colors
    val shape = RoundedCornerShape(14.dp)
    return background(colors.surface, shape).border(1.dp, colors.border, shape)
}

/** « Sélecteur taille » : 4 options, la choisie sur fond `selection`. */
@Composable
private fun TextSizeSelector(selected: TextSize, onSelect: (TextSize) -> Unit) {
    val colors = EmploiGoTheme.colors
    val options = listOf(
        Triple(TextSize.SMALL, R.string.a11y_size_small, 13),
        Triple(TextSize.NORMAL, R.string.a11y_size_normal, 16),
        Triple(TextSize.LARGE, R.string.a11y_size_large, 19),
        Triple(TextSize.EXTRA_LARGE, R.string.a11y_size_extra_large, 22),
    )
    Row(
        Modifier.fillMaxWidth().card().padding(4.dp).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        options.forEach { (size, label, letter) ->
            val isSelected = size == selected
            val content = if (isSelected) colors.onSelection else colors.text
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (isSelected) colors.selection else Color.Transparent)
                    .selectable(selected = isSelected, role = Role.RadioButton) { onSelect(size) }
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.Bottom),
            ) {
                Text("A", color = content, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = letter.sp)
                Text(stringResource(label), color = content, fontFamily = Inter, fontSize = 11.sp, maxLines = 1)
            }
        }
    }
}

/** Option de police : échantillon « Aa » et textes écrits dans la police proposée. */
@Composable
private fun FontOption(family: FontFamily, title: Int, hint: Int, selected: Boolean, onClick: () -> Unit) {
    val colors = EmploiGoTheme.colors
    OptionCard(
        title = stringResource(title),
        subtitle = stringResource(hint),
        selected = selected,
        onClick = onClick,
        fontFamily = family,
        leading = {
            Box(
                Modifier.size(44.dp).background(colors.surface, RoundedCornerShape(10.dp)).border(1.dp, colors.border, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text("Aa", color = colors.text, fontFamily = family, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
            }
        },
    )
}

/**
 * Carte à choix unique de la maquette : choisie = fond `selection` à 14 % et contour `selection`,
 * sinon fond `surface` ; bouton radio à droite.
 */
@Composable
private fun OptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    leading: @Composable () -> Unit,
    fontFamily: FontFamily = Inter,
) {
    val colors = EmploiGoTheme.colors
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .then(
                if (selected) Modifier.background(colors.selection.copy(alpha = 0.14f)).border(1.5.dp, colors.selection, shape)
                else Modifier.card(),
            )
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        leading()
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = colors.text, fontFamily = fontFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(subtitle, color = colors.textSecondary, fontFamily = fontFamily, fontSize = 12.sp)
        }
        RadioDot(selected)
    }
}

@Composable
private fun RadioDot(selected: Boolean) {
    val colors = EmploiGoTheme.colors
    Box(
        Modifier.size(22.dp).border(2.dp, if (selected) colors.selection else colors.textSecondary.copy(alpha = 0.5f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) Box(Modifier.size(10.dp).background(colors.selection, CircleShape))
    }
}

/** « Interrupteur mode daltonien ». */
@Composable
private fun ColorBlindSwitch(on: Boolean, onChange: (Boolean) -> Unit) {
    val colors = EmploiGoTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .card()
            .toggleable(value = on, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(R.string.a11y_color_blind), color = colors.text, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(stringResource(R.string.a11y_color_blind_hint), color = colors.text, fontFamily = Inter, fontSize = 12.sp)
        }
        // Le toucher est géré par toute la ligne (lecteur d'écran : un seul élément).
        Switch(
            checked = on,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedTrackColor = colors.selection,
                checkedThumbColor = colors.bg,
                checkedBorderColor = colors.selection,
                uncheckedTrackColor = colors.bg,
                uncheckedThumbColor = colors.textSecondary,
                uncheckedBorderColor = colors.textSecondary,
            ),
        )
    }
}

/** « Palette adaptée » : 4 pastilles de 18 qui se chevauchent, contour crème. */
@Composable
private fun PaletteDots(palette: List<Color>) {
    Box(Modifier.width(54.dp).size(width = 54.dp, height = 18.dp)) {
        palette.forEachIndexed { index, color ->
            Box(
                Modifier
                    .offset(x = (index * 12).dp)
                    .size(18.dp)
                    .background(color, CircleShape)
                    .border(1.dp, Color(0xFFFAFBF3), CircleShape),
            )
        }
    }
}

@Preview(heightDp = 900)
@Composable
private fun AccessibilitySectionPreview() {
    EmploiGoTheme(appTheme = AppTheme.V2_SOMBRE) {
        Box(Modifier.background(EmploiGoTheme.colors.bg).padding(24.dp)) {
            AccessibilitySection(AccessibilitySettings(colorBlindMode = true), {})
        }
    }
}
