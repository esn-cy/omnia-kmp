package org.esncy.omnia.library.core.exceptions

/**
 * Thrown when required app configuration fields are missing or empty.
 *
 * @param configTitles Human-readable names of the missing configuration fields.
 */
class ConfigurationException(
    val configTitles: List<String>,
) : Exception() {
    override val message: String
        get() = "Configuration Error: Please check the ${configTitles.joinToString(", ")}"
}
