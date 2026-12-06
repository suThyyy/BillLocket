package com.billlocket.app.feature.account

enum class AuthFieldError { EMAIL, PASSWORD, USER_NAME, DISPLAY_NAME, PASSWORD_MISMATCH }

/** Client-side mirror of HOP-DONG-API §1; the server validates again. */
object AuthValidation {
    private val userNamePattern = Regex("[a-z0-9_]{3,20}")
    private val emailPattern = Regex("""[^@\s]+@[^@\s]+\.[^@\s]+""")

    fun isValidUserName(value: String): Boolean = userNamePattern.matches(value)

    fun isValidEmail(value: String): Boolean = emailPattern.matches(value.trim())

    fun isValidPassword(value: String): Boolean =
        value.length >= 8 &&
            value.any(Char::isUpperCase) &&
            value.any(Char::isLowerCase) &&
            value.any(Char::isDigit) &&
            value.any { !it.isLetterOrDigit() && !it.isWhitespace() }

    fun validateLogin(email: String, password: String): Set<AuthFieldError> = buildSet {
        if (!isValidEmail(email)) add(AuthFieldError.EMAIL)
        if (password.isEmpty()) add(AuthFieldError.PASSWORD)
    }

    fun validateRegister(email: String, password: String, confirm: String, userName: String, displayName: String): Set<AuthFieldError> = buildSet {
        if (!isValidEmail(email)) add(AuthFieldError.EMAIL)
        if (!isValidPassword(password)) add(AuthFieldError.PASSWORD)
        if (password != confirm) add(AuthFieldError.PASSWORD_MISMATCH)
        if (!isValidUserName(userName)) add(AuthFieldError.USER_NAME)
        if (displayName.isBlank() || displayName.length > 100) add(AuthFieldError.DISPLAY_NAME)
    }
}
