package es.adaptaula.nucleo

import com.sun.net.httpserver.HttpServer
import java.io.File
import java.io.IOException
import java.net.InetSocketAddress
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class TransferTest {
    private val data = Random(7).nextBytes(3_000_000)
    private val file = File.createTempFile("descarga", ".part").apply { delete() }
    private val ranges = mutableListOf<String?>()
    private var cut = false
    private var ignoresRange = false
    private val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
        createContext("/modelo") { exchange ->
            val range = exchange.requestHeaders.getFirst("Range")
            ranges += range
            val from = if (ignoresRange) 0 else range?.removePrefix("bytes=")?.removeSuffix("-")?.toInt() ?: 0
            exchange.sendResponseHeaders(if (from > 0) 206 else 200, (data.size - from).toLong())
            val end = if (cut) from + 1_000_000 else data.size
            runCatching {
                exchange.responseBody.write(data, from, end - from)
                exchange.responseBody.flush()
            }
            exchange.close()
        }
        createContext("/nada") { it.sendResponseHeaders(404, -1); it.close() }
        start()
    }
    private val address = "http://127.0.0.1:${server.address.port}"

    @AfterTest fun tearDown() {
        server.stop(0)
        file.delete()
    }

    private fun fetch(path: String = "/modelo", isActive: () -> Boolean = { true }) = Transfer.fetch(address + path, file, data.size.toLong(), isActive)

    @Test fun downloadsEverything() {
        fetch()
        assertContentEquals(data, file.readBytes())
    }

    @Test fun continuesAfterACut() {
        cut = true
        assertFailsWith<IOException> { fetch() }
        val have = file.length()
        assertEquals(1_000_000, have)
        cut = false
        fetch()
        assertEquals(listOf(null, "bytes=$have-"), ranges)
        assertContentEquals(data, file.readBytes())
        fetch()
        assertEquals(2, ranges.size)
    }

    @Test fun startsAgainWhenTheServerCannotContinue() {
        file.writeBytes(Random(1).nextBytes(500))
        ignoresRange = true
        fetch()
        assertContentEquals(data, file.readBytes())
    }

    @Test fun stopsWhenAsked() {
        var reads = 0
        assertFailsWith<IOException> { fetch { ++reads < 3 } }
        assert(file.length() < data.size)
    }

    @Test fun doesNotInsistOnAMissingFile() {
        assertFailsWith<Transfer.NotFound> { fetch("/nada") }
    }
}
