package com.music.bitchord.desktop

import androidx.compose.foundation.ScrollbarAdapter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

class DesktopGlobalScrollbarTest {
    @Test
    fun metricsUseRealContentAndViewportPixels() {
        assertEquals(
            DesktopScrollbarMetrics(scrollOffset = 120f, maxScrollOffset = 700f),
            desktopScrollbarMetrics(scrollOffset = 120, contentSize = 1_000, viewportSize = 300),
        )
    }

    @Test
    fun metricsClampOffsetsAtBothEnds() {
        assertEquals(
            DesktopScrollbarMetrics(scrollOffset = 0f, maxScrollOffset = 700f),
            desktopScrollbarMetrics(scrollOffset = 0, contentSize = 1_000, viewportSize = 300),
        )
        assertEquals(
            DesktopScrollbarMetrics(scrollOffset = 700f, maxScrollOffset = 700f),
            desktopScrollbarMetrics(scrollOffset = 900, contentSize = 1_000, viewportSize = 300),
        )
    }

    @Test
    fun contentShorterThanViewportHasNoScrollableRange() {
        assertEquals(
            DesktopScrollbarMetrics(scrollOffset = 0f, maxScrollOffset = 0f),
            desktopScrollbarMetrics(scrollOffset = 0, contentSize = 200, viewportSize = 300),
        )
    }

    @Test
    fun unknownAndInvalidMetricsAreUnavailable() {
        assertNull(desktopScrollbarMetrics(Int.MAX_VALUE, 1_000, 300))
        assertNull(desktopScrollbarMetrics(0, Int.MAX_VALUE, 300))
        assertNull(desktopScrollbarMetrics(0, 1_000, Int.MAX_VALUE))
        assertNull(desktopScrollbarMetrics(-1, 1_000, 300))
        assertNull(desktopScrollbarMetrics(0, -1, 300))
        assertNull(desktopScrollbarMetrics(0, 1_000, 0))
    }

    @Test
    fun metricsUseLongArithmeticBeforeClamping() {
        assertEquals(
            DesktopScrollbarMetrics(scrollOffset = 0f, maxScrollOffset = 0f),
            desktopScrollbarMetrics(scrollOffset = 0, contentSize = Int.MAX_VALUE - 2, viewportSize = Int.MAX_VALUE - 1),
        )
    }

    @Test
    fun stableMetricsKeepTheDisplayedThumbRangeWhenTheLazyEstimateChanges() {
        val stable = desktopStableScrollbarMetrics(
            scrollOffset = 400,
            contentSize = 2_000,
            viewportSize = 200,
            stableContentSize = 1_000,
        )
        assertEquals(800f, requireNotNull(stable).maxScrollOffset, 0.001f)
        assertEquals(400f / 1_800f * 800f, stable.scrollOffset, 0.001f)
    }

    @Test
    fun stableMetricsUseLiveContentWhenNoSnapshotExists() {
        val live = desktopScrollbarMetrics(200, 1_000, 200)
        val displayed = desktopStableScrollbarMetrics(200, 1_000, 200, stableContentSize = null)
        assertEquals(live, displayed)
    }

    @Test
    fun stableMetricsPreserveExactLiveValuesWhenTheSnapshotMatches() {
        val live = desktopScrollbarMetrics(120, 1_000, 300)
        val displayed = desktopStableScrollbarMetrics(120, 1_000, 300, stableContentSize = 1_000)
        assertEquals(live, displayed)
    }

    @Test
    fun stableMetricsStillReachTheTrueBottomAfterTheEstimateGrows() {
        val displayed = desktopStableScrollbarMetrics(
            scrollOffset = 2_200,
            contentSize = 2_400,
            viewportSize = 200,
            stableContentSize = 1_000,
        )
        assertEquals(800f, requireNotNull(displayed).scrollOffset, 0.001f)
        assertEquals(800f, displayed.maxScrollOffset, 0.001f)
    }

    @Test
    fun invalidStableContentSizeIsUnavailable() {
        assertNull(desktopStableScrollbarMetrics(0, 1_000, 200, Int.MAX_VALUE))
        assertNull(desktopStableScrollbarMetrics(0, 1_000, 200, -1))
    }

    @Test
    fun aNewOwnerReplacesTheActiveRegistration() {
        val registry = DesktopGlobalScrollbarRegistry()
        val firstOwner = Any()
        val secondOwner = Any()
        val firstAdapter = FakeScrollbarAdapter()
        val secondAdapter = FakeScrollbarAdapter()

        registry.register(firstOwner, firstAdapter)
        registry.register(secondOwner, secondAdapter)

        assertSame(secondOwner, registry.active?.owner)
        assertSame(secondAdapter, registry.active?.adapter)
    }

    @Test
    fun disposingAnOldOwnerCannotClearTheNewRegistration() {
        val registry = DesktopGlobalScrollbarRegistry()
        val oldOwner = Any()
        val newOwner = Any()
        val newAdapter = FakeScrollbarAdapter()
        registry.register(oldOwner, FakeScrollbarAdapter())
        registry.register(newOwner, newAdapter)

        registry.clear(oldOwner)

        assertSame(newOwner, registry.active?.owner)
        assertSame(newAdapter, registry.active?.adapter)
    }

    @Test
    fun activeOwnerCanClearItsRegistration() {
        val registry = DesktopGlobalScrollbarRegistry()
        val owner = Any()
        registry.register(owner, FakeScrollbarAdapter())

        registry.clear(owner)

        assertNull(registry.active)
    }

    private class FakeScrollbarAdapter : ScrollbarAdapter {
        override val scrollOffset: Float = 0f
        override suspend fun scrollTo(containerSize: Int, scrollOffset: Float) = Unit
        override fun maxScrollOffset(containerSize: Int): Float = 0f
    }
}
