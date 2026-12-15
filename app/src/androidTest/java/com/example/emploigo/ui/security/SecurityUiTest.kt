package com.example.emploigo.ui.security

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.emploigo.ui.security.deletion.DELETE_SUBMIT_TAG
import com.example.emploigo.ui.security.deletion.DeleteAccountContent
import com.example.emploigo.ui.security.deletion.DeleteAccountIntent
import com.example.emploigo.ui.security.deletion.DeleteAccountUiState
import com.example.emploigo.ui.security.password.ChangePasswordContent
import com.example.emploigo.ui.security.password.ChangePasswordUiState
import com.example.emploigo.ui.theme.AppTheme
import com.example.emploigo.ui.theme.EmploiGoTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SecurityUiTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun critere_les_champs_sont_masques_a_la_saisie_et_l_oeil_les_affiche() {
        rule.setContent {
            EmploiGoTheme(appTheme = AppTheme.V2_SOMBRE) {
                ChangePasswordContent(ChangePasswordUiState(currentPassword = "Actuel-2026!"), {}, {})
            }
        }
        // Texte affiché du champ « Mot de passe actuel » : des points tant que l'œil est fermé.
        fun shown() = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.EditableText))[0]
            .fetchSemanticsNode().config[SemanticsProperties.EditableText].text
        rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Password)).assertCountEquals(3)
        assert(shown() != "Actuel-2026!") { "texte visible : ${shown()}" }
        // L'œil du premier champ l'affiche en clair.
        rule.onAllNodes(hasContentDescription("Afficher le mot de passe"), useUnmergedTree = true)[0].performClick()
        assert(shown() == "Actuel-2026!") { "texte toujours masqué : ${shown()}" }
        rule.onNodeWithContentDescription("Masquer le mot de passe", useUnmergedTree = true).assertExists()
    }

    @Test
    fun critere_sans_case_cochee_le_bouton_de_suppression_reste_inactif() {
        rule.setContent {
            var state by remember { mutableStateOf(DeleteAccountUiState()) }
            EmploiGoTheme(appTheme = AppTheme.V2_SOMBRE) {
                DeleteAccountContent(state, { intent ->
                    state = when (intent) {
                        is DeleteAccountIntent.PasswordChanged -> state.copy(password = intent.value)
                        is DeleteAccountIntent.AcknowledgedChanged -> state.copy(acknowledged = intent.value)
                        else -> state
                    }
                }, {})
            }
        }
        rule.onNodeWithContentDescription("Confirme avec ton mot de passe").performTextInput("Actuel-2026!")
        rule.onNodeWithTag(DELETE_SUBMIT_TAG).assertIsNotEnabled()
        rule.onNodeWithText("Je comprends que mon compte sera supprimé définitivement dans 10 jours.").performClick()
        rule.onNodeWithTag(DELETE_SUBMIT_TAG).assertIsEnabled()
    }
}
