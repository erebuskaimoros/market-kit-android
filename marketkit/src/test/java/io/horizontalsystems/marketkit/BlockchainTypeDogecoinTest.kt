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

class BlockchainTypeDogecoinTest {

    @Test
    fun dogecoinHasCanonicalIdentity() {
        assertEquals("dogecoin", BlockchainType.Dogecoin.uid)
        assertEquals("dogecoin", BlockchainType.Dogecoin.toString())
        assertSame(BlockchainType.Dogecoin, BlockchainType.fromUid("dogecoin"))
    }

    @Test
    fun dogecoinSerializationRoundTrips() {
        val encoded = Json.encodeToString<BlockchainType>(BlockchainType.Dogecoin)

        assertSame(
            BlockchainType.Dogecoin,
            Json.decodeFromString<BlockchainType>(encoded)
        )
    }

    @Test
    fun nativeDogecoinTokenQueryRoundTrips() {
        val query = TokenQuery(BlockchainType.Dogecoin, TokenType.Native)

        assertEquals("dogecoin|native", query.id)
        assertEquals(query, TokenQuery.fromId(query.id))
    }

    @Test
    fun initialCoinListContainsCanonicalDogecoinMetadata() {
        val initialCoinList = sequenceOf(
            File("marketkit/src/main/assets/initial_coins_list"),
            File("src/main/assets/initial_coins_list")
        ).firstOrNull(File::isFile)?.readText()
            ?: error("initial_coins_list not found")

        assertTrue(
            initialCoinList.contains(
                "INSERT INTO BlockchainEntity VALUES('dogecoin','Dogecoin',null);"
            )
        )
        assertTrue(
            initialCoinList.contains(
                "INSERT INTO TokenEntity VALUES('dogecoin','dogecoin','native',8,'');"
            )
        )
        val dogecoinCoin = initialCoinList.lineSequence().firstOrNull {
            it.startsWith("INSERT INTO Coin VALUES('dogecoin','Dogecoin','DOGE',")
        }
        assertEquals("dogecoin", dogecoinCoin?.split("'")?.getOrNull(7))
    }
}
