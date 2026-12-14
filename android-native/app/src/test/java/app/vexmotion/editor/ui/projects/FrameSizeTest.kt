// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 VEXMOTION contributors

package app.vexmotion.editor.ui.projects

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FrameSizeTest {
    @Test fun portraitAt1080IsTheUsualVerticalFrame() = assertEquals(1080 to 1920, FrameSize.of(9, 16, 1080))

    @Test fun landscapeAt1080() = assertEquals(1920 to 1080, FrameSize.of(16, 9, 1080))

    @Test fun squareAt1080() = assertEquals(1080 to 1080, FrameSize.of(1, 1, 1080))

    @Test fun fourByFiveAt1080IsTheFeedFrame() = assertEquals(1080 to 1350, FrameSize.of(4, 5, 1080))

    @Test fun threeByFourAt1080() = assertEquals(1080 to 1440, FrameSize.of(3, 4, 1080))

    @Test fun ultrawideAt1080() = assertEquals(2520 to 1080, FrameSize.of(21, 9, 1080))

    @Test fun fourKIsUhdInLandscapeAndPortrait() {
        assertEquals(3840 to 2160, FrameSize.of(16, 9, 2160))
        assertEquals(2160 to 3840, FrameSize.of(9, 16, 2160))
    }

    @Test fun twoKIs2048By1152() = assertEquals(2048 to 1152, FrameSize.of(16, 9, 1152))

    @Test fun anOddLongSideIsMadeEven() = assertEquals(854 to 480, FrameSize.of(16, 9, 480))

    @Test fun ultrawideAt4KStaysInsideTheEngineLimit() = assertEquals(5040 to 2160, FrameSize.of(21, 9, 2160))

    @Test fun aSideOverTheLimitIsRefused() {
        assertNull(FrameSize.of(21, 9, 4320))
        assertNull(FrameSize.exact(9000, 1080))
    }

    @Test fun nonsenseIsRefused() {
        assertNull(FrameSize.of(0, 9, 1080))
        assertNull(FrameSize.of(16, -9, 1080))
        assertNull(FrameSize.of(16, 9, 0))
        assertNull(FrameSize.exact(32, 1080))
    }

    @Test fun anExactSizeIsMadeEven() = assertEquals(1280 to 720, FrameSize.exact(1279, 719))

    @Test fun everyPresetFitsEveryRatio() {
        for (ratio in FrameSize.RATIOS) for (resolution in FrameSize.RESOLUTIONS) {
            val size = FrameSize.of(ratio.width, ratio.height, resolution.shortSide)
            assertEquals("${ratio.label} at ${resolution.label}", true, size != null)
        }
    }
}
