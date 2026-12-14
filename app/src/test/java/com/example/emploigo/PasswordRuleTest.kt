package com.example.emploigo

import com.example.emploigo.data.auth.AccountRules
import com.example.emploigo.data.auth.AccountRules.PasswordCriterion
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
            val missing = PasswordCriterion.entries.toSet() - AccountRules.passwordMet(password)
            assertEquals(name, expectedMissing, missing)
            assertEquals(name, case["accepted"]!!.jsonPrimitive.boolean, AccountRules.passwordValid(password))
        }
    }

    @Test
    fun pseudoEmailEtCode() {
        assertTrue(AccountRules.usernameValid("jeune_dijon.21"))
        assertFalse(AccountRules.usernameValid("léa"))
        assertFalse(AccountRules.usernameValid("a"))
        assertFalse(AccountRules.usernameValid("a..b"))
        assertTrue(AccountRules.emailValid(" neo@exemple.fr "))
        assertFalse(AccountRules.emailValid("neo@exemple"))
        assertEquals("482913", AccountRules.codeDigits("482 913"))
        assertEquals("123456", AccountRules.codeDigits("12-34-56-78"))
    }
}
