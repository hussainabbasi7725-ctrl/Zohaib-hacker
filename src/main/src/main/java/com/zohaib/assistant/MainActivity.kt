package com.zohaib.assistant

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import java.util.Locale

class MainActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private lateinit var tts: TextToSpeech
    private lateinit var statusText: TextView

    private val micPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startListening()
        else statusText.text = "Mic permission chahiye"
    }

    private val speechLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
        val heard = matches?.firstOrNull()?.lowercase(Locale.ROOT).orEmpty()
        if (heard.isNotEmpty()) {
            statusText.text = "Aap ne kaha: $heard"
            handleCommand(heard)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)

        statusText = TextView(this).apply {
            text = "Zohaib ready hai"
            textSize = 20f
        }

        val talkBtn = Button(this).apply {
            text = "Zohaib se baat karo"
            setOnClickListener {
                if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.RECORD_AUDIO)
                    == PackageManager.PERMISSION_GRANTED
                ) {
                    startListening()
                } else {
                    micPermission.launch(Manifest.permission.RECORD_AUDIO)
                }
            }
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 96, 48, 48)
            addView(statusText)
            addView(talkBtn)
        }
        setContentView(layout)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts.language = Locale.US
        }
    }

    private fun startListening() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Zohaib sun raha hai...")
        }
        speechLauncher.launch(intent)
    }

    private fun handleCommand(text: String) {
        when {
            "haal" in text || "hello" in text -> speak("Ji boss, Zohaib bilkul theek hai.")
            "whatsapp" in text -> {
                speak("WhatsApp khol raha hoon.")
                val intent = packageManager.getLaunchIntentForPackage("com.whatsapp")
                if (intent != null) startActivity(intent)
            }
            "camera" in text -> {
                speak("Camera on kar raha hoon.")
                startActivity(Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE))
            }
            else -> speak("Samajh nahi aaya, dobara bolein.")
        }
    }

    private fun speak(msg: String) {
        statusText.text = "Zohaib: $msg"
        tts.speak(msg, TextToSpeech.QUEUE_FLUSH, null, "zohaib_utt")
    }

    override fun onDestroy() {
        tts.shutdown()
        super.onDestroy()
    }
}
