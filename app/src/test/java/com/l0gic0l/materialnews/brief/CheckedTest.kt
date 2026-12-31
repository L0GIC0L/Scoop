package com.l0gic0l.materialnews.brief

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The answers are ones that Gemma 4 E2B gave, or like them. */
class CheckedTest {
    private val source = "The U.S. Senate voted 62-37 on Tuesday to pass a rail bill that would raise fines to as much as \$10 million and hire 1,200 inspectors. Speaker Mike Johnson has not committed to a vote."

    @Test fun keepsWhatTheReportsSay() {
        val said = "The U.S. Senate passed a rail bill raising fines to \$10 million. The bill now goes to Speaker Mike Johnson, who has not committed to a vote."
        assertEquals(said, Checked.text(said, source))
        assertEquals("The Senate voted 62–37 for 1200 inspectors.", Checked.text("The Senate voted 62–37 for 1200 inspectors.", source))
    }

    @Test fun dropsNamesAndNumbersThatAreNotThere() {
        assertEquals("The Senate passed a rail bill.", Checked.text("The Senate passed a rail bill. President Lincoln will sign it. It costs \$25 million.", source))
        assertNull(Checked.text("President Lincoln will sign the bill.", source))
        assertNull(Checked.text("", source))
    }

    @Test fun dropsWhatIsCutOffAndWhatOnlyMakesItPretty() {
        assertEquals("The Senate passed a rail bill.", Checked.text("<think></think>**The Senate** passed a rail bill. The Speaker has not", source))
    }

    @Test fun shortFormsEndNoSentence() = assertEquals(listOf("Dr. Holt met J. Smith in the U.S. Senate.", "They talked."), Checked.sentences("Dr. Holt met J. Smith in the U.S. Senate. They talked."))
}
