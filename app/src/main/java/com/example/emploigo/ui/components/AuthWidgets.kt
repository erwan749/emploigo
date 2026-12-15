package com.example.emploigo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.emploigo.R
import com.example.emploigo.domain.account.PasswordPolicy.PasswordCriterion
import com.example.emploigo.domain.account.PasswordPolicy.UsernameCriterion
import com.example.emploigo.ui.theme.EmploiGoTheme
import com.example.emploigo.ui.theme.Inter
import com.example.emploigo.ui.theme.JetBrainsMono

/**
 * Case à cocher de Figma (20 dp, coins 6 dp, contour 2 dp `textSecondary`) suivie de son texte.
 * Toute la ligne est cliquable (cible tactile plus grande).
 */
@Composable
fun AuthCheckbox(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier, label: @Composable () -> Unit) {
    val colors = EmploiGoTheme.colors
    val shape = RoundedCornerShape(6.dp)
    Row(
        modifier = modifier.toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheckedChange),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            Modifier
                .size(20.dp)
                .background(if (checked) colors.primary else colors.surface, shape)
                .border(2.dp, if (checked) colors.primary else colors.textSecondary, shape),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) Icon(Icons.Filled.Check, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(14.dp))
        }
        Box(Modifier.weight(1f)) { label() }
    }
}

/**
 * Les 5 règles du mot de passe sous le champ (écran 06) : « ○ » tant qu'une règle manque,
 * « ✓ » en vert (`primary`) dès qu'elle est respectée, mis à jour à chaque frappe.
 */
@Composable
fun PasswordRulesList(met: Set<PasswordCriterion>, modifier: Modifier = Modifier) {
    val labels = stringArrayResource(R.array.auth_password_rules)
    RulesChecklist(PasswordCriterion.entries.mapIndexed { index, criterion -> labels[index] to (criterion in met) }, modifier)
}

/** Les 3 règles du pseudo sous le champ (écran 08), affichées comme celles du mot de passe. */
@Composable
fun UsernameRulesList(met: Set<UsernameCriterion>, modifier: Modifier = Modifier) {
    val labels = stringArrayResource(R.array.auth_username_rules)
    RulesChecklist(UsernameCriterion.entries.mapIndexed { index, criterion -> labels[index] to (criterion in met) }, modifier)
}

/** Une liste de règles : « ○ » tant qu'une règle manque, « ✓ » dès qu'elle est respectée. */
@Composable
private fun RulesChecklist(rules: List<Pair<String, Boolean>>, modifier: Modifier = Modifier) {
    val colors = EmploiGoTheme.colors
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        rules.forEach { (label, ok) ->
            Text(
                text = (if (ok) "✓  " else "○  ") + label,
                // Sur fond clair, primary (jaune ou vert clair) passe sous 3:1 : on garde le texte, en gras.
                color = when {
                    !ok -> colors.textSecondary
                    colors.isDark -> colors.primary
                    else -> colors.text
                },
                fontFamily = Inter,
                fontWeight = if (ok) FontWeight.SemiBold else FontWeight.Normal,
                fontSize = 13.sp,
                lineHeight = 20.sp,
            )
        }
    }
}

/**
 * Saisie du code à 6 chiffres (écran 07) : 6 cases de 50 × 60 dp. Un seul champ invisible reçoit
 * le texte (clavier numérique, collage d'un code entier) ; les cases ne font que l'afficher.
 */
@Composable
fun CodeInput(code: String, onCodeChange: (String) -> Unit, label: String, modifier: Modifier = Modifier, isError: Boolean = false) {
    val colors = EmploiGoTheme.colors
    BasicTextField(
        value = code,
        onValueChange = onCodeChange,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        modifier = modifier.semantics { contentDescription = label },
        decorationBox = {
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                repeat(6) { index ->
                    val shape = RoundedCornerShape(12.dp)
                    val active = index == code.length
                    val border = when {
                        isError -> colors.danger
                        active -> colors.textSecondary
                        else -> colors.borderStrong
                    }
                    Box(
                        Modifier
                            .width(50.dp)
                            .height(60.dp)
                            .background(colors.surface, shape)
                            .border(if (active || isError) 2.dp else 1.dp, border, shape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            code.getOrNull(index)?.toString() ?: "",
                            color = colors.text,
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 24.sp,
                        )
                    }
                }
            }
        },
    )
}

/** Titre d'écran en JetBrains Mono ExtraBold (28 sp), suivi d'un sous-titre `textSecondary`. */
@Composable
fun AuthTitle(title: String, subtitle: String?, modifier: Modifier = Modifier, titleSize: Int = 28) {
    val colors = EmploiGoTheme.colors
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, color = colors.text, fontFamily = JetBrainsMono, fontWeight = FontWeight.ExtraBold, fontSize = titleSize.sp, lineHeight = (titleSize * 1.2).sp)
        if (subtitle != null) Text(subtitle, color = colors.textSecondary, fontFamily = Inter, fontSize = 15.sp, lineHeight = 21.sp)
    }
}

/** Bandeau d'erreur réseau ou serveur des écrans de compte (les champs gardent leur contenu). */
@Composable
fun AuthErrorMessage(text: String, modifier: Modifier = Modifier) {
    val colors = EmploiGoTheme.colors
    Text(
        text,
        modifier = modifier
            .background(colors.danger.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
            .border(1.dp, colors.danger, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        color = colors.text,
        fontFamily = Inter,
        fontSize = 13.sp,
    )
}

