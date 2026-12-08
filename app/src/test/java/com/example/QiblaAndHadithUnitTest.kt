package com.example

import com.example.data.SahihHadithCatalog
import com.example.data.SahihHadithSelector
import com.example.qibla.QiblaCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QiblaAndHadithUnitTest {

    @Test
    fun qiblaBearing_mumbai_pointsWestNorthwest() {
        val bearing = QiblaCalculator.calculateQiblaBearing(19.0760, 72.8777)
        // Mumbai to Makkah is ~280.1 degrees
        assertEquals(280.1, bearing, 1.0)
        assertEquals("W", QiblaCalculator.cardinalDirection(bearing).first().toString())
    }

    @Test
    fun qiblaBearing_london_pointsEastSoutheast() {
        val bearing = QiblaCalculator.calculateQiblaBearing(51.5072, -0.1276)
        // London to Makkah is ~119.0 degrees
        assertEquals(119.0, bearing, 1.0)
    }

    @Test
    fun qiblaBearing_newYork_pointsNortheast() {
        val bearing = QiblaCalculator.calculateQiblaBearing(40.7128, -74.0060)
        // New York to Makkah is ~58.5 degrees
        assertEquals(58.5, bearing, 1.0)
    }

    @Test
    fun qiblaBearing_jakarta_pointsWestNorthwest() {
        val bearing = QiblaCalculator.calculateQiblaBearing(-6.2088, 106.8456)
        // Jakarta to Makkah is ~295.1 degrees
        assertEquals(295.1, bearing, 1.0)
    }

    @Test
    fun circularAngleSmoothing_wrapsCleanlyAcrossZero() {
        val smoothed = QiblaCalculator.smoothAngle(current = 358f, target = 2f, alpha = 0.5f)
        assertEquals(0f, smoothed, 0.01f)

        assertTrue(QiblaCalculator.isAlignedWithQibla(headingDegrees = 358f, qiblaBearingDegrees = 1f))
        assertFalse(QiblaCalculator.isAlignedWithQibla(headingDegrees = 10f, qiblaBearingDegrees = 20f))
    }

    @Test
    fun sahihHadithSelector_neverRepeatsUntilCatalogExhausted_andStaysStableSameDay() {
        val catalog = SahihHadithCatalog.hadiths
        assertTrue(catalog.all { it.collection == "Sahih al-Bukhari" || it.collection == "Sahih Muslim" })

        var seen = emptySet<String>()
        var lastDate: String? = null
        var lastId: String? = null
        val pickedIds = mutableListOf<String>()

        for (day in 1..catalog.size) {
            val dateKey = "2026-12-%02d".format(day)
            val state = SahihHadithSelector.selectForDate(
                todayDateKey = dateKey,
                lastDateKey = lastDate,
                lastHadithId = lastId,
                seenIds = seen,
                catalog = catalog
            )
            // Same-day lookup must return the exact same hadith
            val sameDayRepeat = SahihHadithSelector.selectForDate(
                todayDateKey = dateKey,
                lastDateKey = dateKey,
                lastHadithId = state.selectedHadith.id,
                seenIds = state.updatedSeenIds,
                catalog = catalog
            )
            assertEquals(state.selectedHadith.id, sameDayRepeat.selectedHadith.id)

            pickedIds.add(state.selectedHadith.id)
            seen = state.updatedSeenIds
            lastDate = dateKey
            lastId = state.selectedHadith.id
        }

        // Every single hadith in the catalog was shown once with zero repeats
        assertEquals(catalog.size, pickedIds.toSet().size)

        // Next cycle after exhaustion must not repeat the immediately preceding hadith
        val nextCycle = SahihHadithSelector.selectForDate(
            todayDateKey = "2027-01-01",
            lastDateKey = lastDate,
            lastHadithId = lastId,
            seenIds = seen,
            catalog = catalog
        )
        assertNotEquals(lastId, nextCycle.selectedHadith.id)
    }

    @Test
    fun sahihHadithSelector_manualCycle_advancesThroughAllUnseenWithoutBackToBackRepeat() {
        val catalog = SahihHadithCatalog.hadiths
        var currentId = catalog.first().id
        var seen = setOf(currentId)
        val visited = mutableListOf(currentId)

        repeat(catalog.size - 1) {
            val next = SahihHadithSelector.selectNextUnseen(
                currentHadithId = currentId,
                seenIds = seen,
                catalog = catalog
            )
            assertNotEquals(currentId, next.selectedHadith.id)
            visited.add(next.selectedHadith.id)
            currentId = next.selectedHadith.id
            seen = next.updatedSeenIds
        }

        assertEquals(catalog.size, visited.toSet().size)

        // Wrap around after all seen must not repeat the immediately preceding hadith
        val wrapped = SahihHadithSelector.selectNextUnseen(
            currentHadithId = currentId,
            seenIds = seen,
            catalog = catalog
        )
        assertNotEquals(currentId, wrapped.selectedHadith.id)
    }
}
