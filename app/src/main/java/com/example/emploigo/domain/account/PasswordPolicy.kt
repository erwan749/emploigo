package com.example.emploigo.domain.account

/**
 * Règles de saisie du compte (domain : Kotlin pur), identiques à celles de l'API (src/modules/auth/rules.js).
 * Les deux côtés sont vérifiés par les mêmes cas : test/fixtures/password-rule-cases.json et
 * username-rule-cases.json de l'API, copiés dans app/src/test/resources (voir PasswordRuleTest).
 */
object PasswordPolicy {
    const val PASSWORD_MIN = 12
    const val PASSWORD_MAX = 128

    /** Les 5 critères affichés sous le champ mot de passe (écran 06), dans l'ordre de Figma. */
    enum class PasswordCriterion { LENGTH, UPPERCASE, LOWERCASE, DIGIT, SPECIAL }

    /**
     * Les critères respectés. La longueur est comptée en unités UTF-16 (comme l'API) ; un caractère
     * spécial est tout caractère qui n'est ni une lettre, ni un chiffre, ni une marque combinante.
     */
    fun passwordMet(password: String): Set<PasswordCriterion> {
        val met = mutableSetOf<PasswordCriterion>()
        if (password.length in PASSWORD_MIN..PASSWORD_MAX) met += PasswordCriterion.LENGTH
        var index = 0
        while (index < password.length) {
            val codePoint = password.codePointAt(index)
            index += Character.charCount(codePoint)
            when (Character.getType(codePoint).toByte()) {
                Character.UPPERCASE_LETTER -> met += PasswordCriterion.UPPERCASE
                Character.LOWERCASE_LETTER -> met += PasswordCriterion.LOWERCASE
                Character.DECIMAL_DIGIT_NUMBER -> met += PasswordCriterion.DIGIT
                Character.TITLECASE_LETTER, Character.MODIFIER_LETTER, Character.OTHER_LETTER,
                Character.NON_SPACING_MARK, Character.COMBINING_SPACING_MARK, Character.ENCLOSING_MARK -> Unit
                else -> met += PasswordCriterion.SPECIAL
            }
        }
        return met
    }

    fun passwordValid(password: String) = passwordMet(password).size == PasswordCriterion.entries.size

    const val USERNAME_MIN = 2
    const val USERNAME_MAX = 32

    /** Les 3 critères affichés sous le champ pseudo (écran 08). */
    enum class UsernameCriterion { LENGTH, CHARACTERS, NO_DOUBLE_DOT }

    /**
     * Les critères du pseudo respectés, espaces autour ignorés (l'API les retire aussi) :
     * 2 à 32 caractères, seulement des lettres sans accent, chiffres, -, _ ou ., sans deux points de suite.
     * Un pseudo vide ne respecte aucun critère.
     */
    fun usernameMet(username: String): Set<UsernameCriterion> {
        val trimmed = username.trim()
        if (trimmed.isEmpty()) return emptySet()
        val met = mutableSetOf<UsernameCriterion>()
        if (trimmed.length in USERNAME_MIN..USERNAME_MAX) met += UsernameCriterion.LENGTH
        if (trimmed.all { it in 'A'..'Z' || it in 'a'..'z' || it in '0'..'9' || it in "-_." }) met += UsernameCriterion.CHARACTERS
        if (".." !in trimmed) met += UsernameCriterion.NO_DOUBLE_DOT
        return met
    }

    fun usernameValid(username: String) = usernameMet(username).size == UsernameCriterion.entries.size

    private val EMAIL = Regex("""^[^\s@]+@[^\s@]+\.[^\s@]+$""")

    fun emailValid(email: String) = email.trim().length <= 320 && EMAIL.matches(email.trim())

    /** Les 6 chiffres du code, sans espaces ni tirets d'un copier-coller. */
    fun codeDigits(input: String) = input.filter { it.isDigit() && it in '0'..'9' }.take(6)
}
