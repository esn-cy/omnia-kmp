package org.esncy.omnia.library.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import org.esncy.omnia.library.ui.color.brighten
import org.esncy.omnia.library.ui.color.darken
import org.esncy.omnia.library.ui.navigation.Destination
import org.esncy.omnia.library.ui.navigation.NavigationRailPosition
import org.esncy.omnia.library.ui.navigation.initialsFromName
import org.esncy.omnia.library.ui.resources.common.Res
import org.esncy.omnia.library.ui.resources.common.home_outlined
import org.esncy.omnia.library.ui.status.GridSlot
import org.esncy.omnia.library.ui.status.Status
import org.esncy.omnia.library.ui.status.packGrid
import org.jetbrains.compose.resources.DrawableResource
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UILogicUnitTest {
    private data class FakeStatus(
        override val label: String,
        override val value: String? = null,
        override val width: Int = 1,
        override val height: Int = 1,
        override val icon: DrawableResource = Res.drawable.home_outlined,
    ) : Status

    private data class FakeDestination(
        override val route: String,
        override val label: String,
        override val icons: Pair<DrawableResource, DrawableResource> =
            Res.drawable.home_outlined to Res.drawable.home_outlined,
    ) : Destination

    private fun assertColorNear(expected: Color, actual: Color, eps: Float = 0.01f) {
        assertTrue(
            abs(expected.red - actual.red) < eps,
            "red: expected ${expected.red}, got ${actual.red}"
        )
        assertTrue(
            abs(expected.green - actual.green) < eps,
            "green: expected ${expected.green}, got ${actual.green}"
        )
        assertTrue(
            abs(expected.blue - actual.blue) < eps,
            "blue: expected ${expected.blue}, got ${actual.blue}"
        )
        assertTrue(
            abs(expected.alpha - actual.alpha) < eps,
            "alpha: expected ${expected.alpha}, got ${actual.alpha}"
        )
    }

    @Test
    fun colorDarkenAndBrightenBlendAndClampFactors() {
        val midGray = Color(0.5f, 0.5f, 0.5f, 1f)

        assertColorNear(midGray, midGray.darken(0f))
        assertColorNear(Color.Black, midGray.darken(1f))
        assertColorNear(midGray, midGray.darken(-5f))
        assertColorNear(Color.Black, midGray.darken(5f))
        assertColorNear(lerp(midGray, Color.Black, 0.3f), midGray.darken())
        assertColorNear(lerp(midGray, Color.Black, 0.3f), midGray.darken(0.3f))
        assertTrue(midGray.darken(0.3f).luminance() < midGray.luminance())
        assertTrue(midGray.darken(0.6f).luminance() < midGray.darken(0.3f).luminance())

        assertColorNear(midGray, midGray.brighten(0f))
        assertColorNear(Color.White, midGray.brighten(1f))
        assertColorNear(midGray, midGray.brighten(-2f))
        assertColorNear(Color.White, midGray.brighten(2f))
        assertColorNear(lerp(midGray, Color.White, 0.3f), midGray.brighten())
        assertColorNear(lerp(midGray, Color.White, 0.3f), midGray.brighten(0.3f))
        assertTrue(midGray.brighten(0.3f).luminance() > midGray.luminance())
        assertTrue(midGray.brighten(0.6f).luminance() > midGray.brighten(0.3f).luminance())
    }

    @Test
    fun initialsFromNameHandlesNormalMultiWordAndBlankInputs() {
        assertEquals("JS", initialsFromName("John Smith"))
        assertEquals("A", initialsFromName("alice"))
        assertEquals("JD", initialsFromName("  john   doe   smith  "))
        assertEquals("?", initialsFromName(""))
        assertEquals("?", initialsFromName("    "))
    }

    @Test
    fun statusAndDestinationDefaultsBehaveAsDocumented() {
        val noValue = FakeStatus(label = "Network")
        assertEquals("Network", noValue.contentDescription)
        assertEquals(1, noValue.width)
        assertEquals(1, noValue.height)
        assertEquals(1, noValue.priority)
        assertNull(noValue.flashingIcon)
        assertFalse(noValue.isClickable)

        val blankValue = FakeStatus(label = "Network", value = "   ")
        assertEquals("Network", blankValue.contentDescription)

        val withValue = FakeStatus(label = "Network", value = "Online", width = 2, height = 2)
        assertEquals("Network: Online", withValue.contentDescription)
        assertEquals(4, withValue.priority)

        val dest = FakeDestination(route = "home", label = "Home")
        assertEquals("Home", dest.contentDescription)
        assertEquals(NavigationRailPosition.Top, dest.position)
    }

    @Test
    fun packGridPlacesSettledAndArrivingItemsWithoutOverlap() {
        assertEquals(emptyList(), packGrid<FakeStatus>(emptyList(), emptyList()))

        val s1 = FakeStatus("s1", width = 1, height = 1)
        val s2 = FakeStatus("s2", width = 1, height = 1)
        val large = FakeStatus("large", width = 2, height = 2)
        val wide = FakeStatus("wide", width = 2, height = 1)
        val tall = FakeStatus("tall", width = 1, height = 2)

        // Two 1x1 stack vertically in column 0
        val twoSmall = packGrid(settled = listOf(s1, s2), arriving = emptyList()).toMap()
        assertEquals(GridSlot(0, 0, 1, 1), twoSmall[s1])
        assertEquals(GridSlot(0, 1, 1, 1), twoSmall[s2])

        // 2x2 takes cols 0..1 rows 0..1; tall takes col 2 rows 0..1
        val largeAndTall = packGrid(settled = listOf(large, tall), arriving = emptyList()).toMap()
        assertEquals(GridSlot(0, 0, 2, 2), largeAndTall[large])
        assertEquals(GridSlot(2, 0, 1, 2), largeAndTall[tall])

        // Arriving 2x1 starts in a fresh far-right column (col 1) rather than tucking under a 1x1 at (0,0)
        val withArrivingWide = packGrid(settled = listOf(s1), arriving = listOf(wide)).toMap()
        assertEquals(GridSlot(0, 0, 1, 1), withArrivingWide[s1])
        assertEquals(GridSlot(1, 0, 2, 1), withArrivingWide[wide])

        // Arriving 1x1 can pack into open row 1 of col 0
        val withArrivingSmall = packGrid(settled = listOf(s1), arriving = listOf(s2)).toMap()
        assertEquals(GridSlot(0, 0, 1, 1), withArrivingSmall[s1])
        assertEquals(GridSlot(0, 1, 1, 1), withArrivingSmall[s2])

        // Verify zero cell overlaps across a mixed set
        val mixed = packGrid(settled = listOf(large, wide, tall, s1, s2), arriving = emptyList())
        val occupiedCells = mutableSetOf<Pair<Int, Int>>()
        for ([_, slot] in mixed) {
            assertTrue(slot.row >= 0 && slot.row + slot.heightSpan <= 2)
            for (c in slot.column until slot.column + slot.widthSpan) {
                for (r in slot.row until slot.row + slot.heightSpan) {
                    assertTrue(occupiedCells.add(c to r), "Overlap detected at ($c, $r)")
                }
            }
        }
    }
}
