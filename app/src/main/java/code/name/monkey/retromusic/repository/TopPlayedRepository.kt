/*
 * Copyright (c) 2019 Hemanth Savarala.
 *
 * Licensed under the GNU General Public License v3
 *
 * This is free software: you can redistribute it and/or modify it under
 * the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This software is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY;
 * without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 */

package code.name.monkey.retromusic.repository

import android.provider.BaseColumns
import android.provider.MediaStore
import code.name.monkey.retromusic.Constants.NUMBER_OF_TOP_TRACKS
import code.name.monkey.retromusic.db.HistoryDao
import code.name.monkey.retromusic.db.PlayCountDao
import code.name.monkey.retromusic.model.Album
import code.name.monkey.retromusic.model.Artist
import code.name.monkey.retromusic.model.Song
import code.name.monkey.retromusic.util.PreferenceUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

/**
 * Created by hemanths on 16/08/17.
 *
 * History and play counts are stored in Room (playlist.db): HistoryEntity and PlayCountEntity.
 * The legacy SQLiteOpenHelper stores (history.db / song_play_count.db) were removed.
 */

interface TopPlayedRepository {
    fun recentlyPlayedTracks(): List<Song>

    fun topTracks(): List<Song>

    fun notRecentlyPlayedTracks(): List<Song>

    fun topAlbums(): List<Album>

    fun topArtists(): List<Artist>
}

class RealTopPlayedRepository(
    private val songRepository: RealSongRepository,
    private val albumRepository: RealAlbumRepository,
    private val artistRepository: RealArtistRepository,
    private val historyDao: HistoryDao,
    private val playCountDao: PlayCountDao
) : TopPlayedRepository {

    override fun recentlyPlayedTracks(): List<Song> = io {
        val ids = historyDao.historySongs().map { it.id }
        resolveSongs(ids) { historyDao.deleteSongInHistory(it) }
    }

    override fun topTracks(): List<Song> = io {
        val ids = playCountDao.playCountSongs()
            .take(NUMBER_OF_TOP_TRACKS)
            .map { it.id }
        resolveSongs(ids) { playCountDao.deleteSong(it) }
    }

    override fun notRecentlyPlayedTracks(): List<Song> = io {
        val allSongs = songRepository.songs(
            songRepository.makeSongCursor(
                null, null,
                MediaStore.Audio.Media.DATE_ADDED + " ASC"
            )
        ).toMutableList()
        val playedSongs = resolveSongs(historyDao.historySongs().map { it.id }) {
            historyDao.deleteSongInHistory(it)
        }
        val cutoff = PreferenceUtil.getRecentlyPlayedCutoffTimeMillis()
        val notRecentlyPlayedSongs = resolveSongs(
            historyDao.historySongsBefore(cutoff).map { it.id }
        ) {
            historyDao.deleteSongInHistory(it)
        }
        allSongs.removeAll(playedSongs.toSet())
        allSongs.addAll(notRecentlyPlayedSongs)
        allSongs
    }

    override fun topAlbums(): List<Album> {
        return albumRepository.splitIntoAlbums(topTracks(), sorted = false)
    }

    override fun topArtists(): List<Artist> {
        return artistRepository.splitIntoArtists(topAlbums())
    }

    /**
     * Resolve stored ids against MediaStore preserving the stored order and cleaning up
     * entries whose song no longer exists.
     */
    private fun resolveSongs(ids: List<Long>, onMissing: (Long) -> Unit): List<Song> {
        if (ids.isEmpty()) return emptyList()
        val selection = BaseColumns._ID + " IN (" + ids.joinToString(",") + ")"
        val songs = songRepository.songs(songRepository.makeSongCursor(selection, null))
        val byId = songs.associateBy { it.id }
        return ids.mapNotNull { id ->
            byId[id] ?: run {
                onMissing(id)
                null
            }
        }
    }

    /** Room DAOs are blocking; run them off the main thread (callers include main-thread APIs). */
    private fun <T> io(block: () -> T): T = runBlocking(Dispatchers.IO) { block() }
}
