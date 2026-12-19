package com.fieldvisittracker

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VisitFormUiTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun addVisitFormRequiresShopNameAndCameraPhoto() {
        compose.onNodeWithText("Add visit").performClick()

        compose.onNodeWithText("SHOP NAME").assertIsDisplayed()
        compose.onNodeWithText("SHOP FRONT PHOTO · REQUIRED").assertIsDisplayed()
        compose.onNodeWithText("Capture shop-front photo").assertIsDisplayed()
        compose.onNodeWithText("Save visit").performClick()

        compose.onNodeWithText("Shop name is required").assertIsDisplayed()
        compose.onNodeWithText("A shop front photo is required").assertIsDisplayed()
    }

    @Test fun formOffersTheSupportedVisitOutcomes() {
        compose.onNodeWithText("Add visit").performClick()
        compose.onNodeWithText("Successful").performClick()
        compose.onNodeWithText("Customer Unavailable").assertIsDisplayed()
        compose.onNodeWithText("Follow-up Required").assertIsDisplayed()
        compose.onNodeWithText("Not Interested").assertIsDisplayed()
    }
}
