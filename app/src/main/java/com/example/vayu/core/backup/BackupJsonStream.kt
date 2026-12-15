package com.example.vayu.core.backup

import android.util.JsonReader
import android.util.JsonToken
import android.util.JsonWriter
import java.io.Closeable

enum class StreamingJsonToken {
    BEGIN_ARRAY,
    END_ARRAY,
    BEGIN_OBJECT,
    END_OBJECT,
    NAME,
    STRING,
    NUMBER,
    BOOLEAN,
    NULL,
    END_DOCUMENT,
}

interface StreamingJsonWriter : Closeable {
    fun beginObject(): StreamingJsonWriter
    fun endObject(): StreamingJsonWriter
    fun beginArray(): StreamingJsonWriter
    fun endArray(): StreamingJsonWriter
    fun name(name: String): StreamingJsonWriter
    fun value(value: String?): StreamingJsonWriter
    fun value(value: Boolean): StreamingJsonWriter
    fun value(value: Long): StreamingJsonWriter
    fun value(value: Double): StreamingJsonWriter
    fun nullValue(): StreamingJsonWriter
    fun flush()
}

interface StreamingJsonReader : Closeable {
    fun beginObject()
    fun endObject()
    fun beginArray()
    fun endArray()
    fun hasNext(): Boolean
    fun peek(): StreamingJsonToken
    fun nextName(): String
    fun nextString(): String
    fun nextBoolean(): Boolean
    fun nextLong(): Long
    fun nextInt(): Int
    fun nextDouble(): Double
    fun nextNumberAsString(): String
    fun nextNull()
    fun skipValue()
}

class AndroidJsonStreamWriter(
    private val delegate: JsonWriter,
) : StreamingJsonWriter {
    init {
        delegate.setIndent("  ")
    }

    override fun beginObject(): StreamingJsonWriter = apply { delegate.beginObject() }
    override fun endObject(): StreamingJsonWriter = apply { delegate.endObject() }
    override fun beginArray(): StreamingJsonWriter = apply { delegate.beginArray() }
    override fun endArray(): StreamingJsonWriter = apply { delegate.endArray() }
    override fun name(name: String): StreamingJsonWriter = apply { delegate.name(name) }
    override fun value(value: String?): StreamingJsonWriter = apply { delegate.value(value) }
    override fun value(value: Boolean): StreamingJsonWriter = apply { delegate.value(value) }
    override fun value(value: Long): StreamingJsonWriter = apply { delegate.value(value) }
    override fun value(value: Double): StreamingJsonWriter = apply { delegate.value(value) }
    override fun nullValue(): StreamingJsonWriter = apply { delegate.nullValue() }
    override fun flush() = delegate.flush()
    override fun close() = delegate.close()
}

class AndroidJsonStreamReader(
    private val delegate: JsonReader,
) : StreamingJsonReader {
    override fun beginObject() = delegate.beginObject()
    override fun endObject() = delegate.endObject()
    override fun beginArray() = delegate.beginArray()
    override fun endArray() = delegate.endArray()
    override fun hasNext(): Boolean = delegate.hasNext()

    override fun peek(): StreamingJsonToken = when (delegate.peek()) {
        JsonToken.BEGIN_ARRAY -> StreamingJsonToken.BEGIN_ARRAY
        JsonToken.END_ARRAY -> StreamingJsonToken.END_ARRAY
        JsonToken.BEGIN_OBJECT -> StreamingJsonToken.BEGIN_OBJECT
        JsonToken.END_OBJECT -> StreamingJsonToken.END_OBJECT
        JsonToken.NAME -> StreamingJsonToken.NAME
        JsonToken.STRING -> StreamingJsonToken.STRING
        JsonToken.NUMBER -> StreamingJsonToken.NUMBER
        JsonToken.BOOLEAN -> StreamingJsonToken.BOOLEAN
        JsonToken.NULL -> StreamingJsonToken.NULL
        JsonToken.END_DOCUMENT -> StreamingJsonToken.END_DOCUMENT
    }

    override fun nextName(): String = delegate.nextName()
    override fun nextString(): String = delegate.nextString()
    override fun nextBoolean(): Boolean = delegate.nextBoolean()
    override fun nextLong(): Long = delegate.nextLong()
    override fun nextInt(): Int = delegate.nextInt()
    override fun nextDouble(): Double = delegate.nextDouble()
    override fun nextNumberAsString(): String = delegate.nextString()
    override fun nextNull() = delegate.nextNull()
    override fun skipValue() = delegate.skipValue()
    override fun close() = delegate.close()
}
