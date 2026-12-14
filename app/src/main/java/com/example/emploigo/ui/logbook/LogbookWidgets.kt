package com.example.emploigo.ui.logbook

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.emploigo.R
import com.example.emploigo.ui.components.BackButton
import com.example.emploigo.ui.theme.EmploiGoTheme
import com.example.emploigo.ui.theme.Inter
import com.example.emploigo.ui.theme.JetBrainsMono

/** Haut des écrans 15 et 17 : flèche retour, grand titre et sous-titre en bleu ciel. */
@Composable
internal fun LogbookHeader(title: String, subtitle: String?, onBack: () -> Unit) {
    val colors = EmploiGoTheme.colors
    Column {
        BackButton(onClick = onBack, modifier = Modifier.padding(start = 10.dp, top = 2.dp))
        Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                title,
                color = colors.text,
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 24.sp,
                modifier = Modifier.semantics { heading() },
            )
            subtitle?.let {
                Text(it, color = colors.textSecondary, fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 12.sp)
            }
        }
    }
}

/** « 3 entreprises mises de côté », ou « Aucune entreprise mise de côté ». */
@Composable
internal fun favoritesCount(count: Int): String =
    if (count == 0) stringResource(R.string.favorites_none) else pluralStringResource(R.plurals.favorites_count, count, count)

/** « TechNova », « TechNova et AutoPro », « TechNova, EmploiDirect et 1 autre ». */
@Composable
internal fun favoritesNames(names: List<String>): String = when (names.size) {
    0 -> ""
    1 -> names[0]
    2 -> stringResource(R.string.favorites_two, names[0], names[1])
    else -> pluralStringResource(R.plurals.favorites_others, names.size - 2, names[0], names[1], names.size - 2)
}
