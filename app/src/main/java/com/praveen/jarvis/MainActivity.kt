package com.praveen.jarvis

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.widget.*
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var tts: TextToSpeech
    private lateinit var status: TextView
    private lateinit var input: EditText
    private var ready = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(28, 48, 28, 24)
            setBackgroundColor(0xFF090D18.toInt())
        }
        val heading = TextView(this).apply {
            text = "J.A.R.V.I.S"
            textSize = 32f
            setTextColor(0xFF62D9FF.toInt())
            gravity = Gravity.CENTER
        }
        status = TextView(this).apply {
            text = "Your personal assistant • Telugu + English"
            textSize = 15f
            setTextColor(0xFFE2E8F0.toInt())
            gravity = Gravity.CENTER
        }
        input = EditText(this).apply {
            hint = "Type a command..."
            setHintTextColor(0xFF8792A8.toInt())
            setTextColor(0xFFFFFFFF.toInt())
            setSingleLine(false)
        }
        val ask = Button(this).apply { text = "Ask JARVIS"; setOnClickListener { handle(input.text.toString()) } }
        val listen = Button(this).apply { text = "🎙 Speak"; setOnClickListener { listenNow() } }
        val help = TextView(this).apply {
            text = "Try: open YouTube • open Chrome • settings • time • hello"
            setTextColor(0xFFB8C4D8.toInt())
            textSize = 14f
            gravity = Gravity.CENTER
        }
        listOf(heading, status, input, ask, listen, help).forEach {
            root.addView(it, LinearLayout.LayoutParams(-1, if (it == heading) 90 else if (it == input) 120 else -2).apply { topMargin = 14 })
        }
        setContentView(root)
    }

    override fun onInit(result: Int) {
        ready = result == TextToSpeech.SUCCESS
        if (ready) tts.language = Locale("en", "IN")
    }

    private fun say(message: String) {
        status.text = message
        if (ready) tts.speak(message, TextToSpeech.QUEUE_FLUSH, null, "jarvis")
    }

    private fun listenNow() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) { say("Speech recognition is not available on this phone."); return }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 10); return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "en-IN")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to JARVIS")
        }
        try {
            startActivityForResult(intent, 11)
        } catch (_: Exception) { say("Voice input could not start.") }
    }

    @Deprecated("Legacy activity result for broad Android compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 11 && resultCode == RESULT_OK) {
            val words = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
            input.setText(words); handle(words)
        }
    }

    private fun handle(raw: String) {
        val command = raw.lowercase(Locale.ROOT).trim()
        when {
            command.isBlank() -> say("Please type or speak a command.")
            "youtube" in command -> launch("com.google.android.youtube", "YouTube")
            "chrome" in command || "browser" in command -> launch("com.android.chrome", "Chrome")
            "settings" in command -> { startActivity(Intent(android.provider.Settings.ACTION_SETTINGS)); say("Opening settings.") }
            "time" in command -> say("The time is " + java.text.SimpleDateFormat("h:mm a", Locale.getDefault()).format(java.util.Date()))
            "hello" in command || "hi" == command -> say("Hello Praveen! How can I help you?")
            else -> say("I heard: $raw. This starter version supports phone shortcuts. Online AI answers need an AI service connection.")
        }
    }

    private fun launch(pkg: String, label: String) {
        val intent = packageManager.getLaunchIntentForPackage(pkg)
        if (intent != null) { startActivity(intent); say("Opening $label.") } else say("$label app was not found.")
    }

    override fun onDestroy() {
        if (::tts.isInitialized) { tts.stop(); tts.shutdown() }
        super.onDestroy()
    }
}
