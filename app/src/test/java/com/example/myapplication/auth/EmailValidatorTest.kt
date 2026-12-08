package com.example.myapplication.auth

import com.example.myapplication.auth.domain.EmailValidator
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EmailValidatorTest {

    @Test
    fun `accepts common valid addresses`() {
        listOf(
            "name@example.com",
            "first.last@example.co.uk",
            "user+tag@sub.example.io",
            "o'brien@example.ie",
            "  padded@example.com  ",
            "UPPER@EXAMPLE.COM",
        ).forEach { assertTrue(it, EmailValidator.isValid(it)) }
    }

    @Test
    fun `rejects malformed addresses`() {
        listOf(
            "",
            "   ",
            "plainaddress",
            "@example.com",
            "name@",
            "name@example",
            "name@example.c",
            "name@@example.com",
            "name example@example.com",
            ".name@example.com",
            "name.@example.com",
            "na..me@example.com",
            "name@-example.com",
            "name@example..com",
        ).forEach { assertFalse(it, EmailValidator.isValid(it)) }
    }

    @Test
    fun `rejects overly long addresses`() {
        assertFalse(EmailValidator.isValid("a".repeat(250) + "@example.com"))
    }
}
