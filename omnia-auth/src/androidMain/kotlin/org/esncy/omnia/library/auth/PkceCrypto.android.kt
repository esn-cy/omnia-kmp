package org.esncy.omnia.library.auth

import java.security.MessageDigest
import java.security.SecureRandom

private val secureRandom = SecureRandom()

internal actual fun randomBytes(size: Int): ByteArray =
    ByteArray(size).also { secureRandom.nextBytes(it) }

internal actual fun sha256(input: ByteArray): ByteArray =
    MessageDigest.getInstance("SHA-256").digest(input)
