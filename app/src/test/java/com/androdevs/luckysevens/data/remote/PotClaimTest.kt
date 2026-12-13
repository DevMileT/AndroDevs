package com.androdevs.luckysevens.data.remote

/**
 *Project: Lucky Sevens
 *Created by: Milena
 *On: 13/12/2026 at 21:0
 *Year: 2026
 */
import com.androdevs.luckysevens.domain.PotConstants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PotClaimTest {

    @Test
    fun belowMinimum_cannotClaim() {
        assertNull(potAfterClaim(PotConstants.MIN_CLAIM - 10, "u1", "Ana"))
    }

    @Test
    fun atMinimum_resetsToBaseAndRecordsTheClaim() {
        val written = potAfterClaim(PotConstants.MIN_CLAIM, "u1", "Ana")

        assertEquals(PotConstants.BASE, written?.get("amount"))
        // Exactamente tres campos: las reglas rechazan cualquier otro.
        assertEquals(
            mapOf("uid" to "u1", "name" to "Ana", "amount" to PotConstants.MIN_CLAIM),
            written?.get("lastClaim")
        )
    }

    @Test
    fun claimedAmountIsThePreviousAmount() {
        val written = potAfterClaim(340, "u1", "Ana")

        val lastClaim = written?.get("lastClaim") as Map<*, *>
        assertEquals(340, lastClaim["amount"])
    }

    @Test
    fun longName_isCutToTwentyCharacters() {
        val written = potAfterClaim(200, "u1", "A".repeat(30))

        val lastClaim = written?.get("lastClaim") as Map<*, *>
        assertEquals("A".repeat(20), lastClaim["name"])
    }
}