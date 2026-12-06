package com.sheetgoblin
import org.junit.Test
import org.junit.Assert.*
class NotebookRulesTest {
 @Test fun tags(){assertEquals(listOf("City","Quest"),NotebookRules.tags(" City, city, , Quest"))}
 @Test fun statuses(){assertTrue(NotebookRules.statuses("Quest").contains("Completed"));assertTrue(NotebookRules.statuses("NPC").contains("Hostile"))}
}
