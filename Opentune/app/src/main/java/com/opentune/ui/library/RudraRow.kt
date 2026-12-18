package com.opentune.ui.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.opentune.data.library.Rudra
import kotlinx.coroutines.launch

/** Rudra: restores the likes and playlists after "Clean everything"; the copy follows later listening. */
@Composable
fun RudraRow() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pick = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val ok = Rudra.restoreFrom(uri)
            android.widget.Toast.makeText(context, if (ok) "Playlists restored" else "That file isn't a Rudra copy", android.widget.Toast.LENGTH_SHORT).show()
        }
    }
    val waiting by Rudra.waiting.collectAsState()
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
        Text("Rudra", fontWeight = FontWeight.SemiBold)
        Text(
            if (waiting) "Your old playlists are saved. Restore them, or start fresh."
            else "Keeps your playlists and likes safe, even after a clean. Restore brings back the latest.",
            style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
        )
        Row {
            TextButton(onClick = {
                scope.launch {
                    val ok = Rudra.restore()
                    if (ok) android.widget.Toast.makeText(context, "Playlists restored", android.widget.Toast.LENGTH_SHORT).show()
                    else { android.widget.Toast.makeText(context, "Pick Honmoon-Rudra.json in Downloads", android.widget.Toast.LENGTH_LONG).show(); pick.launch(arrayOf("*/*")) }
                }
            }) { Text("Restore") }
            if (waiting) TextButton(onClick = { Rudra.skip() }) { Text("Start fresh") }
        }
    }
}
