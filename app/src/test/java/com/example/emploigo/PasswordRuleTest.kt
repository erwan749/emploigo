package com.example.emploigo

import com.example.emploigo.domain.account.PasswordPolicy
import com.example.emploigo.domain.account.PasswordPolicy.PasswordCriterion
import com.example.emploigo.domain.account.PasswordPolicy.UsernameCriterion
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Mêmes cas que l'API (test/fixtures/password-rule-cases.json) : l'app et le serveur ne peuvent pas diverger. */
class PasswordRuleTest {
    private val names = mapOf(
        "length" to PasswordCriterion.LENGTH,
        "uppercase" to PasswordCriterion.UPPERCASE,
        "lowercase" to PasswordCriterion.LOWERCASE,
        "digit" to PasswordCriterion.DIGIT,
        "special" to PasswordCriterion.SPECIAL,
    )

    @Test
    fun casPartagesAvecLApi() {
        val text = javaClass.classLoader!!.getResource("password-rule-cases.json").readText()
        val cases = Json.parseToJsonElement(text).jsonObject["cases"]!!.jsonArray
        assertTrue(cases.size > 20)
        for (case in cases.map { it.jsonObject }) {
            val password = case["password"]!!.jsonPrimitive.content
            val name = case["name"]!!.jsonPrimitive.content
            val expectedMissing = case["missing"]!!.jsonArray.map { names.getValue(it.jsonPrimitive.content) }.toSet()
            val missing = PasswordCriterion.entries.toSet() - PasswordPolicy.passwordMet(password)
            assertEquals(name, expectedMissing, missing)
            assertEquals(name, case["accepted"]!!.jsonPrimitive.boolean, PasswordPolicy.passwordValid(password))
        }
    }

    /** Mêmes cas que l'API (test/fixtures/username-rule-cases.json), tiret compris. */
    @Test
    fun pseudoCasPartagesAvecLApi() {
        val text = javaClass.classLoader!!.getResource("username-rule-cases.json").readText()
        val cases = Json.parseToJsonElement(text).jsonObject["cases"]!!.jsonArray
        assertTrue(cases.size > 15)
        for (case in cases.map { it.jsonObject }) {
            val name = case["name"]!!.jsonPrimitive.content
            val input = case["input"]!!.jsonPrimitive.content
            assertEquals(name, case["accepted"]!!.jsonPrimitive.boolean, PasswordPolicy.usernameValid(input))
        }
    }

    @Test
    fun pseudoCriteresAffiches() {
        assertEquals(emptySet<UsernameCriterion>(), PasswordPolicy.usernameMet("  "))
        assertEquals(setOf(UsernameCriterion.CHARACTERS, UsernameCriterion.NO_DOUBLE_DOT), PasswordPolicy.usernameMet("a"))
        assertEquals(setOf(UsernameCriterion.LENGTH, UsernameCriterion.NO_DOUBLE_DOT), PasswordPolicy.usernameMet("léa"))
        assertEquals(setOf(UsernameCriterion.LENGTH, UsernameCriterion.CHARACTERS), PasswordPolicy.usernameMet("a..b"))
        assertEquals(UsernameCriterion.entries.toSet(), PasswordPolicy.usernameMet("jean-marc"))
    }

    @Test
    fun pseudoEmailEtCode() {
        assertTrue(PasswordPolicy.usernameValid("jean-marc"))
        assertTrue(PasswordPolicy.usernameValid("jeune_dijon.21"))
        assertFalse(PasswordPolicy.usernameValid("léa"))
        assertFalse(PasswordPolicy.usernameValid("a"))
        assertFalse(PasswordPolicy.usernameValid("a..b"))
        assertTrue(PasswordPolicy.emailValid(" neo@exemple.fr "))
        assertFalse(PasswordPolicy.emailValid("neo@exemple"))
        assertEquals("482913", PasswordPolicy.codeDigits("482 913"))
        assertEquals("123456", PasswordPolicy.codeDigits("12-34-56-78"))
    }
}
