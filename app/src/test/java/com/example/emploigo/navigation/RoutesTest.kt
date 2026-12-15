package com.example.emploigo.navigation

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Routes d'où AppNavHost renvoie à la connexion quand la session se termine (design D6). */
class RoutesTest {
    @Test
    fun `connexion et inscription restent ouvertes sans session`() {
        listOf(Routes.LOGIN, Routes.SIGNUP, Routes.SIGNUP_CREDENTIALS, Routes.SIGNUP_CODE, Routes.SIGNUP_PROFILE, Routes.SIGNUP_AVATAR)
            .forEach { assertTrue(it, Routes.isPublic(it)) }
    }

    @Test
    fun `critere - mot de passe oublie accessible sans etre connecte`() {
        listOf(Routes.FORGOT, Routes.FORGOT_RESET).forEach { assertTrue(it, Routes.isPublic(it)) }
    }

    @Test
    fun `une session revoquee sur l'ecran 21 ou 21 ter mene a la connexion`() {
        listOf(Routes.MAP, Routes.SECURITY, Routes.SECURITY_PASSWORD).forEach { assertFalse(it, Routes.isPublic(it)) }
    }
}
