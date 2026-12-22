package org.esncy.omnia.library.auth

internal expect fun randomBytes(size: Int): ByteArray

internal expect fun sha256(input: ByteArray): ByteArray
