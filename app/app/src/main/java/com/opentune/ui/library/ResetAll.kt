package com.opentune.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.withTimeoutOrNull

/** "Clean all": asks first, then needs the red button held for two seconds. Wipes the app's data, so it starts like a new install. */
@Composable
fun ResetAllRow() {
    val context = LocalContext.current
    var ask by remember { mutableStateOf(false) }
    Text(
        "Clean everything and reset the app",
        color = Color(0xFFFF453A), fontWeight = FontWeight.SemiBold,
        modifier = Modifier.fillMaxWidth().clickable { ask = true }.padding(horizontal = 20.dp, vertical = 16.dp),
    )
    if (ask) AlertDialog(
        onDismissRequest = { ask = false },
        title = { Text("Are you sure?") },
        text = {
            Column {
                Text("This deletes every playlist, your listening history, likes, downloads' records and settings, and the app starts like new. It cannot be undone.")
                var held by remember { mutableStateOf(false) }
                Box(
                    Modifier.padding(top = 20.dp).fillMaxWidth().height(52.dp).clip(RoundedCornerShape(26.dp))
                        .background(if (held) Color(0xFF8E1B14) else Color(0xFFFF453A))
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown()
                                held = true
                                val up = withTimeoutOrNull(2000) { waitForUpOrCancellation() }
                                held = false
                                if (up == null) { com.opentune.data.library.Rudra.save(); (context.getSystemService(android.content.Context.ACTIVITY_SERVICE) as android.app.ActivityManager).clearApplicationUserData() }
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) { Text(if (held) "Keep holding…" else "Hold this button to delete all", color = Color.White, fontWeight = FontWeight.Bold) }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = { ask = false }) { Text("Cancel") } },
    )
}
