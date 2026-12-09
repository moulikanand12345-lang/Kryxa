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
}
