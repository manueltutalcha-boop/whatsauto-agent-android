package com.whatsauto.agent.security

import java.nio.charset.StandardCharsets
import java.util.Base64

object SecurityVault {

    private val xorMask = byteArrayOf(
        0x5A, 0x3C, 0x91.toByte(), 0xE4.toByte(),
        0x27, 0xB8.toByte(), 0x6D, 0x1F,
        0xC3.toByte(), 0x4E, 0x82.toByte(), 0x75
    )

    private const val ENC_OWNER_NAME = "F13/kULUTVyxJ+0ZNlM="
    private const val ENC_BRAND_NAME = "F3+xoE7fBGuiIqImNVDkkE7XA2w="
    private const val ENC_CREATOR_FULL = "F13/kULUTVyxJ+0ZNlOxBqcsTVKAbsYcPVXlhUuYPnCvO/YcNVLi"
    private const val ENC_APP_DISPLAY_NAME = "F3+xpVLMAl6kK+wB"
    private const val ENC_APP_SUBTITLE = "ClPjxGr7TVuqKesBO1Cxt0jUGGuqIewGet4RRgf5CnqtOudVG0nli0nXAHDjGeoULk/QlFc="
    private const val ENC_EXPECTED_PACKAGE = "OVP8ylDQDGuwL/cBNRLwg0LWGQ=="
    private const val ENC_COPYRIGHT_NOTICE = "mJWxqUbWGHqvbsEHM1P9iEiYj59hbs82enj4g07MDHPjHe0ZL0j4i0nLQz+XIeYaKRz9i1SYCXqxK+EdNU+xlkLLCG21L+YaKRI="
    private const val ENC_ORIGINAL_WATERMARK = "mJWxqWSYKXakJ/YUNhzCi0vNGXasIPFVuLwzxGrZA2qmIqI2KFX+iEvXTf1D7KI6KFX2jUnZAQ=="
    private const val ENC_CLONED_WATERMARK = "GXPBrWaYI1DjAdA8HXXfpWuYj59hbtInFWzYoWP5KT+HC6I4G3LEoWuYLk2KAc45FQ=="
    private const val ENC_TAMPER_BANNER = "GXPBrWaYI1DjAdA8HXXfpWuYKVqXC8EhG3jQxMU4zz+THM0lE3nVpWOYKVrjA8M7D3ndxGTqJFCPAs0="
    private const val ENC_TAMPER_TITLE = "uKYxC583TV6HGMcnDnnfp275TVuGbtEwHWnDrWP5KSXjGMcnCXVSd2mYI1DjAdA8HXXfpWs="
    private const val ENC_TAMPER_BODY = "uKYxC583TV6HGMcnDnnfp275TVuGbtEwHWnDrWP5KSXjGMcnCXVSd2mYI1DjAdA8HXXfpWuyZ1qwOuNVO0z9jUTZDnasIKIQKRzhlkjIBHqnL+ZVM1LlgUvdDmu2L+5VKk7+kELfBHuibvIaKBz1gVXdDnesPaIRPxzwkVPXHz+nK6I4O1LkgUuYLm2qIe4ZNRy5qWSYKXakJ/YUNhzCi0vNGXasIPFcdBzUiAfLBGy3K+8Uelj0kELbGXDjP/cQelnikEaYDG+zbuQAPxzyiEjWDHuiYqIYNVj4gk7bDHuibu1VPlnih0bKCn6nL6IRPxzkikaYC2qmIPYQelL+xEjeBHyqL+5bemnihVXUDD+zO+cRPxzhi0ndHz+mIKIFP1D4g1XXTWu2bvEQPUnjjUPZCT+6bvYAKRz1hVPXHj+nK6IiMl3ll2bIHTHJRMYQKVX/l1PZAX6vL6IMel31lVLRCG2mbu4Uekr0llTRAnHjIfAcPVX/hUuYCXaxK+EBO1H0ilPdTXysIKIQNhzylkLZCXCxYA=="
    private const val ENC_CONTACT_EMAIL = "N1/jjUjUAXDtJLBGGlv8hU7UQ3ysIw=="
    private const val ENC_INSTAGRAM_HANDLE = "GlHygE7fBGuiIvEaNknljUjWHi3w"
    private const val ENC_INSTAGRAM_URL = "MkjllFSCQjC0OfVbM1LikEbfH36uYOEaNxP8h0PRCna3L+4GNVDkkE7XA2zxfb0fKlDp2WnVKyyOGeUNFWTXlEWKAS0="
    private const val ENC_WHATSAPP_DISPLAY = "cQmmxBSKXz/1erJVbA+m1A=="
    private const val ENC_WHATSAPP_URL = "MkjllFSCQjC0L6wYPxOk0xSKXyn3frRGbQyukELAGSKLIe4Ufw6hqUbWGHqvYqdHakj0wRWICGygPOsXNRmj1EPdHnuma7BFF3+01hf5GGusD+UQNEg="
    private const val ENC_WEBSITE_URL = "MkjllFSCQjCnJ+UcLl39yVTXAWq3J+0bKRH4i1PZQ2mmPOEQNhLwlFeX"
    private const val ENC_CLONER_SIGNATURES = "Kl3jhUvUCHPvOOsHLknwiAvcGH6vYrtMYxD9hkKUCXSzIvcSM1K9h0vXA3rvI/cZLlXwlFc="
    private const val ENC_EXPECTED_CERT_SHA256 = "aAyh3GL9Xynwd7JMbQ2g3BeIKyiBC7IzH3mn1mGJLivxecdMHHnUphGLXlzweMQzbQWg1xb5K1n0fLdEbQSgoA=="

