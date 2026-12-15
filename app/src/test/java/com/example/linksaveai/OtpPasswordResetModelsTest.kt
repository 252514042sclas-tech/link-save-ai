package com.example.linksaveai

import com.example.linksaveai.data.ForgotPasswordDto
import com.example.linksaveai.data.ResetPasswordDto
import com.example.linksaveai.data.ResetPasswordRequest
import com.example.linksaveai.data.VerifyOtpDto
import com.example.linksaveai.data.VerifyOtpRequest
import com.example.linksaveai.util.PasswordSecurityUtils
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OtpPasswordResetModelsTest {

    private val gson = Gson()

    @Test
    fun verifyOtpRequestAndResponseSerializationMatchesPhpContract() {
        val req = VerifyOtpRequest(email = "user@gmail.com", otp = "482910")
        val reqJson = gson.toJson(req)
        assertTrue(reqJson.contains("\"email\":\"user@gmail.com\""))
        assertTrue(reqJson.contains("\"otp\":\"482910\""))

        val responseJson = """
            {
              "email": "user@gmail.com",
              "verified": true,
              "reset_grant": "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
              "grant_expires_in_minutes": 15,
              "message": "OTP verified."
            }
        """.trimIndent()
        val dto = gson.fromJson(responseJson, VerifyOtpDto::class.java)
        assertTrue(dto.verified)
        assertEquals(15, dto.grantExpiresInMinutes)
        assertEquals(64, dto.resetGrant.length)
    }

    @Test
    fun resetPasswordRequestUsesResetGrantInsteadOfManualToken() {
        val req = ResetPasswordRequest(
            email = "user@gmail.com",
            resetGrant = "abcdef",
            newPassword = "StrongPassword@123"
        )
        val json = gson.toJson(req)
        assertTrue(json.contains("\"reset_grant\":\"abcdef\""))
        assertTrue(json.contains("\"new_password\":\"StrongPassword@123\""))
        assertFalse(json.contains("\"token\""))

        val fpJson = """
            {
              "email": "user@gmail.com",
              "status": "otp_sent",
              "resend_cooldown_seconds": 60,
              "otp_expires_in_minutes": 10,
              "message": "Sent"
            }
        """.trimIndent()
        val fpDto = gson.fromJson(fpJson, ForgotPasswordDto::class.java)
        assertEquals(60, fpDto.resendCooldownSeconds)
        assertEquals(10, fpDto.otpExpiresInMinutes)

        val resetDto = gson.fromJson("{\"email\":\"user@gmail.com\",\"updated\":true}", ResetPasswordDto::class.java)
        assertTrue(resetDto.updated)
    }

    @Test
    fun passwordComplexityMatchesBackendValidatorRules() {
        assertFalse(PasswordSecurityUtils.isStrong("weakpass"))
        assertFalse(PasswordSecurityUtils.isStrong("NoNumber@"))
        assertFalse(PasswordSecurityUtils.isStrong("NoSpecial123"))
        assertTrue(PasswordSecurityUtils.isStrong("LinkSafe@2026"))
    }
}
