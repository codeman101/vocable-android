package com.willowtree.vocable.tests

import android.util.Log
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import com.willowtree.vocable.MainActivity
import com.willowtree.vocable.utility.VocableKoinTestRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Codex-assisted external diagnostic for #389. Uses the project's Room in-memory test module.
@RunWith(AndroidJUnit4::class)
class Tablet389Test {
    @get:Rule(order = 0) val koinRule = VocableKoinTestRule()
    @get:Rule(order = 1) val ui = createAndroidComposeRule<MainActivity>()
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
            "ZEBRA".forEach { ui.onNodeWithText(it.toString()).performClick() }
            record("keyboard")
            ui.onNodeWithContentDescription("Add Phrase").performClick()
            ui.waitUntil(15000) { "General" in labels() && labels().any { it.startsWith("Page ") } }
            record("return")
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
