package com.zohaib.assistant

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraManager
import android.os.Bundle
import android.provider.MediaStore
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
    private var cameraId: String? = null

    private val permissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants[Manifest.permission.RECORD_AUDIO] == true) startListening()
        else statusText.text = "Mic permission chahiye"
    }

    private val speechLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
        val heard = matches?.firstOrNull()?.lowercase(Locale.ROOT).orEmpty().trim()
        if (heard.isNotEmpty()) {
            statusText.text = "Suna: $heard"
            handleCommand(heard)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)

        val cm = getSystemService(Context.CAMERA_SERVICE) as CameraManager
        cameraId = cm.cameraIdList.firstOrNull()

        statusText = TextView(this).apply {
            text = "'Hello Zohaib' keh kar kisi bhi app ka naam lein"
            textSize = 20f
        }

        val talkBtn = Button(this).apply {
            text = "Sunna shuru karo"
            setOnClickListener { ensurePermissionsAndListen() }
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 96, 48, 48)
            addView(statusText)
            addView(talkBtn)
        }
        setContentView(layout)
    }

    private fun ensurePermissionsAndListen() {
        val needed = listOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.CAMERA
        ).filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (needed.isEmpty()) startListening()
        else permissionsLauncher.launch(needed.toTypedArray())
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts.language = Locale.US
        }
    }

    private fun startListening() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Hello Zohaib...")
        }
        speechLauncher.launch(intent)
    }

    private fun handleCommand(text: String) {
        if (!text.contains("hello zohaib")) {
            speak("Sirf Hello Zohaib ke saath command dein.")
            return
        }

        val cmd = text.replace("hello zohaib", "").trim()

        when {
            cmd.contains("light on") || cmd.contains("torch on") || cmd.contains("flash on") -> {
                setTorch(true)
                speak("Flash on kar di.")
            }
            cmd.contains("light off") || cmd.contains("torch off") || cmd.contains("flash off") -> {
                setTorch(false)
                speak("Flash off kar di.")
            }
            cmd == "camera" || cmd == "photo" || cmd == "pic" -> {
                speak("Camera khol raha hoon.")
                startActivity(Intent(MediaStore.ACTION_IMAGE_CAPTURE))
            }
            else -> {
                val targetName = cmd
                    .replace("kholo", "")
                    .replace("open", "")
                    .replace("chalao", "")
                    .replace("app", "")
                    .trim()

                if (targetName.isNotEmpty() && openAppByName(targetName)) {
                    speak("$targetName khol raha hoon.")
                } else {
                    speak("Yeh app nahi mili ya command samajh nahi aayi.")
                }
            }
        }
    }

    private fun openAppByName(query: String): Boolean {
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val apps = packageManager.queryIntentActivities(mainIntent, 0)

        val match = apps.firstOrNull { resolveInfo ->
            val label = resolveInfo.loadLabel(packageManager).toString().lowercase(Locale.ROOT)
            val pkg = resolveInfo.activityInfo.packageName.lowercase(Locale.ROOT)
            label.contains(query) || query.contains(label) || pkg.contains(query)
        } ?: return false

        val pkg = match.activityInfo.packageName
        val launchIntent = packageManager.getLaunchIntentForPackage(pkg) ?: return false
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(launchIntent)
        return true
    }

    private fun setTorch(enabled: Boolean) {
        val id = cameraId ?: return
        val cm = getSystemService(Context.CAMERA_SERVICE) as CameraManager
        runCatching { cm.setTorchMode(id, enabled) }
    }

    private fun speak(msg: String) {
        statusText.text = "Zohaib: $msg"
        tts.speak(msg, TextToSpeech.QUEUE_FLUSH, null, "zohaib_utt")
    }

    override fun onDestroy() {
        setTorch(false)
        tts.shutdown()
        super.onDestroy()
    }
}
