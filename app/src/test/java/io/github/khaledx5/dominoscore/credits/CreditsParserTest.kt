package io.github.khaledx5.dominoscore.credits

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CreditsParserTest {

    private fun credits(vararg entries: String, version: Int = 1) =
        """{ "version": $version, "contributors": [ ${entries.joinToString()} ] }"""

    @Test
    fun readsEveryFieldInFileOrder() {
        val parsed = CreditsParser.parse(
            credits(
                """{ "name_en": "Omar", "name_ar": "عمر", "role_en": "Ideas", "role_ar": "أفكار" }""",
                """{ "name_en": "Mona", "name_ar": "منى" }""",
            ),
        )

        assertEquals(emptyList<String>(), parsed.problems)
        assertEquals(
            listOf(Contributor("Omar", "عمر", "Ideas", "أفكار"), Contributor("Mona", "منى")),
            parsed.contributors,
        )
    }

    @Test
    fun aMissingArabicNameOrRoleFallsBackToEnglish() {
        val contributor = CreditsParser.parse(credits("""{ "name_en": "Omar", "role_en": "Testing" }"""))
            .contributors.single()

        assertEquals("Omar", contributor.name(arabic = true))
        assertEquals("Testing", contributor.role(arabic = true))
    }

    @Test
    fun aMissingRoleMeansNoRole() {
        val contributor = CreditsParser.parse(
            credits("""{ "name_en": "Omar", "role_en": "  " }"""),
        ).contributors.single()

        assertNull(contributor.role(arabic = false))
        assertNull(contributor.role(arabic = true))
    }

    @Test
    fun anEntryWithoutAnEnglishNameIsSkippedAndTheRestIsKept() {
        val parsed = CreditsParser.parse(credits("""{ "name_ar": "عمر" }""", """{ "name_en": "Mona" }"""))

        assertEquals(listOf("Mona"), parsed.contributors.map { it.nameEn })
        assertEquals(1, parsed.problems.size)
    }

    @Test
    fun anEmptyListIsFine() {
        val parsed = CreditsParser.parse(credits())

        assertTrue(parsed.contributors.isEmpty())
        assertEquals(emptyList<String>(), parsed.problems)
    }

    @Test
    fun brokenJsonGivesAnEmptyList() {
        val parsed = CreditsParser.parse("{ not json")

        assertTrue(parsed.contributors.isEmpty())
        assertEquals(1, parsed.problems.size)
    }

    @Test
    fun anotherVersionGivesAnEmptyList() {
        val parsed = CreditsParser.parse(credits("""{ "name_en": "Omar" }""", version = 2))

        assertTrue(parsed.contributors.isEmpty())
        assertTrue(parsed.problems.single().contains("version 2"))
    }

    @Test
    fun theShippedFileThanksEveryoneInOrder() {
        // Unit tests run from the module folder, so the real asset is read as it will be packaged.
        val parsed = CreditsParser.parse(File("src/main/assets/credits.json").readText())

        assertEquals(emptyList<String>(), parsed.problems)
        assertEquals(listOf("Hobba", "Ahmed Peko", "Mr Hazem Nabil"), parsed.contributors.map { it.nameEn })
        assertEquals(
            listOf("هوبا", "احمد القنصل", "مستر حازم نبيل"),
            parsed.contributors.map {
                it.name(arabic = true)
            },
        )
    }
}
