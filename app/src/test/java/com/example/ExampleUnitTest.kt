package com.example

import com.example.model.WorldLanguages
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun worldLanguages_includesAllIsoLanguagesAndSearchWorks() {
    val all = WorldLanguages.all
    assertTrue("Expected 180+ world languages, got ${all.size}", all.size >= 180)
    assertTrue(all.any { it.englishName.equals("Hindi", ignoreCase = true) })
    assertTrue(all.any { it.englishName.equals("Arabic", ignoreCase = true) })
    assertTrue(all.any { it.englishName.equals("Japanese", ignoreCase = true) })
    assertTrue(all.any { it.englishName.equals("Swahili", ignoreCase = true) })
    assertTrue(WorldLanguages.search("ja").any { it.englishName == "Japanese" })
    assertTrue(WorldLanguages.search("español").any { it.englishName == "Spanish" })
  }

  @Test
  fun streakMilestones_ascendsInfinitelyThroughDuolingoTiers() {
    val milestones = com.example.model.StreakMilestones.ALL
    assertEquals(listOf(3L, 7L, 14L, 30L, 50L, 75L, 100L, 150L, 200L, 300L, 365L, 500L, 1000L), milestones)

    assertEquals(7L, com.example.model.StreakMilestones.nextMilestone(3L))
    assertEquals(14L, com.example.model.StreakMilestones.nextMilestone(7L))
    assertEquals(30L, com.example.model.StreakMilestones.nextMilestone(14L))
    assertEquals(50L, com.example.model.StreakMilestones.nextMilestone(30L))
    assertEquals(75L, com.example.model.StreakMilestones.nextMilestone(50L))
    assertEquals(100L, com.example.model.StreakMilestones.nextMilestone(75L))
    assertEquals(150L, com.example.model.StreakMilestones.nextMilestone(100L))
    assertEquals(200L, com.example.model.StreakMilestones.nextMilestone(150L))
    assertEquals(1050L, com.example.model.StreakMilestones.nextMilestone(1000L))
  }
}
