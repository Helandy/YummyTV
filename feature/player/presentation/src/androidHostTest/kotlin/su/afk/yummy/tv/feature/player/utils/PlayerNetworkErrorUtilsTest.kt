package su.afk.yummy.tv.feature.player.utils

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.ConnectException

class PlayerNetworkErrorUtilsTest {
    @Test
    fun `network throwable is a network failure`() {
        assertTrue(isNetworkResolveFailure(ConnectException("refused"), null))
    }

    @Test
    fun `stringified connect exception is a network failure`() {
        assertTrue(
            isNetworkResolveFailure(
                null,
                "ConnectException: Failed to connect to plapi.cdnvideohub.com/90.156.211.94:443",
            ),
        )
    }

    @Test
    fun `parser-prefixed timeout message is a network failure`() {
        assertTrue(
            isNetworkResolveFailure(
                null,
                "kp2: Connect timeout has expired [url=https://kodikplayer.com/season/1/abc/720p, c",
            ),
        )
        assertTrue(isNetworkResolveFailure(null, "Unable to resolve host \"kodikplayer.com\""))
    }

    @Test
    fun `http2 connection failure is a network failure`() {
        assertTrue(isNetworkResolveFailure(null, "IOException: Required SETTINGS preface not received"))
    }

    @Test
    fun `tls trust failures from device certificate stores are environment failures`() {
        assertTrue(
            isNetworkResolveFailure(
                null,
                "Unacceptable certificate: CN=AAA Certificate Services, O=Comodo CA Limited, L=Salford, ST=Greater Manchester, C=GB",
            ),
        )
        assertTrue(
            isNetworkResolveFailure(
                null,
                "java.security.cert.CertPathValidatorException: Trust anchor for certification path not found.",
            ),
        )
        assertTrue(
            isNetworkResolveFailure(
                null,
                "Alloha: session was not opened (SSLHandshakeException: java.security.cert.CertPathValidatorException: Trust anch)",
            ),
        )
        assertTrue(
            isNetworkResolveFailure(
                null,
                "Unable to parse TLS packet header",
            ),
        )
    }

    @Test
    fun `wrapped dns and network exceptions from extractors are network failures`() {
        assertTrue(
            isNetworkResolveFailure(
                null,
                "Alloha: session was not opened (UnknownHostException: alloha.yani.tv: запасной DNS недоступен, повтор позже)",
            ),
        )
        assertTrue(
            isNetworkResolveFailure(
                null,
                "Alloha: session was not opened (SocketTimeoutException: timeout)",
            ),
        )
        assertTrue(
            isNetworkResolveFailure(
                null,
                "Alloha: session was not opened (ConnectException: Failed to connect)",
            ),
        )
    }

    @Test
    fun `upstream 5xx and wrapped CDN errors are external failures`() {
        assertTrue(isNetworkResolveFailure(null, "Alloha: session was not opened (player page HTTP 502)"))
        assertTrue(isNetworkResolveFailure(null, "Alloha: session was not opened (bnsi HTTP 503)"))
        assertTrue(isNetworkResolveFailure(null, "Aniboom sources: HTTP 504"))
        assertTrue(isNetworkResolveFailure(null, "YummyPlayer: player page HTTP 522"))
        assertTrue(
            isNetworkResolveFailure(
                null,
                "YummyPlayer: failed to fetch DASH manifest from all CDN bases (HTTP 502)",
            ),
        )
        assertTrue(
            isNetworkResolveFailure(
                null,
                "YummyPlayer: failed to fetch DASH manifest from all CDN bases (SocketTimeoutException)",
            ),
        )
    }

    @Test
    fun `parsing failure and 4xx are not network failures`() {
        assertFalse(isNetworkResolveFailure(null, "missing anime_id"))
        assertFalse(isNetworkResolveFailure(null, "YummyPlayer: episode metadata HTTP 401"))
        assertFalse(
            isNetworkResolveFailure(null, "YummyPlayer: failed to fetch DASH manifest from all CDN bases (HTTP 403)"),
        )
        assertFalse(
            isNetworkResolveFailure(
                null,
                "YummyPlayer: failed to fetch DASH manifest from all CDN bases (invalid MPD)",
            ),
        )
        assertFalse(isNetworkResolveFailure(IllegalStateException("boom"), null))
    }
}
