package com.ay.markyou

import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class NoteTextTest {
    @Test fun quickNameHasNoColon() =
        assertEquals("Quick note 22 Dec 14.05", NoteText.quickName(LocalDateTime.of(2026, 12, 22, 14, 5)))

    @Test fun freeNameCounts() =
        assertEquals("A 3.md", NoteText.freeName("A", listOf("a.md", "A 2.md")))

    @Test fun folderNameDropsUnsafeCharacters() = assertEquals("My notes", NoteText.folderName(" ..My/ notes: "))

    @Test fun previewDropsMarks() = assertEquals(
        "Plan Pack the bag ☐ Water ☑ Snacks see the guide",
        NoteText.preview("---\ntags: x\n---\n# Plan\nPack **the** *bag*\n- [ ] Water\n- [x] Snacks\nsee [the guide](g.md)\n![p](a.png)"),
    )

    @Test fun sections() {
        val today = LocalDate.of(2026, 12, 22)
        assertEquals("Today", NoteText.section(today, today))
        assertEquals("Earlier", NoteText.section(today.minusDays(1), today))
    }

    @Test fun ignoreRuleAddedOnce() {
        assertEquals("*.tmp\n/.trash\n", NoteText.withIgnoreRule("*.tmp"))
        assertEquals("/.trash\n", NoteText.withIgnoreRule("/.trash\n"))
    }
}
