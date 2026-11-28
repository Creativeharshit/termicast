package com.termicast.app

import android.content.Context
import com.termicast.app.ai.TermiAi
import com.termicast.app.cast.DlnaController
import com.termicast.app.cast.NetworkProtocolController
import com.termicast.app.cast.DlnaDiscovery
import com.termicast.app.cast.LocalCastServer
import com.termicast.app.data.BookmarksRepository
import com.termicast.app.data.FavoritesRepository
import com.termicast.app.data.MediaRepository
import com.termicast.app.data.QueueRepository
import com.termicast.app.data.SettingsRepository
import com.termicast.app.data.termiDataStore
import com.termicast.app.player.PlayerManager

object AppGraph {
    lateinit var appContext: Context
    lateinit var settings: SettingsRepository
    lateinit var media: MediaRepository
    lateinit var queue: QueueRepository
    lateinit var favorites: FavoritesRepository
    lateinit var bookmarks: BookmarksRepository
    lateinit var player: PlayerManager
    lateinit var castServer: LocalCastServer
    lateinit var dlna: DlnaDiscovery
    lateinit var dlnaController: DlnaController
    lateinit var networkProtocols: NetworkProtocolController
    lateinit var ai: TermiAi

    fun init(context: Context) {
        if (this::appContext.isInitialized) return
        appContext = context.applicationContext
        val dataStore = appContext.termiDataStore
        settings = SettingsRepository(dataStore)
        media = MediaRepository(appContext)
        queue = QueueRepository(dataStore)
        favorites = FavoritesRepository(dataStore)
        bookmarks = BookmarksRepository(dataStore)
        player = PlayerManager().also { it.init(appContext) }
        castServer = LocalCastServer(appContext)
        dlna = DlnaDiscovery(appContext)
        dlnaController = DlnaController()
        networkProtocols = NetworkProtocolController()
        ai = TermiAi()
    }
}
