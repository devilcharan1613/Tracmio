package com.tracmio.app.data.repository

import org.json.JSONObject
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupEntityValidationTest {
    @Test
    fun everyRestorableSectionRequiresAnRecognizedEntityField() {
        val identityFields = mapOf(
            "accounts" to "name",
            "transactions" to "amount",
            "budgets" to "category",
            "goals" to "title",
            "loans" to "name",
            "persons" to "name",
            "categories" to "name",
            "customTrackers" to "title",
            "goalContributions" to "amount",
            "loanPayments" to "amount",
            "trackerFolders" to "folderName",
            "trackerEntries" to "trackerId",
            "subscriptions" to "name",
            "academicEvents" to "title",
            "reminders" to "title",
            "khataEntries" to "shopOrFriend",
            "wishlistCooldowns" to "itemName",
            "cashbackRewards" to "sourceApp",
            "pricePerUseItems" to "itemName"
        )

        identityFields.forEach { (section, identityField) ->
            assertTrue(
                "$section should accept a populated recognized entity",
                hasValidRestorableBackupEntities(
                    JSONObject().put(section, org.json.JSONArray().put(JSONObject().put(identityField, "valid")))
                )
            )
            assertFalse(
                "$section must reject an empty entity",
                hasValidRestorableBackupEntities(
                    JSONObject().put(section, org.json.JSONArray().put(JSONObject()))
                )
            )
            assertFalse(
                "$section must reject an unknown-only entity",
                hasValidRestorableBackupEntities(
                    JSONObject().put(section, org.json.JSONArray().put(JSONObject().put("unknownField", "value")))
                )
            )
        }
    }

    @Test
    fun numericZeroRemainsAValidIdentityValueForFinancialEntities() {
        listOf(
            "transactions" to "amountPaise",
            "budgets" to "limitPaise",
            "goals" to "targetPaise",
            "loans" to "principalPaise",
            "goalContributions" to "amountPaise",
            "loanPayments" to "amountPaise"
        ).forEach { (section, field) ->
            assertTrue(
                "$section must preserve valid zero-valued records",
                hasValidRestorableBackupEntities(
                    JSONObject().put(section, org.json.JSONArray().put(JSONObject().put(field, 0L)))
                )
            )
        }
    }

    @Test
    fun metadataOnlyAndEmptySectionPayloadsAreRejected() {
        assertFalse(hasValidRestorableBackupEntities(JSONObject().put("app", "Tracmio")))
        assertFalse(
            hasValidRestorableBackupEntities(
                JSONObject().put("accounts", org.json.JSONArray())
            )
        )
    }
}
