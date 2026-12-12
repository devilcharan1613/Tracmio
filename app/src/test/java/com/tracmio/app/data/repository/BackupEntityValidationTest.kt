package com.tracmio.app.data.repository

import org.json.JSONObject
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupEntityValidationTest {
    @Test
    fun paiseValuesMustBeExactSignedLongNumbers() {
        assertTrue(isExactBackupLong(12_345L))
        assertTrue(isExactBackupLong(12_345.0))
        assertFalse(isExactBackupLong(12_345.5))
        assertFalse(isExactBackupLong(9.223372036854776E18))
        assertFalse(isExactBackupLong(Double.NaN))
        assertFalse(isExactBackupLong("12345"))
    }

    @Test
    fun malformedPaiseFieldsRejectTheWholeBackupEntity() {
        val malformed = listOf(
            JSONObject().put("accounts", org.json.JSONArray().put(JSONObject().put("name", "Bank").put("balancePaise", 123.5))),
            JSONObject().put("transactions", org.json.JSONArray().put(JSONObject().put("amount", 12.0).put("amountPaise", 1.2))),
            JSONObject().put("loans", org.json.JSONArray().put(JSONObject().put("name", "Loan").put("principalPaise", 9.223372036854776E18)))
        )
        malformed.forEach { assertFalse(hasValidRestorableBackupEntities(it)) }
    }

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
