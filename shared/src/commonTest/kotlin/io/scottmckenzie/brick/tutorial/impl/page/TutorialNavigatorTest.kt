package io.scottmckenzie.brick.tutorial.impl.page

import io.scottmckenzie.brick.tutorial.TutorialSection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TutorialNavigatorTest {

    @Test
    fun startsOnTheGivenSection() {
        assertEquals(TutorialSection.TryOut, TutorialNavigator(TutorialSection.TryOut).section)
    }

    @Test
    fun noTargetUntilBothWantedAndReported() {
        val nav = TutorialNavigator(TutorialSection.Intro)
        assertNull(nav.jumpTarget)
        nav.show(TutorialSection.Intro, "tips")
        assertNull(nav.jumpTarget)
        nav.reportHeadingOffsets(mapOf("tips" to 240))
        assertEquals(240, nav.jumpTarget)
    }

    @Test
    fun reportBeforeWantGivesTargetOnWant() {
        val nav = TutorialNavigator(TutorialSection.Intro)
        nav.reportHeadingOffsets(mapOf("tips" to 240))
        assertNull(nav.jumpTarget)
        nav.show(TutorialSection.Intro, "tips")
        assertEquals(240, nav.jumpTarget)
    }

    @Test
    fun unknownAnchorHasNoTarget() {
        val nav = TutorialNavigator(TutorialSection.Intro)
        nav.reportHeadingOffsets(mapOf("tips" to 240))
        nav.show(TutorialSection.Intro, "missing")
        assertNull(nav.jumpTarget)
    }

    @Test
    fun finishingTheJumpClearsTheWantedHeading() {
        val nav = TutorialNavigator(TutorialSection.Intro)
        nav.reportHeadingOffsets(mapOf("tips" to 240))
        nav.show(TutorialSection.Intro, "tips")
        nav.finishJump()
        assertNull(nav.jumpTarget)
    }

    @Test
    fun showingWithoutAnAnchorClearsTheWantedHeading() {
        val nav = TutorialNavigator(TutorialSection.Intro)
        nav.reportHeadingOffsets(mapOf("tips" to 240))
        nav.show(TutorialSection.Intro, "tips")
        nav.show(TutorialSection.Intro)
        assertNull(nav.jumpTarget)
    }

    @Test
    fun movingToAnotherSectionForgetsTheReportedHeadings() {
        val nav = TutorialNavigator(TutorialSection.Intro)
        nav.reportHeadingOffsets(mapOf("tips" to 240))
        nav.show(TutorialSection.Config, "tips")
        assertEquals(TutorialSection.Config, nav.section)
        assertNull(nav.jumpTarget)
        nav.reportHeadingOffsets(mapOf("tips" to 90))
        assertEquals(90, nav.jumpTarget)
    }

    @Test
    fun showingTheSameSectionKeepsTheReportedHeadings() {
        val nav = TutorialNavigator(TutorialSection.Intro)
        nav.reportHeadingOffsets(mapOf("tips" to 240))
        nav.show(TutorialSection.Intro, "tips")
        assertEquals(240, nav.jumpTarget)
    }

    @Test
    fun linkToASectionAndHeadingShowsBoth() {
        val nav = TutorialNavigator(TutorialSection.Intro)
        nav.open("config#tips")
        assertEquals(TutorialSection.Config, nav.section)
        nav.reportHeadingOffsets(mapOf("tips" to 90))
        assertEquals(90, nav.jumpTarget)
    }

    @Test
    fun linkToASectionAloneWantsNoHeading() {
        val nav = TutorialNavigator(TutorialSection.Intro)
        nav.open("commands")
        assertEquals(TutorialSection.Commands, nav.section)
        nav.reportHeadingOffsets(mapOf("tips" to 90))
        assertNull(nav.jumpTarget)
    }

    @Test
    fun linkToAHeadingOnlyStaysOnTheShownSection() {
        val nav = TutorialNavigator(TutorialSection.Intro)
        nav.show(TutorialSection.Explainer)
        nav.reportHeadingOffsets(mapOf("tips" to 90))
        nav.open("#tips")
        assertEquals(TutorialSection.Explainer, nav.section)
        assertEquals(90, nav.jumpTarget)
    }

    @Test
    fun linkToNoSectionDoesNothing() {
        val nav = TutorialNavigator(TutorialSection.Intro)
        nav.reportHeadingOffsets(mapOf("tips" to 90))
        nav.open("nowhere#tips")
        assertEquals(TutorialSection.Intro, nav.section)
        assertNull(nav.jumpTarget)
    }
}
