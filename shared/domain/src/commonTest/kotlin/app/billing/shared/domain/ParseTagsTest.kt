package app.billing.shared.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class ParseTagsTest {
    @Test
    fun splitsCleansAndRemovesDuplicates() {
        assertEquals(listOf("سفر", "کار", "a b"), parseTags(" #سفر، کار,, a b , سفر"))
        assertEquals(emptyList(), parseTags(" , "))
    }
}
