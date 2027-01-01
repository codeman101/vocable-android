package com.willowtree.vocable.tests

import android.util.Log
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import com.willowtree.vocable.MainActivity
import com.willowtree.vocable.utility.VocableKoinTestRule
import com.willowtree.vocable.data.repository.RoomPresetPhrasesRepository
import kotlinx.coroutines.runBlocking
import org.junit.rules.ExternalResource
import org.koin.core.context.GlobalContext
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Codex-assisted external diagnostic for #389. Uses the project's Room in-memory test module.
@RunWith(AndroidJUnit4::class)
class Tablet389Test {
    @get:Rule(order = 0) val koinRule = VocableKoinTestRule()
    // Direct MainActivity launch skips SplashViewModel. Run the same seed before launch.
    @get:Rule(order = 1) val presets: ExternalResource = object : ExternalResource() {
        override fun before() {
            runBlocking { GlobalContext.get().get<RoomPresetPhrasesRepository>().populateDatabase() }
        }
    }
    @get:Rule(order = 2) val ui = createAndroidComposeRule<MainActivity>()
    @get:Rule val camera = GrantPermissionRule.grant(android.Manifest.permission.CAMERA)

    private fun labels(): List<String> =
        ui.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text))
            .fetchSemanticsNodes().flatMap { node -> node.config[SemanticsProperties.Text].map { it.text } }

    private fun record(stage: String) {
        Log.i("Tablet389", "$stage ${labels()}")
    }

    @Test fun returnsToGeneralWithNewPhrase() {
        val width = ui.activity.resources.configuration.smallestScreenWidthDp
        Log.i("Tablet389", "smallest screen width = ${width}dp")
        check(width >= 600)
        try {
            ui.waitUntil(20000) { "General" in labels() }
            ui.onNodeWithText("General").performClick()
            ui.waitUntil(15000) { "Please" in labels() }
            record("before")
            if ("Add Phrase" !in labels()) ui.onRoot().performTouchInput { swipeLeft() }
            ui.onNodeWithText("Add Phrase").assertIsDisplayed().performClick()
            ui.waitUntil(10000) { "Z" in labels() }
            "ZEBRA".forEach { ui.onNodeWithText(it.toString()).performClick() }
            record("keyboard")
            ui.onNodeWithContentDescription("Add Phrase").performClick()
            ui.waitUntil(15000) { "General" in labels() && labels().any { it.startsWith("Page ") } }
            record("return")
            ui.waitUntil(15000) { labels().any { it.equals("Zebra", ignoreCase = true) || it.startsWith("Page 1 of 2") || it == "Please turn the lights on" } }
            record("settled")
            val after = labels().toMutableSet()
            if ("Page 1 of 1" !in after) {
                ui.onRoot().performTouchInput { swipeLeft() }
                record("adjacent")
                after.addAll(labels())
            }
            check("Please" in after && "Thank you" in after && "Please turn the lights on" !in after)
            check(after.any { it.equals("Zebra", ignoreCase = true) })
        } finally {
            record("last")
        }
    }
}
