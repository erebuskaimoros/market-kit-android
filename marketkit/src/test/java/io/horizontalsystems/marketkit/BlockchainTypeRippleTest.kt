package io.horizontalsystems.marketkit

import io.horizontalsystems.marketkit.models.BlockchainType
import io.horizontalsystems.marketkit.models.TokenQuery
import io.horizontalsystems.marketkit.models.TokenType
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class BlockchainTypeRippleTest {

    @Test
    fun rippleHasCanonicalIdentity() {
        assertEquals("ripple", BlockchainType.Ripple.uid)
        assertEquals("ripple", BlockchainType.Ripple.toString())
        assertSame(BlockchainType.Ripple, BlockchainType.fromUid("ripple"))
    }

    @Test
    fun rippleSerializationRoundTrips() {
        val encoded = Json.encodeToString<BlockchainType>(BlockchainType.Ripple)

        assertSame(
            BlockchainType.Ripple,
            Json.decodeFromString<BlockchainType>(encoded)
        )
    }

    @Test
    fun nativeRippleTokenQueryRoundTrips() {
        val query = TokenQuery(BlockchainType.Ripple, TokenType.Native)

        assertEquals("ripple|native", query.id)
        assertEquals(query, TokenQuery.fromId(query.id))
    }

    @Test
    fun initialCoinListContainsCanonicalRippleMetadata() {
        val initialCoinList = sequenceOf(
            File("marketkit/src/main/assets/initial_coins_list"),
            File("src/main/assets/initial_coins_list")
        ).firstOrNull(File::isFile)?.readText()
            ?: error("initial_coins_list not found")

        assertTrue(
            initialCoinList.contains(
                "INSERT INTO BlockchainEntity VALUES('ripple','XRP',null);"
            )
        )
        assertTrue(
            initialCoinList.contains(
                "INSERT INTO TokenEntity VALUES('ripple','ripple','native',6,'');"
            )
        )
        val rippleCoin = initialCoinList.lineSequence().firstOrNull {
            it.startsWith("INSERT INTO Coin VALUES('ripple','XRP (Ripple)','XRP',")
        }
        assertEquals("ripple", rippleCoin?.split("'")?.getOrNull(7))
    }
}
