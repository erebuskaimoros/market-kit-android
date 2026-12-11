package io.horizontalsystems.marketkit

import io.horizontalsystems.marketkit.models.BlockchainType
import io.horizontalsystems.marketkit.models.TokenEntity
import io.horizontalsystems.marketkit.models.TokenQuery
import io.horizontalsystems.marketkit.models.TokenType
import io.horizontalsystems.marketkit.syncers.CoinSyncer
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class BlockchainTypeCosmosTest {

    @Test
    fun cosmosHasCanonicalIdentity() {
        assertEquals("cosmos", BlockchainType.Cosmos.uid)
        assertEquals("cosmos", BlockchainType.Cosmos.toString())
        assertSame(BlockchainType.Cosmos, BlockchainType.fromUid("cosmos"))
    }

    @Test
    fun cosmosSerializationRoundTrips() {
        val encoded = Json.encodeToString<BlockchainType>(BlockchainType.Cosmos)

        assertSame(
            BlockchainType.Cosmos,
            Json.decodeFromString<BlockchainType>(encoded)
        )
    }

    @Test
    fun nativeCosmosTokenQueryRoundTrips() {
        val query = TokenQuery(BlockchainType.Cosmos, TokenType.Native)

        assertEquals("cosmos|native", query.id)
        assertEquals(query, TokenQuery.fromId(query.id))
    }

    @Test
    fun initialCoinListContainsCanonicalCosmosMetadata() {
        val initialCoinList = sequenceOf(
            File("marketkit/src/main/assets/initial_coins_list"),
            File("src/main/assets/initial_coins_list")
        ).firstOrNull(File::isFile)?.readText()
            ?: error("initial_coins_list not found")

        assertTrue(
            initialCoinList.contains(
                "INSERT INTO BlockchainEntity VALUES('cosmos','Cosmos',null);"
            )
        )
        assertTrue(
            initialCoinList.contains(
                "INSERT INTO TokenEntity VALUES('cosmos','cosmos','native',6,'');"
            )
        )
        val cosmosCoin = initialCoinList.lineSequence().firstOrNull {
            it.startsWith("INSERT INTO Coin VALUES('cosmos','Cosmos','ATOM',")
        }
        assertEquals("cosmos", cosmosCoin?.split("'")?.getOrNull(7))
    }

    @Test
    fun normalizeCosmosFillsMissingDecimalsAndPreservesOtherTokens() {
        val backend = listOf(
            TokenEntity("cosmos", "cosmos", "native", null, ""),
            TokenEntity("celestia", "cosmos", "cosmos", null, "ibc/123"),
        )
        val normalized = CoinSyncer.normalizeCosmos(backend)
        assertEquals(
            listOf(
                TokenEntity("cosmos", "cosmos", "native", 6, ""),
                TokenEntity("celestia", "cosmos", "cosmos", null, "ibc/123"),
            ),
            normalized
        )
        assertEquals(normalized, CoinSyncer.normalizeCosmos(normalized))
    }

    @Test
    fun normalizeCosmosInsertsNativeRowWhenMissing() {
        val normalized = CoinSyncer.normalizeCosmos(emptyList())
        assertEquals(
            listOf(TokenEntity("cosmos", "cosmos", "native", 6, "")),
            normalized
        )
    }
}
