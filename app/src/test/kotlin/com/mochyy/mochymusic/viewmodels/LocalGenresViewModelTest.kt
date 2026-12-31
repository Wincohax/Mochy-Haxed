package com.mochyy.mochymusic.viewmodels

import com.mochyy.mochymusic.db.entities.ArtistEntity
import com.mochyy.mochymusic.db.entities.Song
import com.mochyy.mochymusic.db.entities.SongEntity
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger

class LocalGenresViewModelTest {
    private fun song(id: String, artist: String, genre: String? = null): Song = Song(
        song = SongEntity(id = id, title = "Track $id", genre = genre),
        unorderedArtists = listOf(ArtistEntity(id = "artist_$artist", name = artist)),
    )

    @Test
    fun firstEmissionSharesSongsQueryAndLooksUpMissingArtistsOnce() = runBlocking {
        val initialSongs = listOf(
            song(id = "s1", artist = "Tagged Artist", genre = "Rock"),
            song(id = "s2", artist = "Known Artist"),
            song(id = "s3", artist = "Unknown B"),
            song(id = "s4", artist = "Unknown B"),
            song(id = "s5", artist = "Unknown A"),
        )
        val songsSource = MutableStateFlow(initialSongs)
        val knownSource = MutableStateFlow<Map<String, String>?>(null)
        val subscriptions = AtomicInteger(0)
        val lookedUp = CopyOnWriteArrayList<List<String>>()
        val firstLookup = CompletableDeferred<List<String>>()
        val vmScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

        try {
            val genres = localGenresFlow(
                songsFlow = songsSource.onStart { subscriptions.incrementAndGet() },
                knownGenresFlow = knownSource,
                scope = vmScope,
                lookUp = { missing ->
                    lookedUp += missing
                    firstLookup.complete(missing)
                },
                started = SharingStarted.WhileSubscribed(0),
            )

            assertEquals(0, subscriptions.get())

            val activeCollector = launch(start = CoroutineStart.UNDISPATCHED) { genres.collect {} }
            knownSource.value = mapOf("known artist" to "Jazz")

            val initial = withTimeout(5_000) { genres.filterNotNull().first() }
            assertEquals(1, subscriptions.get())
            assertEquals(listOf("Jazz", "Rock"), initial.map { it.name })
            assertEquals(listOf("unknown b", "unknown a"), withTimeout(5_000) { firstLookup.await() })

            knownSource.value = mapOf("known artist" to "Jazz", "unknown b" to "Indie")
            val afterLookup = withTimeout(5_000) {
                genres.first { list -> list != null && list.any { it.name == "Indie" } }!!
            }
            assertEquals(listOf("Indie", "Jazz", "Rock"), afterLookup.map { it.name })

            songsSource.value = initialSongs + song(id = "s6", artist = "Unknown C", genre = "Pop")
            val afterDbUpdate = withTimeout(5_000) {
                genres.first { list -> list != null && list.any { it.name == "Pop" } }!!
            }
            assertEquals(listOf("Indie", "Jazz", "Pop", "Rock"), afterDbUpdate.map { it.name })
            assertEquals(1, subscriptions.get())

            activeCollector.cancelAndJoin()
            songsSource.value = songsSource.value + song(id = "s7", artist = "Unknown D", genre = "Metal")
            val afterResubscribe = withTimeout(5_000) {
                genres.first { list -> list != null && list.any { it.name == "Metal" } }!!
            }
            assertEquals(listOf("Indie", "Jazz", "Metal", "Pop", "Rock"), afterResubscribe.map { it.name })
            assertEquals(1, lookedUp.size)
        } finally {
            vmScope.cancel()
        }
    }
}
