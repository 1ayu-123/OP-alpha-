package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.util.AmbientSoundscape
import com.example.util.FocusAudioEngine
import java.net.URLEncoder

@Composable
fun FocusMusicDeck(modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val audioState by FocusAudioEngine.state.collectAsStateWithLifecycle()

    var pendingLinkTrackId by remember { mutableStateOf<String?>(null) }
    var showAddSongDialog by remember { mutableStateOf(false) }

    // Zero-permission local audio picker via Android SAF
    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val displayName = uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.') ?: "Local Track"
            FocusAudioEngine.addOrLinkLocalTrack(
                trackId = pendingLinkTrackId,
                title = displayName,
                artist = "Offline Device Audio",
                uri = uri
            )
            pendingLinkTrackId = null
        }
    }

    TacticalCard(
        modifier = modifier.fillMaxWidth(),
        borderColor = if (audioState.isAmbientPlaying || audioState.isTrackPlaying) cs.secondary.copy(alpha = 0.65f) else cs.outline
    ) {
        SectionHeader(
            code = "AUDIO ENGINE // 100% OFFLINE",
            title = "Focus Music & Soundscapes",
            trailingBadge = if (audioState.isAmbientPlaying || audioState.isTrackPlaying) "[ON AIR]" else "[STANDBY]",
            badgeColor = if (audioState.isAmbientPlaying || audioState.isTrackPlaying) cs.secondary else cs.primary
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Ambient Procedural Soundscape Chips (built-in offline synthesis!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AmbientSoundscape.entries.forEach { scape ->
                val isActive = audioState.activeSoundscape == scape &&
                    (scape == AmbientSoundscape.NONE || audioState.isAmbientPlaying)
                Surface(
                    modifier = Modifier
                        .clickable { FocusAudioEngine.selectSoundscape(scape) }
                        .testTag("ambient_${scape.code}"),
                    shape = RoundedCornerShape(8.dp),
                    color = if (isActive) cs.secondaryContainer else cs.background,
                    border = BorderStroke(1.dp, if (isActive) cs.secondary else cs.outline)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(
                                imageVector = Icons.Default.GraphicEq,
                                contentDescription = null,
                                tint = if (isActive) cs.secondary else cs.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = scape.title,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isActive) cs.secondary else cs.onSurface,
                                maxLines = 1
                            )
                        }
                        Text(
                            text = scape.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Ambient Volume Slider
        if (audioState.isAmbientPlaying) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.VolumeUp, contentDescription = null, tint = cs.secondary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Slider(
                    value = audioState.ambientVolume,
                    onValueChange = { FocusAudioEngine.setAmbientVolume(it) },
                    colors = SliderDefaults.colors(
                        thumbColor = cs.secondary,
                        activeTrackColor = cs.secondary,
                        inactiveTrackColor = cs.outlineVariant
                    ),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Focus Playlist Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "FOCUS PLAYLIST (${audioState.playlist.size})",
                style = MaterialTheme.typography.labelSmall,
                color = cs.primary
            )
            TextButton(onClick = { showAddSongDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = null, tint = cs.primary, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("ADD SONG", style = MaterialTheme.typography.labelSmall, color = cs.primary)
            }
        }

        audioState.trackError?.let { err ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                color = cs.primaryContainer,
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(err, style = MaterialTheme.typography.labelSmall, color = cs.primary, modifier = Modifier.weight(1f))
                    TextButton(onClick = { FocusAudioEngine.clearError() }) {
                        Text("OK", style = MaterialTheme.typography.labelSmall, color = cs.primary)
                    }
                }
            }
        }

        // Playlist Tracks (includes pre-pinned "Kahe Mose — Garvit & Priyansh")
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            audioState.playlist.forEachIndexed { idx, track ->
                val isCurrent = audioState.currentTrackId == track.id
                val isPlaying = isCurrent && audioState.isTrackPlaying

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    color = if (isCurrent) cs.surfaceVariant else cs.background,
                    border = BorderStroke(1.dp, if (isPlaying) cs.secondary else cs.outline)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = null,
                                tint = if (isPlaying) cs.secondary else cs.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${idx + 1}. ${track.title}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = cs.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${track.artist} · ${if (track.localUri != null) "Offline MP3 Ready" else "Attach MP3 or Stream"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (track.localUri != null) cs.secondary else cs.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            IconButton(
                                onClick = { FocusAudioEngine.toggleTrackPlayback(context, track) },
                                modifier = Modifier.testTag("play_track_${track.id}")
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause ${track.title}" else "Play ${track.title}",
                                    tint = if (track.localUri != null) cs.secondary else cs.primary
                                )
                            }
                            if (audioState.playlist.size > 1) {
                                IconButton(onClick = { FocusAudioEngine.removeTrack(track.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Remove track", tint = cs.error, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    pendingLinkTrackId = track.id
                                    audioPicker.launch(arrayOf("audio/*"))
                                },
                                border = BorderStroke(1.dp, cs.outline),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.AudioFile, contentDescription = null, tint = cs.secondary, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (track.localUri != null) "CHANGE MP3" else "LINK MP3",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.secondary,
                                    maxLines = 1
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    val query = URLEncoder.encode("${track.title} ${track.artist}", "UTF-8")
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=$query"))
                                    runCatching { context.startActivity(intent) }
                                },
                                border = BorderStroke(1.dp, cs.outline),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.OpenInNew, contentDescription = null, tint = cs.primary, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("OPEN WEB", style = MaterialTheme.typography.labelSmall, color = cs.primary, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddSongDialog) {
        var title by remember { mutableStateOf("") }
        var artist by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddSongDialog = false },
            containerColor = cs.surfaceVariant,
            title = { Text("ADD FOCUS SONG", style = MaterialTheme.typography.titleSmall, color = cs.primary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Song Title *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = artist,
                        onValueChange = { artist = it },
                        label = { Text("Artist") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        FocusAudioEngine.addSongEntry(title, artist)
                        showAddSongDialog = false
                    },
                    enabled = title.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary)
                ) { Text("ADD", style = MaterialTheme.typography.labelLarge) }
            },
            dismissButton = {
                TextButton(onClick = { showAddSongDialog = false }) { Text("CANCEL", style = MaterialTheme.typography.labelLarge) }
            }
        )
    }
}
