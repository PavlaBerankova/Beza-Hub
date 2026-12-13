package com.berpod.app.data.remote

import okhttp3.Interceptor
import okhttp3.MediaType
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import okio.Buffer
import okio.BufferedSource
import okio.ForwardingSource
import okio.buffer
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * How the app introduces itself. Some hosts (Buzzsprout, for one) answer the default "okhttp/x.y" with 403 for
 * covers and audio alike, so every request the app makes says who it really is.
 */
const val HTTP_USER_AGENT = "BEZA Hub (Android RSS reader)"

/** An OkHttp client that sends [HTTP_USER_AGENT] with every request, for covers (Coil) and episode downloads. */
fun appHttpClient(readTimeoutSeconds: Long = 30): OkHttpClient =
    OkHttpClient.Builder()
        .readTimeout(readTimeoutSeconds, TimeUnit.SECONDS)
        .addInterceptor(Interceptor { chain ->
            chain.proceed(chain.request().newBuilder().header("User-Agent", HTTP_USER_AGENT).build())
        })
        .build()

/** The most a cover or thumbnail may weigh; real ones are well under 1 MB. */
private const val MAX_IMAGE_BYTES = 10L * 1024 * 1024

/**
 * The client for covers and thumbnails (Coil). Their addresses come from feeds, so a response may be endless or
 * crawl in byte by byte: each one gets a total time limit and is cut off once it passes [MAX_IMAGE_BYTES].
 */
fun imageHttpClient(): OkHttpClient =
    appHttpClient().newBuilder()
        .callTimeout(60, TimeUnit.SECONDS)
        .addNetworkInterceptor(Interceptor { chain ->
            val response = chain.proceed(chain.request())
            if (response.body.contentLength() > MAX_IMAGE_BYTES) {
                response.close()
                throw IOException("Obrázek je příliš velký")
            }
            response.newBuilder().body(SizeLimitedBody(response.body, MAX_IMAGE_BYTES)).build()
        })
        .build()

/** [delegate], but reading fails once more than [limit] bytes came, whatever the server said about the length. */
private class SizeLimitedBody(private val delegate: ResponseBody, private val limit: Long) : ResponseBody() {
    private val limited: BufferedSource by lazy {
        object : ForwardingSource(delegate.source()) {
            private var total = 0L
            override fun read(sink: Buffer, byteCount: Long): Long {
                val read = super.read(sink, byteCount)
                if (read > 0) {
                    total += read
                    if (total > limit) throw IOException("Obrázek je příliš velký")
                }
                return read
            }
        }.buffer()
    }

    override fun contentType(): MediaType? = delegate.contentType()
    override fun contentLength(): Long = delegate.contentLength()
    override fun source(): BufferedSource = limited
    override fun close() = delegate.close()
}
