package com.example.emploigo.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.emploigo.R
import com.example.emploigo.ui.theme.EmploiGoTheme
import com.example.emploigo.ui.theme.Inter

private val ButtonShape = RoundedCornerShape(16.dp)

/**
 * Bouton principal (« Se connecter → », « Continuer → »…) : 52 dp, couleur `primary`.
 * Désactivé : même bouton à 40 % d'opacité. [loading] affiche une roue et bloque le double envoi.
 * [trailing] se place après le texte (ex. l'icône « lien externe » de « Contacter l'entreprise »).
 */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = EmploiGoTheme.colors
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        shape = ButtonShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.primary,
            contentColor = colors.onPrimary,
            disabledContainerColor = colors.primary.copy(alpha = 0.4f),
            disabledContentColor = colors.onPrimary.copy(alpha = 0.6f),
        ),
        modifier = modifier.fillMaxWidth().heightIn(min = 52.dp),
    ) {
        if (loading) CircularProgressIndicator(Modifier.size(22.dp), color = colors.onPrimary, strokeWidth = 2.dp)
        else Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(text, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            trailing?.invoke()
        }
    }
}

/**
 * Bouton secondaire à contour (« Renvoyer le code », « Avatar au hasard », « Continuer avec Google »).
 * Fond `bg`, contour [borderColor] ; [leading] se place avant le texte.
 */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    borderWidth: Dp = 2.dp,
    borderColor: androidx.compose.ui.graphics.Color = EmploiGoTheme.colors.textSecondary,
    leading: (@Composable () -> Unit)? = null,
) {
    val colors = EmploiGoTheme.colors
    OutlinedButton(
        onClick = onClick,
        enabled = enabled && !loading,
        shape = ButtonShape,
        border = BorderStroke(borderWidth, if (enabled) borderColor else borderColor.copy(alpha = 0.4f)),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = colors.bg,
            contentColor = colors.text,
            disabledContainerColor = colors.bg,
            disabledContentColor = colors.text.copy(alpha = 0.5f),
        ),
        modifier = modifier.fillMaxWidth().heightIn(min = 52.dp),
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(22.dp), color = colors.text, strokeWidth = 2.dp)
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                leading?.invoke()
                Text(text, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            }
        }
    }
}

/**
 * Le logo « G » de Google pour « Continuer avec Google », dans ses couleurs officielles.
 * Pastille blanche de 24 dp : les règles de Google demandent un fond blanc derrière le logo,
 * y compris sur un thème sombre. Décoratif : le texte du bouton suffit au lecteur d'écran.
 */
@Composable
fun GoogleMark() {
    Box(Modifier.size(24.dp).background(Color.White, CircleShape), contentAlignment = Alignment.Center) {
        Image(painterResource(R.drawable.ic_google_logo), contentDescription = null, modifier = Modifier.size(18.dp))
    }
}

/** Flèche retour en haut à gauche (zone tactile de 48 dp). */
@Composable
fun BackButton(onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector = Icons.AutoMirrored.Filled.ArrowBack) {
    IconButton(onClick = onClick, modifier = modifier.size(48.dp)) {
        Icon(icon, contentDescription = stringResource(R.string.auth_back), tint = EmploiGoTheme.colors.text)
    }
}
