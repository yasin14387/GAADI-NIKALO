package com.example

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

  @Test
  fun levels1To100AreDeterministicAndSolvable() {
    var obstacleLevels = 0
    var gateLevels = 0
    var bossLevels = 0

    for (lvl in 1..100) {
      val first = LevelGenerator.generateLevel(lvl)
      val second = LevelGenerator.generateLevel(lvl)
      assertEquals("Level $lvl must be deterministic", first, second)
      assertTrue("Level $lvl must be solvable", LevelGenerator.verifySolvable(first))
      assertTrue("Level $lvl must have cars", first.cars.size >= 4)
      if (first.obstacles.isNotEmpty()) obstacleLevels++
      if (first.gates.isNotEmpty()) gateLevels++
      if (first.isBoss) bossLevels++
    }

    assertEquals("Levels 11..100 should have obstacles", 90, obstacleLevels)
    assertEquals("Levels 26..100 should have gates", 75, gateLevels)
    assertEquals("Every 10th level should be a Boss Lot", 10, bossLevels)
  }
}
