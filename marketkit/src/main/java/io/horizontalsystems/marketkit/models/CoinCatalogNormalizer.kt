package io.horizontalsystems.marketkit.models

internal object CoinCatalogNormalizer {

    private const val RIPPLE_NATIVE_DECIMALS = 6

    fun normalize(tokenResponses: List<TokenResponse>): List<TokenResponse> =
        tokenResponses.map { response ->
            if (response.isNativeRippleToken()) {
                response.copy(
                    decimals = RIPPLE_NATIVE_DECIMALS,
                    address = null
                )
            } else {
                response
            }
        }

    fun normalize(tokenEntity: TokenEntity): TokenEntity =
        if (tokenEntity.isNativeRippleToken()) {
            tokenEntity.copy(
                decimals = RIPPLE_NATIVE_DECIMALS,
                reference = ""
            )
        } else {
            tokenEntity
        }

    private fun TokenResponse.isNativeRippleToken(): Boolean =
        coin_uid == BlockchainType.Ripple.uid &&
                blockchain_uid == BlockchainType.Ripple.uid &&
                type == TokenType.Native.values.type &&
                address.isNullOrBlank()

    private fun TokenEntity.isNativeRippleToken(): Boolean =
        coinUid == BlockchainType.Ripple.uid &&
                blockchainUid == BlockchainType.Ripple.uid &&
                type == TokenType.Native.values.type &&
                reference.isBlank()
}
