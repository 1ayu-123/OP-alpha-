package com.example.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.MissionThemeMode
import com.example.ui.components.LiveSignalDot
import com.example.ui.components.StatusBadge
import com.example.ui.components.TacticalCard
import com.example.ui.theme.LocalMissionTheme
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(
    onAuthenticated: (uid: String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val themeMode = LocalMissionTheme.current
    val isSpace = themeMode == MissionThemeMode.SPACE_MISSION
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isBusy by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        isBusy = true
        when (val auto = GoogleAuthHelper.attemptAutoSignIn(context)) {
            is AuthResult.Success -> onAuthenticated(auto.uid)
            is AuthResult.Failure -> {
                statusMessage = auto.message
                isError = true
            }
            else -> Unit
        }
        isBusy = false
    }

    val heroRes = if (isSpace) {
        R.drawable.img_space_hero_1798209632563
    } else {
        R.drawable.img_command_hero_1798209396955
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, cs.outline, RoundedCornerShape(16.dp))
            ) {
                Image(
                    painter = painterResource(heroRes),
                    contentDescription = "Operation Alpha command banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, cs.background.copy(alpha = 0.90f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LiveSignalDot(color = cs.primary)
                        StatusBadge(
                            text = "[CLEARANCE REQUIRED]",
                            accentColor = cs.primary,
                            containerColor = cs.primaryContainer
                        )
                    }
                    Text(
                        text = if (isSpace) "ORBITAL ALPHA" else "OPERATION ALPHA",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = cs.onBackground
                    )
                    Text(
                        text = "SSC Class 10 Tactical Command · Jan 25 & Feb 15, 2027",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }

            TacticalCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Shield, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                        Text(
                            text = "SECURE OPERATIVE UPLINK",
                            style = MaterialTheme.typography.labelLarge,
                            color = cs.onSurface
                        )
                    }
                    Text(
                        text = "Sign in with Google to synchronize your syllabus mastery, radar tracks, Tapasya sessions, XP rank, and board paper intel safely across devices.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SecurityFeaturePill(Icons.Filled.Radar, "Cloud Radar", Modifier.weight(1f))
                        SecurityFeaturePill(Icons.Filled.CloudDone, "Auto Sync", Modifier.weight(1f))
                        SecurityFeaturePill(Icons.Filled.Lock, "Owner Only", Modifier.weight(1f))
                    }
                }
            }

            if (statusMessage != null) {
                Text(
                    text = statusMessage!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isError) cs.error else cs.secondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Button(
                onClick = {
                    if (isBusy) return@Button
                    isBusy = true
                    statusMessage = null
                    isError = false
                    scope.launch {
                        when (val res = GoogleAuthHelper.signInWithGoogle(context)) {
                            is AuthResult.Success -> onAuthenticated(res.uid)
                            is AuthResult.Cancelled -> {
                                statusMessage = "Sign-in cancelled. Tap below when ready."
                                isError = false
                            }
                            is AuthResult.NoCredential -> {
                                statusMessage = "No Google account found on this device. Add one in Android Settings and try again."
                                isError = true
                            }
                            is AuthResult.Failure -> {
                                statusMessage = res.message
                                isError = true
                            }
                        }
                        isBusy = false
                    }
                },
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("google_sign_in_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = cs.primary,
                    contentColor = cs.onPrimary
                )
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        color = cs.onPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("VERIFYING CLEARANCE...", style = MaterialTheme.typography.labelLarge)
                } else {
                    Text(
                        "SIGN IN WITH GOOGLE",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }

            Text(
                text = "Your study data is encrypted in transit and accessible only to your signed-in Google account.",
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun SecurityFeaturePill(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = cs.surfaceVariant,
        border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = cs.primary, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = cs.onSurface, maxLines = 1)
        }
    }
}
