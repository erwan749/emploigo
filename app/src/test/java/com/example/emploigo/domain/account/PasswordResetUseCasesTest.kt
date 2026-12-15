package com.example.emploigo.domain.account

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

private const val NEW = "Soleil-Dijon-2026"

class PasswordResetUseCasesTest {
    private val asked = mutableListOf<String>()
    private val requestLink = RequestPasswordResetLink { email -> asked += email; ResetLinkResult.Sent }

    private var resets = 0
    private val resetPassword = ResetPassword { _, _, _ -> resets++; PasswordResetResult.Success }

    @Test
    fun `demande - l'adresse est verifiee puis envoyee sans espaces`() = runTest {
        assertEquals(ResetLinkResult.InvalidEmail, requestLink(""))
        assertEquals(ResetLinkResult.InvalidEmail, requestLink("neo@exemple"))
        assertEquals(ResetLinkResult.Sent, requestLink("  neo@exemple.fr "))
        assertEquals(listOf("neo@exemple.fr"), asked)
    }

    @Test
    fun `nouveau mot de passe - rien ne part sans lien, mot de passe valable et confirmation`() = runTest {
        assertEquals(PasswordResetResult.InvalidLink, resetPassword(null, NEW, NEW))
        assertEquals(PasswordResetResult.InvalidLink, resetPassword(" ", NEW, NEW))
        assertEquals(PasswordResetResult.WeakPassword, resetPassword("jeton", "Soleil-2026", "Soleil-2026"))
        assertEquals(PasswordResetResult.ConfirmationMismatch, resetPassword("jeton", NEW, "$NEW!"))
        assertEquals(0, resets)
        assertEquals(PasswordResetResult.Success, resetPassword("jeton", NEW, NEW))
        assertEquals(1, resets)
    }
}
