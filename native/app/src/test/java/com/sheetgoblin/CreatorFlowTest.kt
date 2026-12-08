package com.sheetgoblin

import org.junit.Assert.assertEquals
import org.junit.Test

class CreatorFlowTest {
 @Test fun casterAndNoncasterFollowReferenceOrder() {
  val base = listOf(CreatorPage.Basics, CreatorPage.Species, CreatorPage.Class,
   CreatorPage.Background, CreatorPage.Equipment, CreatorPage.Review)
  assertEquals(base, CreatorFlow.pages(false))
  assertEquals(base.take(3) + CreatorPage.Spells + base.drop(3), CreatorFlow.pages(true))
 }

 @Test fun oldDraftResumesAndNewDraftUsesStableName() {
  assertEquals(CreatorPage.Basics, CreatorFlow.resume("", 2))
  assertEquals(CreatorPage.Equipment, CreatorFlow.resume("", 4))
  assertEquals(CreatorPage.Review, CreatorFlow.resume("", 5))
  assertEquals(CreatorPage.Spells, CreatorFlow.resume("Spells", 0))
 }

 @Test fun selectingScoreSwapsWithoutChangingRolledMultiset() {
  val rolled = listOf(11, 12, 12, 8, 15, 16)
  assertEquals(listOf(11, 16, 12, 8, 15, 12), CreatorFlow.assign(rolled, 1, 16))
  assertEquals(rolled, CreatorFlow.assign(rolled, 2, 12))
  assertEquals(rolled, CreatorFlow.assign(rolled, 5, 14))
 }
}
