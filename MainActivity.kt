package com.mahanubhav.jarvisengine

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

class MainActivity : AppCompatActivity(), TextToSpeech.OnInitListener {
    private lateinit var keyInput: EditText
    private lateinit var commandInput: EditText
    private lateinit var output: TextView
    private lateinit var speakButton: Button
    private var tts: TextToSpeech? = null
    private val voiceRequest = 701

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        buildScreen()
    }

    private fun buildScreen() {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 28, 22, 20)
            setBackgroundColor(0xFF0B1728.toInt())
        }
        fun label(text: String, size: Float = 16f) = TextView(this).apply {
            this.text = text
            textSize = size
            setTextColor(0xFFEAF2FF.toInt())
            setPadding(0, 8, 0, 8)
        }
        val heading = label("JARVIS ENGINE", 25f).apply { gravity = Gravity.CENTER }
        page.addView(heading)
        page.addView(label("Cloud AI • Hindi Voice • Android Assistant"))
        keyInput = EditText(this).apply {
            hint = "OpenRouter API Key (sk-or-...)"
            setSingleLine(true)
            setTextColor(0xFFFFFFFF.toInt())
            setHintTextColor(0xFF9EACC0.toInt())
        }
        page.addView(keyInput, matchWrap())
        val save = Button(this).apply {
            text = "API KEY सुरक्षित करें"
            setOnClickListener {
                val key = keyInput.text.toString().trim()
                if (key.isBlank()) toast("पहले API key डालें")
                else {
                    getSharedPreferences("jarvis", MODE_PRIVATE).edit().putString("api_key", key).apply()
                    toast("API key इस फोन में सेव हो गई")
                }
            }
        }
        page.addView(save)
        commandInput = EditText(this).apply {
            hint = "Jarvis को आदेश या सवाल लिखें..."
            setTextColor(0xFFFFFFFF.toInt())
            setHintTextColor(0xFF9EACC0.toInt())
            minLines = 2
            gravity = Gravity.TOP
        }
        page.addView(commandInput, matchWrap())
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        speakButton = Button(this).apply {
            text = "🎙 बोलकर आदेश दें"
            setOnClickListener { startVoiceInput() }
        }
        val ask = Button(this).apply {
            text = "AI से समझें"
            setOnClickListener { submitCommand() }
        }
        row.addView(speakButton, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(ask, LinearLayout.LayoutParams(0, -2, 1f))
        page.addView(row)
        page.addView(label("JARVIS की गतिविधि", 18f))
        output = label("नमस्ते! API key सेव करें और अपना आदेश दें।").apply {
            textSize = 15f
            setBackgroundColor(0xFF172A42.toInt())
            setPadding(14, 14, 14, 14)
        }
        page.addView(output, LinearLayout.LayoutParams(-1, 0, 1f))
        val scroll = ScrollView(this).apply { addView(page) }
        setContentView(scroll)
        getSharedPreferences("jarvis", MODE_PRIVATE).getString("api_key", null)?.let { keyInput.setText(it) }
    }

    private fun matchWrap() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply { bottomMargin = 8 }

    private fun startVoiceInput() {
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Jarvis को आदेश बोलिए")
            }
            startActivityForResult(intent, voiceRequest)
        } catch (_: Exception) {
            toast("इस फोन में Speech Recognition उपलब्ध नहीं है")
        }
    }

    @Deprecated("Legacy activity result used for broad Android compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == voiceRequest && resultCode == Activity.RESULT_OK) {
            val spoken = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                commandInput.setText(spoken)
                submitCommand()
            }
        }
    }

    private fun submitCommand() {
        val command = commandInput.text.toString().trim()
        if (command.isBlank()) { toast("पहले आदेश लिखें या बोलें"); return }
        val local = handleLocalCommand(command)
        if (local) return
        val key = getSharedPreferences("jarvis", MODE_PRIVATE).getString("api_key", "") ?: ""
        if (key.isBlank()) { toast("पहले OpenRouter API key सेव करें"); return }
        output.text = "Jarvis सोच रहा है..."
        lifecycleScope.launch {
            try {
                val answer = withContext(Dispatchers.IO) { askCloud(key, command) }
                output.text = answer
                speak(answer)
            } catch (e: Exception) {
                output.text = "कनेक्शन में समस्या: ${e.message ?: "unknown error"}"
            }
        }
    }

    private fun handleLocalCommand(command: String): Boolean {
        val q = command.lowercase(Locale.ROOT)
        val targets = listOf(
            Triple("youtube", "YouTube", "com.google.android.youtube"),
            Triple("whatsapp", "WhatsApp", "com.whatsapp"),
            Triple("chrome", "Chrome", "com.android.chrome"),
            Triple("instagram", "Instagram", "com.instagram.android"),
            Triple("facebook", "Facebook", "com.facebook.katana"),
            Triple("सेटिंग", "Settings", "com.android.settings")
        )
        val match = targets.firstOrNull { q.contains(it.first) || q.contains(it.second.lowercase()) }
        if (match != null && (q.contains("खोल") || q.contains("open") || q.contains("चलाओ"))) {
            AlertDialog.Builder(this)
                .setTitle("अनुमति की पुष्टि")
                .setMessage("${match.second} ऐप खोल दूँ?")
                .setNegativeButton("रद्द", null)
                .setPositiveButton("हाँ") { _, _ ->
                    val launch = packageManager.getLaunchIntentForPackage(match.third)
                    if (launch != null) startActivity(launch) else toast("${match.second} इंस्टॉल नहीं है")
                }.show()
            return true
        }
        return false
    }

    private fun askCloud(key: String, prompt: String): String {
        val url = URL("https://openrouter.ai/api/v1/chat/completions")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 25000
            readTimeout = 45000
            doOutput = true
            setRequestProperty("Authorization", "Bearer $key")
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("HTTP-Referer", "https://github.com/")
            setRequestProperty("X-Title", "Jarvis Engine Android")
        }
        val messages = JSONArray()
            .put(JSONObject().put("role", "system").put("content",
                "You are JARVIS, a careful Hindi-speaking Android assistant. Reply in simple Hindi. " +
                "Never claim you performed an action unless the app actually did it. " +
                "For actions requiring device access, explain the required Android permission and ask for confirmation."))
            .put(JSONObject().put("role", "user").put("content", prompt))
        val body = JSONObject().put("model", "openrouter/free").put("messages", messages)
        try {
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val response = stream.bufferedReader().use { it.readText() }
            if (code !in 200..299) throw Exception("HTTP $code: ${response.take(400)}")
            val json = JSONObject(response)
            return json.getJSONArray("choices").getJSONObject(0)
                .getJSONObject("message").optString("content", "मुझे जवाब नहीं मिला।")
        } finally {
            conn.disconnect()
        }
    }

    private fun speak(text: String) {
        tts?.speak(text.take(3500), TextToSpeech.QUEUE_FLUSH, null, "jarvis_reply")
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) tts?.language = Locale("hi", "IN")
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
