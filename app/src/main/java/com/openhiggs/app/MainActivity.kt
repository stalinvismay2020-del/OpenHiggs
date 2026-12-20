package com.openhiggs.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { OpenHiggsScreen() }
    }
}

private data class EffectPreset(
    val id: String,
    val name: String,
    val description: String
)

@Composable
private fun OpenHiggsScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("openhiggs", Context.MODE_PRIVATE) }
    var serverUrl by remember { mutableStateOf(prefs.getString("server_url", "") ?: "") }
    var presets by remember { mutableStateOf<List<EffectPreset>>(emptyList()) }
    var selectedPreset by remember { mutableStateOf<EffectPreset?>(null) }
    var mediaUri by remember { mutableStateOf<Uri?>(null) }
    var mediaName by remember { mutableStateOf("No photo or video selected") }
    var message by remember { mutableStateOf("Add your FreeField server URL to load effects.") }
    var busy by remember { mutableStateOf(false) }
    var resultUrl by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            mediaUri = uri
            mediaName = uri.lastPathSegment ?: "Selected media"
            resultUrl = null
        }
    }

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.fillMaxSize().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("OpenHiggs Studio", style = MaterialTheme.typography.headlineMedium)
                Text("FreeField effects, from your Android phone", style = MaterialTheme.typography.bodyMedium)

                OutlinedTextField(
                    value = serverUrl,
                    onValueChange = {
                        serverUrl = it
                        prefs.edit().putString("server_url", it).apply()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("FreeField server URL (HTTPS)") },
                    placeholder = { Text("https://your-server.example") },
                    singleLine = true
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        enabled = !busy && serverUrl.isNotBlank(),
                        onClick = {
                            scope.launch {
                                busy = true
                                message = "Loading effects…"
                                try {
                                    presets = FreeFieldApi.listPresets(serverUrl)
                                    selectedPreset = presets.firstOrNull()
                                    message = if (presets.isEmpty()) "The server returned no available effects." else "Loaded ${presets.size} effects."
                                } catch (e: Exception) {
                                    message = e.message ?: "Could not connect to the server."
                                } finally {
                                    busy = false
                                }
                            }
                        }
                    ) { Text("Load effects") }

                    Button(
                        enabled = !busy,
                        onClick = { mediaPicker.launch(arrayOf("image/*", "video/*")) }
                    ) { Text("Choose media") }
                }

                Text(mediaName, style = MaterialTheme.typography.bodySmall)
                Text("Choose an effect", style = MaterialTheme.typography.titleMedium)

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(presets, key = { it.id }) { preset ->
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable { selectedPreset = preset }
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Text(
                                    text = if (selectedPreset?.id == preset.id) "✓  ${preset.name}" else preset.name,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                if (preset.description.isNotBlank()) {
                                    Text(preset.description, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }

                Text(message, style = MaterialTheme.typography.bodySmall)
                if (busy) CircularProgressIndicator()
                Button(
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy && serverUrl.isNotBlank() && selectedPreset != null && mediaUri != null,
                    onClick = {
                        val preset = selectedPreset ?: return@Button
                        val uri = mediaUri ?: return@Button
                        scope.launch {
                            busy = true
                            resultUrl = null
                            try {
                                message = "Uploading media…"
                                val runId = FreeFieldApi.createRun(context, serverUrl, preset.id, uri)
                                message = "Render queued. Waiting for the server…"
                                val completedUrl = FreeFieldApi.waitForResult(serverUrl, runId) { progress ->
                                    message = progress
                                }
                                resultUrl = completedUrl
                                message = "Render finished. Open the result below."
                            } catch (e: Exception) {
                                message = e.message ?: "The render failed."
                            } finally {
                                busy = false
                            }
                        }
                    }
                ) { Text("Generate video") }

                resultUrl?.let { url ->
                    Button(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            }.onFailure { message = "Could not open the result: ${it.message}" }
                        }
                    ) { Text("Open generated result") }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    "AI rendering happens on your configured FreeField server, not on this phone.",
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

private object FreeFieldApi {
    private val client = okhttp3.OkHttpClient()

    private fun base(value: String): String {
        val clean = value.trim().trimEnd('/')
        require(clean.startsWith("https://")) { "Enter a valid HTTPS server URL." }
        return clean
    }

    suspend fun listPresets(server: String): List<EffectPreset> =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val request = okhttp3.Request.Builder().url("${base(server)}/api/presets").get().build()
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                check(response.isSuccessful) { "Server error ${response.code}: ${body.take(250)}" }
                val array = org.json.JSONObject(body).optJSONArray("presets") ?: org.json.JSONArray()
                buildList {
                    for (i in 0 until array.length()) {
                        val item = array.getJSONObject(i)
                        add(
                            EffectPreset(
                                id = item.optString("id"),
                                name = item.optString("name", item.optString("id")),
                                description = item.optString("description")
                            )
                        )
                    }
                }
            }
        }

    suspend fun createRun(context: Context, server: String, presetId: String, uri: Uri): String =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val resolver = context.contentResolver
            val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("Could not read the selected media.")
            val mime = resolver.getType(uri) ?: "application/octet-stream"
            val filename = uri.lastPathSegment?.substringAfterLast('/')?.take(100) ?: "upload"
            val mediaBody = bytes.toRequestBody(mime.toMediaTypeOrNull())
            val form = okhttp3.MultipartBody.Builder()
                .setType(okhttp3.MultipartBody.FORM)
                .addFormDataPart("preset", presetId)
                .addFormDataPart("photo", filename, mediaBody)
                .build()
            val request = okhttp3.Request.Builder()
                .url("${base(server)}/api/runs")
                .post(form)
                .build()
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                check(response.isSuccessful) { "Upload failed (${response.code}): ${body.take(300)}" }
                org.json.JSONObject(body).getString("id")
            }
        }

    suspend fun waitForResult(server: String, runId: String, onProgress: (String) -> Unit): String {
        repeat(360) {
            kotlinx.coroutines.delay(2000)
            val state = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val request = okhttp3.Request.Builder()
                    .url("${base(server)}/api/runs/$runId")
                    .get()
                    .build()
                client.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    check(response.isSuccessful) { "Status check failed (${response.code}): ${body.take(250)}" }
                    org.json.JSONObject(body)
                }
            }
            val status = state.optString("status")
            val stage = state.optString("stage").ifBlank { status }
            val progress = (state.optDouble("progress", 0.0) * 100).toInt().coerceIn(0, 100)
            onProgress("Render: $stage ($progress%)")
            if (status == "failed") error(state.optString("error", "The server reported a failed render."))
            if (status == "succeeded") {
                val files = state.optJSONObject("files") ?: error("The server finished but returned no output files.")
                val keys = files.keys()
                while (keys.hasNext()) {
                    val values = files.optJSONArray(keys.next()) ?: continue
                    if (values.length() > 0) {
                        val path = values.getString(0)
                        return base(server) + if (path.startsWith("/")) path else "/$path"
                    }
                }
                error("The render finished, but no downloadable output was returned.")
            }
        }
        error("The render is taking longer than expected. Check the server's run history.")
    }
}

private fun ByteArray.toRequestBody(type: okhttp3.MediaType?): okhttp3.RequestBody =
    okhttp3.RequestBody.create(type, this)

private fun String.toMediaTypeOrNull(): okhttp3.MediaType? =
    okhttp3.MediaType.parse(this)