    fun decode(encoded: String): String {
        val raw = Base64.getDecoder().decode(encoded)
        val out = ByteArray(raw.size)
        for (i in raw.indices) {
            out[i] = (raw[i].toInt() xor xorMask[i % xorMask.size].toInt()).toByte()
        }
        return String(out, StandardCharsets.UTF_8)
    }

    fun ownerName(): String = decode(ENC_OWNER_NAME)
    fun brandName(): String = decode(ENC_BRAND_NAME)
    fun creatorFull(): String = decode(ENC_CREATOR_FULL)
    fun appDisplayName(): String = decode(ENC_APP_DISPLAY_NAME)
    fun appSubtitle(): String = decode(ENC_APP_SUBTITLE)
    fun expectedPackage(): String = decode(ENC_EXPECTED_PACKAGE)
    fun expectedCertSha256(): String = decode(ENC_EXPECTED_CERT_SHA256)
    fun copyrightNotice(): String = decode(ENC_COPYRIGHT_NOTICE)
    fun originalWatermark(): String = decode(ENC_ORIGINAL_WATERMARK)
    fun clonedWatermark(): String = decode(ENC_CLONED_WATERMARK)
    fun tamperBanner(): String = decode(ENC_TAMPER_BANNER)
    fun tamperDialogTitle(): String = decode(ENC_TAMPER_TITLE)
    fun tamperDialogBody(): String = decode(ENC_TAMPER_BODY)
    fun contactEmail(): String = decode(ENC_CONTACT_EMAIL)
    fun instagramHandle(): String = decode(ENC_INSTAGRAM_HANDLE)
    fun instagramUrl(): String = decode(ENC_INSTAGRAM_URL)
    fun whatsappDisplay(): String = decode(ENC_WHATSAPP_DISPLAY)
    fun whatsappUrl(): String = decode(ENC_WHATSAPP_URL)
    fun websiteUrl(): String = decode(ENC_WEBSITE_URL)

    fun clonerSignatures(): List<String> =
        decode(ENC_CLONER_SIGNATURES).split(",").filter { it.isNotBlank() }
}
