package com.sheetgoblin

internal enum class CreatorPage(val label: String) {
 Basics("Basics"), Species("Species"), Class("Class"), Spells("Spells"),
 Background("Background"), Equipment("Equipment"), Review("Review character")
}

internal object CreatorFlow {
 fun pages(hasClassSpells: Boolean): List<CreatorPage> =
  CreatorPage.entries.filter { hasClassSpells || it != CreatorPage.Spells }

 // Old drafts used six numeric steps with class/background/ancestry sharing a page.
 fun resume(saved: String, legacyStep: Int): CreatorPage =
  CreatorPage.entries.firstOrNull { it.name == saved }
   ?: listOf(CreatorPage.Basics, CreatorPage.Species, CreatorPage.Basics,
    CreatorPage.Background, CreatorPage.Equipment, CreatorPage.Review)
    .getOrElse(legacyStep) { CreatorPage.Basics }

 fun assign(scores: List<Int>, index: Int, score: Int): List<Int> {
  if (index !in scores.indices || scores[index] == score || score !in scores) return scores
  val other = scores.indexOf(score)
  return scores.toMutableList().apply {
   this[other] = this[index]
   this[index] = score
  }
 }
}
