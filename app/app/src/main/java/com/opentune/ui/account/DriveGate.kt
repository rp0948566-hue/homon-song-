package com.opentune.ui.account

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.opentune.data.library.LibraryStore
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.security.SecureRandom

/** Scan the desktop's QR and POST every local playlist to it. */
@Composable
fun DesktopSyncDialog(onDismiss: () -> Unit) {
    var status by remember { mutableStateOf<String?>(null) }
    if (status != null) {
        AlertDialog(onDismissRequest = onDismiss, confirmButton = { TextButton(onClick = onDismiss) { Text("OK") } }, text = { Text(status!!) })
        return
    }
    QrScannerDialog(onDismiss) { raw ->
        val u = Uri.parse(raw)
        if (u.scheme != "honmoon" || u.host != "sync") return@QrScannerDialog
        val url = "http://${u.getQueryParameter("h")}:${u.getQueryParameter("p")}/sync"
        val tok = u.getQueryParameter("t") ?: ""
        val arr = org.json.JSONArray()
        LibraryStore.playlists.value.filter { it.spotifyId == null }.forEach { p ->
            arr.put(JSONObject().put("name", p.name).put("ids", org.json.JSONArray(p.songs.map { it.videoId })))
        }
        status = "Sending…"
        Thread {
            status = runCatching {
                val con = URL(url).openConnection() as HttpURLConnection
                con.requestMethod = "POST"; con.doOutput = true
                con.setRequestProperty("X-Token", tok)
                con.outputStream.use { it.write(JSONObject().put("playlists", arr).toString().toByteArray()) }
                if (con.responseCode in 200..299) "Sent ${arr.length()} playlists" else "Desktop refused (${con.responseCode})"
            }.getOrElse { "Failed: ${it.message}" }
        }.start()
    }
}
