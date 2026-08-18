package io.horizontalsystems.marketkit

import com.google.gson.Gson
import io.horizontalsystems.marketkit.models.BlockchainEntity
import io.horizontalsystems.marketkit.models.BlockchainType
import io.horizontalsystems.marketkit.models.Coin
import io.horizontalsystems.marketkit.models.CoinCatalogNormalizer
import io.horizontalsystems.marketkit.models.TokenEntity
import io.horizontalsystems.marketkit.models.TokenResponse
import io.horizontalsystems.marketkit.models.TokenType
import io.horizontalsystems.marketkit.storage.CoinDao
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class CoinCatalogNormalizerTest {

    @Test
    fun nativeRippleDecimalsSurviveRemoteCatalogJsonSync() {
        val response = Gson().fromJson(
            """
                {
                  "coin_uid": "ripple",
                  "blockchain_uid": "ripple",
                  "type": "native",
                  "decimals": null,
                  "address": null
                }
            """.trimIndent(),
            TokenResponse::class.java
        )

        val normalized = CoinCatalogNormalizer.normalize(listOf(response)).single()

        assertEquals(6, normalized.decimals)
    }

    @Test
    fun normalizationIsIdempotent() {
        val response = TokenResponse(
            coin_uid = "ripple",
            blockchain_uid = "ripple",
            type = "native",
            decimals = 18,
            address = null
        )

        val normalizedOnce = CoinCatalogNormalizer.normalize(listOf(response))
        val normalizedTwice = CoinCatalogNormalizer.normalize(normalizedOnce)

        assertEquals(normalizedOnce, normalizedTwice)
        assertEquals(6, normalizedTwice.single().decimals)
    }

    @Test
    fun normalizationDoesNotRewriteOtherTokenMetadata() {
        val differentCoin = TokenResponse(
            coin_uid = "not-ripple",
            blockchain_uid = "ripple",
            type = "native",
            decimals = null,
            address = null
        )
        val differentBlockchain = TokenResponse(
            coin_uid = "ripple",
            blockchain_uid = "xrp",
            type = "native",
            decimals = null,
            address = null
        )
        val differentType = TokenResponse(
            coin_uid = "ripple",
            blockchain_uid = "ripple",
            type = "xrp",
            decimals = null,
            address = null
        )
        val issuedRippleToken = TokenResponse(
            coin_uid = "ripple",
            blockchain_uid = "ripple",
            type = "xrp",
            decimals = null,
            address = "USD.rIssuer"
        )
        val nativeTokenWithReference = TokenResponse(
            coin_uid = "ripple",
            blockchain_uid = "ripple",
            type = "native",
            decimals = null,
            address = "rIssuer"
        )
        val catalog = listOf(
            differentCoin,
            differentBlockchain,
            differentType,
            issuedRippleToken,
            nativeTokenWithReference
        )

        assertEquals(catalog, CoinCatalogNormalizer.normalize(catalog))
    }

    @Test
    fun normalizationCanonicalizesBlankNativeRippleAddress() {
        val response = TokenResponse(
            coin_uid = "ripple",
            blockchain_uid = "ripple",
            type = "native",
            decimals = null,
            address = " \t"
        )

        val normalized = CoinCatalogNormalizer.normalize(listOf(response)).single()

        assertEquals(6, normalized.decimals)
        assertNull(normalized.address)
    }

    @Test
    fun legacyNullDecimalRowStillBuildsCanonicalNativeRippleToken() {
        val legacyEntity = TokenEntity(
            coinUid = "ripple",
            blockchainUid = "ripple",
            type = "native",
            decimals = null,
            reference = ""
        )
        val wrapper = CoinDao.TokenEntityWrapper(
            tokenEntity = legacyEntity,
            blockchainEntity = BlockchainEntity("ripple", "XRP", null)
        )

        val token = wrapper.token(Coin("ripple", "XRP (Ripple)", "XRP"))

        assertSame(BlockchainType.Ripple, token.blockchainType)
        assertSame(TokenType.Native, token.type)
        assertEquals(6, token.decimals)
    }
}
