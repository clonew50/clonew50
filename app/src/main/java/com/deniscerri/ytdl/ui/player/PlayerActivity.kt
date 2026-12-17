package com.deniscerri.ytdl.ui.player

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.ui.PlayerView
import com.deniscerri.ytdl.R
import com.deniscerri.ytdl.util.VideoPlayerUtil
import com.deniscerri.ytdl.util.PlayerResumeUtil
import androidx.preference.PreferenceManager

/**
 * w50: plays downloaded media inside the app instead of handing the file to an external player.
 * Accepts a list of file paths (split chapters, separate audio/video merges produce several files)
 * and remembers where each file was left so playback resumes instead of restarting.
 */
class PlayerActivity : AppCompatActivity() {

    private var player: androidx.media3.exoplayer.ExoPlayer? = null
    private lateinit var playerView: PlayerView
    private lateinit var loading: View
    private var paths: List<String> = emptyList()
    private var startIndex = 0
    private var title: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_player)

        paths = intent.getStringArrayListExtra(EXTRA_PATHS)?.filter { it.isNotBlank() } ?: run {
            intent.getStringExtra(EXTRA_PATH)?.let { listOf(it) } ?: emptyList()
        }
        startIndex = intent.getIntExtra(EXTRA_START_INDEX, 0).coerceIn(0, (paths.size - 1).coerceAtLeast(0))
        title = intent.getStringExtra(EXTRA_TITLE) ?: ""

        if (paths.isEmpty()) {
            Toast.makeText(this, R.string.nothing_to_play, Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        setTitle(title.ifBlank { paths[startIndex].substringAfterLast('/') })
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        playerView = findViewById(R.id.player_view)
        loading = findViewById(R.id.player_loading)

        player = VideoPlayerUtil.buildPlayer(this).also { exo ->
            exo.setMediaItems(paths.map { MediaItem.fromUri(android.net.Uri.fromFile(java.io.File(it))) }, startIndex, savedPosition())
            exo.addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(state: Int) {
                    loading.visibility = if (state == Player.STATE_BUFFERING) View.VISIBLE else View.GONE
                }

                override fun onPlayerError(error: PlaybackException) {
                    loading.visibility = View.GONE
                    Toast.makeText(this@PlayerActivity, error.errorCodeName, Toast.LENGTH_LONG).show()
                }
            })
            exo.playWhenReady = true
            exo.prepare()
        }.also { playerView.player = it }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                savePosition()
                finish()
            }
        })
    }

    override fun onPause() {
        super.onPause()
        savePosition()
        playerView.onPause()
        player?.pause()
    }

    override fun onSupportNavigateUp(): Boolean {
        savePosition()
        finish()
        return true
    }

    override fun onDestroy() {
        savePosition()
        // media3 PlayerView has no onDestroy; releasing the player is enough
        player?.release()
        player = null
        super.onDestroy()
    }

    private val positionPrefs by lazy { PreferenceManager.getDefaultSharedPreferences(this) }

    private fun savedPosition(): Long {
        if (startIndex !in paths.indices) return 0L
        return positionPrefs.getLong(PlayerResumeUtil.positionKey(paths[startIndex]), 0L)
    }

    private fun savePosition() {
        val exo = player ?: return
        val current = paths.getOrNull(exo.currentMediaItemIndex) ?: return
        // near the end nothing is worth remembering
        val position = PlayerResumeUtil.positionToSave(exo.currentPosition, exo.duration)
        positionPrefs.edit().putLong(PlayerResumeUtil.positionKey(current), position).apply()
    }

    companion object {
        private const val EXTRA_PATHS = "paths"
        private const val EXTRA_PATH = "path"
        private const val EXTRA_START_INDEX = "start_index"
        private const val EXTRA_TITLE = "title"

        /** Single file entry point used by the history card */
        fun intent(context: Context, path: String, title: String? = null): Intent =
            Intent(context, PlayerActivity::class.java).apply {
                putExtra(EXTRA_PATH, path)
                putExtra(EXTRA_TITLE, title.orEmpty())
            }

        /** Multi file entry point (chapters or merged audio+video outputs) */
        fun intent(context: Context, paths: List<String>, startIndex: Int = 0, title: String? = null): Intent =
            Intent(context, PlayerActivity::class.java).apply {
                putStringArrayListExtra(EXTRA_PATHS, ArrayList(paths))
                putExtra(EXTRA_START_INDEX, startIndex)
                putExtra(EXTRA_TITLE, title.orEmpty())
            }
    }
}