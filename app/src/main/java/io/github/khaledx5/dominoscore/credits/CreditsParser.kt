package io.github.khaledx5.dominoscore.credits

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** The list as read from JSON, before any check. */
@Serializable
private data class CreditsFile(val version: Int, val contributors: List<ContributorEntry>)

@Serializable
private data class ContributorEntry(
    @SerialName("name_en") val nameEn: String = "",
    @SerialName("name_ar") val nameAr: String = "",
    @SerialName("role_en") val roleEn: String = "",
    @SerialName("role_ar") val roleAr: String = "",
)

/** The checked contributors, in file order, plus what was wrong with the file, for the log. */
data class ParsedCredits(val contributors: List<Contributor>, val problems: List<String>)

/**
 * Reads and checks credits.json. A file that cannot be read, or has another version, gives an empty
 * list. An entry without an English name is skipped and reported; blank optional fields count as missing.
 */
object CreditsParser {

    const val SUPPORTED_VERSION = 1

    private val json = Json { ignoreUnknownKeys = true }

    fun parse(content: String): ParsedCredits {
        val file = try {
            json.decodeFromString<CreditsFile>(content)
        } catch (error: SerializationException) {
            return empty("Unreadable credits: ${error.message}")
        } catch (error: IllegalArgumentException) {
            return empty("Invalid credits: ${error.message}")
        }
        if (file.version != SUPPORTED_VERSION) {
            return empty("Unsupported credits version ${file.version}")
        }

        val problems = mutableListOf<String>()
        val contributors = file.contributors.mapIndexedNotNull { index, entry ->
            if (entry.nameEn.isBlank()) {
                problems += "Contributor ${index + 1} has no English name"
                null
            } else {
                Contributor(
                    nameEn = entry.nameEn.trim(),
                    nameAr = entry.nameAr.trimToNull(),
                    roleEn = entry.roleEn.trimToNull(),
                    roleAr = entry.roleAr.trimToNull(),
                )
            }
        }
        return ParsedCredits(contributors, problems)
    }

    private fun String.trimToNull(): String? = trim().ifEmpty { null }

    private fun empty(problem: String) = ParsedCredits(emptyList(), listOf(problem))
}
