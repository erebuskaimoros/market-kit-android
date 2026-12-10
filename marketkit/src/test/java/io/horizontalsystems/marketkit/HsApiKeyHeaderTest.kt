package io.horizontalsystems.marketkit

import io.horizontalsystems.marketkit.providers.HsNftProvider
import io.horizontalsystems.marketkit.providers.HsProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.InetAddress
import java.net.ServerSocket
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class HsApiKeyHeaderTest {

    private fun withSingleRequestServer(
        responseBody: String,
        block: suspend (baseUrl: String) -> Unit,
    ): Map<String, String> {
        val headers = mutableMapOf<String, String>()
        val server = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))
        val executor = Executors.newSingleThreadExecutor()
        val future = executor.submit {
            server.accept().use { socket ->
                val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
                reader.readLine() // request line
                while (true) {
                    val line = reader.readLine() ?: break
                    if (line.isEmpty()) break
                    val idx = line.indexOf(':')
                    if (idx > 0) {
                        headers[line.substring(0, idx).trim().lowercase()] = line.substring(idx + 1).trim()
                    }
                }
                val bodyBytes = responseBody.toByteArray(Charsets.UTF_8)
                val response = buildString {
                    append("HTTP/1.1 200 OK\r\n")
                    append("Content-Type: application/json\r\n")
                    append("Content-Length: ${bodyBytes.size}\r\n")
                    append("Connection: close\r\n\r\n")
                }.toByteArray(Charsets.US_ASCII) + bodyBytes
                socket.getOutputStream().write(response)
                socket.getOutputStream().flush()
            }
        }
        try {
            runBlocking {
                block("http://127.0.0.1:${server.localPort}")
            }
            future.get(5, TimeUnit.SECONDS)
        } finally {
            server.close()
            executor.shutdownNow()
        }
        return headers
    }

    @Test
    fun hsProviderSendsXApiKeyHeaderInsteadOfApikey() {
        val headers = withSingleRequestServer("""{"coins":1,"blockchains":1,"tokens":1}""") { baseUrl ->
            val provider = HsProvider(baseUrl, "test-hs-key")
            val status = provider.statusSingle()
            assertEquals(1L, status.coins)
        }

        assertEquals("test-hs-key", headers["x-api-key"])
        assertNull(headers["apikey"])
    }

    @Test
    fun hsNftProviderSendsXApiKeyHeaderInsteadOfApikey() {
        val headers = withSingleRequestServer("[]") { baseUrl ->
            val provider = HsNftProvider(baseUrl, "test-nft-key")
            val collections = provider.topCollections()
            assertEquals(emptyList<Any>(), collections)
        }

        assertEquals("test-nft-key", headers["x-api-key"])
        assertNull(headers["apikey"])
    }
}
