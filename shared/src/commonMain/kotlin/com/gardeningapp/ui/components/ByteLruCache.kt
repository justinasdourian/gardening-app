package com.gardeningapp.ui.components

/** Keeps up to [maxBytes] of values, as [sizeOf] counts them, and drops the least recently used first. */
internal class ByteLruCache<K : Any, V : Any>(private val maxBytes: Int, private val sizeOf: (V) -> Int) {
    private val lock = Lock()

    // In order of last use, as each use moves its entry to the end.
    private val entries = LinkedHashMap<K, V>()
    private var bytes = 0

    operator fun get(key: K): V? = lock.withLock {
        entries.remove(key)?.also { entries[key] = it }
    }

    fun put(key: K, value: V) {
        lock.withLock {
            entries.remove(key)?.let { bytes -= sizeOf(it) }
            entries[key] = value
            bytes += sizeOf(value)
            val oldest = entries.iterator()
            while (bytes > maxBytes && oldest.hasNext()) {
                bytes -= sizeOf(oldest.next().value)
                oldest.remove()
            }
        }
    }
}
