package com.praveen.jarvis

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.AlarmClock
import android.provider.MediaStore
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.widget.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var tts: TextToSpeech
    private lateinit var status: TextView
    private lateinit var input: EditText
    private lateinit var language: Spinner
    private var ready = false
    private var selectedLanguage = "English"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(24, 38, 24, 24)
            setBackgroundColor(0xFF090D18.toInt())
        }
        val heading = TextView(this).apply {
            text = "J.A.R.V.I.S"
            textSize = 32f
            setTextColor(0xFF62D9FF.toInt())
            gravity = Gravity.CENTER
        }
        status = TextView(this).apply {
            text = "Hello Praveen • Your personal assistant"
            textSize = 15f
            setTextColor(0xFFE2E8F0.toInt())
            gravity = Gravity.CENTER
        }
        language = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, listOf("English", "Telugu"))
            onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
                override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
                override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                    selectedLanguage = if (position == 1) "Telugu" else "English"
                    if (ready) tts.language = if (position == 1) Locale("te", "IN") else Locale("en", "IN")
                    status.text = "Language: $selectedLanguage"
                }
            }
        }
        input = EditText(this).apply {
            hint = "Type a command / Command ivvandi"
            setHintTextColor(0xFF8792A8.toInt())
            setTextColor(0xFFFFFFFF.toInt())
            setSingleLine(false)
            minLines = 2
        }
        val ask = Button(this).apply { text = "Ask JARVIS"; setOnClickListener { handle(input.text.toString()) } }
        val listen = Button(this).apply { text = "🎙 Speak / Matladu"; setOnClickListener { listenNow() } }
        val enableControls = Button(this).apply { text = "Enable Universal App Controls"; setOnClickListener { startActivity(Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)) } }
        val commands = TextView(this).apply {
            text = "Try commands:\nopen YouTube • open Instagram • open Chrome\nopen camera • open maps • call 9876543210\nsettings • Wi-Fi • Bluetooth • alarm • time • battery"
            setTextColor(0xFFB8C4D8.toInt())
            textSize = 14f
            gravity = Gravity.CENTER
        }
        listOf(heading, status, language, input, ask, listen, enableControls, commands).forEach {
            root.addView(it, LinearLayout.LayoutParams(-1, if (it == heading) 76 else if (it == input) 110 else -2).apply { topMargin = 12 })
        }
        setContentView(ScrollView(this).apply { addView(root) })
    }

    override fun onInit(result: Int) {
        ready = result == TextToSpeech.SUCCESS
        if (ready) tts.language = Locale("en", "IN")
    }

    private fun say(en: String, te: String = en) {
        val message = if (selectedLanguage == "Telugu") te else en
        status.text = message
        if (ready) tts.speak(message, TextToSpeech.QUEUE_FLUSH, null, "jarvis")
    }

    private fun listenNow() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) { say("Speech recognition is not available.", "Voice recognition available ga ledu."); return }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 10); return
        }
        val locale = if (selectedLanguage == "Telugu") "te-IN" else "en-IN"
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, locale)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, locale)
            putExtra(RecognizerIntent.EXTRA_PROMPT, if (selectedLanguage == "Telugu") "Matladandi" else "Speak to JARVIS")
        }
        try { startActivityForResult(intent, 11) } catch (_: Exception) { say("Voice input could not start.", "Voice input start avvaledu.") }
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
        val c = raw.lowercase(Locale.ROOT).trim()
        when {
            c.contains("next reel") || c.contains("scroll down") || c.contains("swipe up") ||
                c.contains("next video") || c.contains("scroll up") || c.contains("previous reel") ||
                c.contains("swipe down") || c == "back" || c == "home" || c.contains("go back") ||
                c.contains("go home") || c.contains("open messages") || c.contains("open dm") ||
                c.contains("open chat") || c == "like" || c.startsWith("tap ") || c.startsWith("click ") -> {
                sendBroadcast(Intent(JarvisAccessibilityService.ACTION_COMMAND).setPackage(packageName).putExtra("command", c))
                say("Doing that on the current app.", "Current app lo chesthunna.")
                finish()
            }
            c.isBlank() -> say("Please type or speak a command.", "Command type cheyyi leda matladu.")
            ("food" in c || "order" in c || "biryani" in c || "pizza" in c || "burger" in c || "dosa" in c || "idli" in c || "restaurant" in c || "zomato" in c || "swiggy" in c || "chicken" in c) -> openFoodSearch(raw)
            "youtube" in c -> launch("com.google.android.youtube", "YouTube")
            "instagram" in c -> launch("com.instagram.android", "Instagram")
            "chrome" in c || "browser" in c -> launch("com.android.chrome", "Chrome")
            "camera" in c || "photo" in c -> openIntent(Intent(MediaStore.ACTION_IMAGE_CAPTURE), "Camera")
            "maps" in c || "map" in c -> openIntent(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=Siddipet")), "Maps")
            "settings" in c -> openIntent(Intent(android.provider.Settings.ACTION_SETTINGS), "Settings")
            "wifi" in c -> openIntent(Intent(android.provider.Settings.ACTION_WIFI_SETTINGS), "Wi-Fi settings")
            "bluetooth" in c -> openIntent(Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS), "Bluetooth settings")
            "alarm" in c -> openIntent(Intent(AlarmClock.ACTION_SET_ALARM), "Alarm")
            "battery" in c -> openIntent(Intent(android.provider.Settings.ACTION_BATTERY_SAVER_SETTINGS), "Battery settings")
            c.startsWith("call ") -> {
                val number = raw.substringAfter("call", "").trim()
                if (number.isNotBlank()) openIntent(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")), "Dialer") else say("Say a phone number.", "Phone number cheppu.")
            }
            "time" in c -> say("The time is " + SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date()), "Ippudu samayam " + SimpleDateFormat("h:mm", Locale.getDefault()).format(Date()))
            "date" in c || "today" in c -> say("Today is " + SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(Date()), "Eeroju " + SimpleDateFormat("d MMMM yyyy", Locale.getDefault()).format(Date()))
            "your name" in c || "who are you" in c -> say("I am JARVIS, your personal phone assistant.", "Nenu JARVIS, nee personal phone assistant ni.")
            "who am i" in c || "my name" in c -> say("You are Praveen.", "Nuvvu Praveen.")
            "how are you" in c -> say("I am running well. What can I do for you?", "Nenu baagunnanu. Neeku em help cheyyali?")
            "joke" in c -> say("Why did the phone wear glasses? It lost its contacts!", "Phone enduku glasses vesukundi? Contacts kanipinchaledu!")
            "motivate" in c || "motivation" in c -> say("Keep going, Praveen. Small steps every day create big results.", "Praveen, aagakunda munduku vellu. Roju chinna steps pedda results isthayi.")
            "thank" in c -> say("You are welcome, Praveen.", "Parledhu Praveen!")
            "hello" in c || c == "hi" -> say("Hello Praveen! How can I help you?", "Namaskaram Praveen! Nenu ela help cheyyali?")
            "help" in c || "commands" in c -> say("Try YouTube, Chrome, camera, maps, call, Wi-Fi, Bluetooth, alarm, battery, date, time, joke or motivation.", "YouTube, Chrome, camera, maps, call, Wi-Fi, Bluetooth, alarm, battery, date, time, joke leda motivation ani cheppu.")
            else -> openWebSearch(raw)
        }
    }

    private fun openFoodSearch(raw: String) {
        val query = raw.lowercase(Locale.ROOT)
            .replace(Regex("\\b(order|food|please|find|search|near me|in siddipet|zomato|swiggy|chey|cheyyi|kavali|pettu|ivvu)\\b"), " ")
            .replace(Regex("\\s+"), " ").trim()
        val item = if (query.isBlank()) "restaurants near Siddipet" else query
        val url = "https://www.zomato.com/search?query=" + Uri.encode(item)
        say("Opening food search for $item. Choose items and confirm payment yourself.", "$item kosam food search open chesthunna. Items select chesi payment nuvvu confirm cheyyali.")
        openIntent(Intent(Intent.ACTION_VIEW, Uri.parse(url)), "Food search")
    }

    private fun openWebSearch(raw: String) {
        val url = "https://www.google.com/search?q=" + Uri.encode(raw)
        say("Searching the web for: $raw", "Internet lo search chesthunna: $raw")
        openIntent(Intent(Intent.ACTION_VIEW, Uri.parse(url)), "Web search")
    }

    private fun openIntent(intent: Intent, label: String) {
        try { startActivity(intent); say("Opening $label.", "$label open chesthunna.") }
        catch (_: Exception) { say("$label is not available.", "$label available ga ledu.") }
    }

    private fun launch(pkg: String, label: String) {
        val intent = packageManager.getLaunchIntentForPackage(pkg)
        if (intent != null) { startActivity(intent); say("Opening $label.", "$label open chesthunna.") }
        else say("$label app was not found.", "$label app kanipinchaledu.")
    }

    override fun onDestroy() {
        if (::tts.isInitialized) { tts.stop(); tts.shutdown() }
        super.onDestroy()
    }
}
