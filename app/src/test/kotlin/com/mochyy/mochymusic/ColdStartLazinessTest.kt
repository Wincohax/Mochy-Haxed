package com.mochyy.mochymusic

import androidx.media3.database.DatabaseProvider
import androidx.media3.datasource.cache.SimpleCache
import com.mochyy.mochymusic.importer.ServiceSyncEngine
import com.mochyy.mochymusic.lyrics.LyricsHelper
import com.mochyy.mochymusic.modules.ModuleRegistry
import com.mochyy.mochymusic.modules.SourceModules
import com.mochyy.mochymusic.playback.DownloadUtil
import com.mochyy.mochymusic.scrobble.Scrobbler
import com.mochyy.mochymusic.utils.SyncUtils
import com.music.lastfm.Audioscrobbler
import dagger.Lazy
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.ParameterizedType
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject

class ColdStartLazinessTest {

    @Test
    fun downloadUtilDefersHeavySingletonsAndFields() {
        val ctor = DownloadUtil::class.java.declaredConstructors.single {
            it.isAnnotationPresent(Inject::class.java)
        }
        val lazyTargets = ctor.genericParameterTypes
            .filterIsInstance<ParameterizedType>()
            .filter { it.rawType == Lazy::class.java }
            .map { it.actualTypeArguments.single() }
            .toSet()

        assertTrue(DatabaseProvider::class.java in lazyTargets)
        assertTrue(SimpleCache::class.java in lazyTargets)
        assertTrue(SourceModules::class.java in lazyTargets)
        assertTrue(LyricsHelper::class.java in lazyTargets)

        val fieldTypes = DownloadUtil::class.java.declaredFields.associate { it.name to it.type }
        assertEquals(kotlin.Lazy::class.java, fieldTypes["dataSourceFactory\$delegate"])
        assertEquals(kotlin.Lazy::class.java, fieldTypes["downloadNotificationHelper\$delegate"])
        assertEquals(kotlin.Lazy::class.java, fieldTypes["downloadManager\$delegate"])
    }

    @Test
    fun syncUtilsDefersHeavySingletons() {
        val ctor = SyncUtils::class.java.declaredConstructors.single {
            it.isAnnotationPresent(Inject::class.java)
        }
        val lazyTargets = ctor.genericParameterTypes
            .filterIsInstance<ParameterizedType>()
            .filter { it.rawType == Lazy::class.java }
            .map { it.actualTypeArguments.single() }
            .toSet()

        assertTrue(Scrobbler::class.java in lazyTargets)
        assertTrue(ServiceSyncEngine::class.java in lazyTargets)
        assertTrue(ModuleRegistry::class.java in lazyTargets)
    }

    @Test
    fun audioscrobblerProviderDoesNotBuildClientOnRegistration() {
        val previous = Audioscrobbler.httpClientProvider
        val calls = AtomicInteger(0)
        try {
            Audioscrobbler.httpClientProvider = {
                calls.incrementAndGet()
                OkHttpClient()
            }
            assertEquals(0, calls.get())
        } finally {
            Audioscrobbler.httpClientProvider = previous
        }
    }
}
