package com.mikefougnie.smartplay

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.media.AudioManager
import android.media.ToneGenerator
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.NfcV
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.Locale

class MainActivity : Activity() {
    private var nfcAdapter: NfcAdapter? = null
    private lateinit var status: TextView
    private lateinit var report: TextView
    private var tone: ToneGenerator? = null
    private var scanActive = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        nfcAdapter = NfcAdapter.getDefaultAdapter(this)
        tone = ToneGenerator(AudioManager.STREAM_MUSIC, 80)
        buildScreen()
        refreshNfcStatus()
        handleNfcIntent(intent)
    }

    private fun buildScreen() {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 28)
            setBackgroundColor(Color.rgb(12, 19, 35))
        }
        fun makeText(value: String, size: Float, color: Int = Color.WHITE) =
            TextView(this).apply {
                text = value
                textSize = size
                setTextColor(color)
            }

        page.addView(makeText("SMART PLAY", 30f))
        page.addView(makeText("COMPANION  •  NFC TAG SCANNER", 12f, Color.rgb(104, 199, 255)))
        status = makeText("Checking NFC…", 17f)
        status.setPadding(0, 24, 0, 16)
        page.addView(status)
        page.addView(Button(this).apply {
            text = "START NFC SCAN"
            setOnClickListener { startScanning() }
        })
        page.addView(Button(this).apply {
            text = "STOP SCANNING"
            setOnClickListener { stopScanning(); status.text = "Scanning stopped." }
        })
        page.addView(Button(this).apply {
            text = "CHARMANDER DEMO SOUND"
            setOnClickListener { demo("Charmander", "Fire-type encounter!") }
        })
        page.addView(Button(this).apply {
            text = "GEODUDE DEMO SOUND"
            setOnClickListener { demo("Geodude", "Rock-type encounter!") }
        })

        report = makeText(
            "No tag scanned yet. This prototype looks for ISO 15693 / NFC-V SMART Tags. " +
                "A successful read reports raw data; it does not yet identify the Pokémon.",
            15f, Color.rgb(205, 216, 231)
        )
        report.setPadding(0, 24, 0, 12)
        page.addView(report)
        page.addView(makeText(
            "HOW TO USE\n1. Turn on NFC in Android Settings.\n" +
                "2. Tap START NFC SCAN.\n3. Hold a SMART Tag against the back of your phone.\n" +
                "4. Move it slowly to find the NFC antenna.\n\n" +
                "If no tag is detected, the phone may not support NFC-V.",
            13f, Color.rgb(165, 182, 205)
        ))
        val scroll = ScrollView(this)
        scroll.addView(page)
        setContentView(scroll)
    }

    private fun refreshNfcStatus() {
        status.text = when {
            nfcAdapter == null -> "This phone does not have NFC hardware."
            nfcAdapter?.isEnabled != true -> "NFC is switched off. Enable it in Android Settings."
            else -> "NFC available. Ready to scan."
        }
    }

    private fun startScanning() {
        val adapter = nfcAdapter
        if (adapter == null) {
            status.text = "This phone does not support NFC."
            return
        }
        if (!adapter.isEnabled) {
            status.text = "Please enable NFC in Android Settings."
            return
        }
        scanActive = true
        adapter.enableReaderMode(
            this,
            { tag -> runOnUiThread { readTag(tag) } },
            NfcAdapter.FLAG_READER_NFC_V or
                NfcAdapter.FLAG_READER_SKIP_NDEF_CHECK or
                NfcAdapter.FLAG_READER_NO_PLATFORM_SOUNDS,
            Bundle().apply { putInt(NfcAdapter.EXTRA_READER_PRESENCE_CHECK_DELAY, 250) }
        )
        status.text = "SCANNING — hold a SMART Tag against the phone."
    }

    private fun stopScanning() {
        scanActive = false
        nfcAdapter?.disableReaderMode(this)
    }

    private fun readTag(tag: Tag) {
        val uid = tag.id.joinToString("") { "%02X".format(it) }
        val technologies = tag.techList.joinToString("\n")
        val nfcv = NfcV.get(tag)
        var details = "Tag UID: " + uid + "\n\nTechnologies:\n" + technologies + "\n"

        if (nfcv != null) {
            try {
                nfcv.connect()
                val sysInfo = nfcv.transceive(byteArrayOf(0x22, 0x2B) + tag.id)
                details += "\nSystem information: " +
                    sysInfo.joinToString(" ") { "%02X".format(it) }
                val dump = StringBuilder()
                for (block in 0 until 66) {
                    try {
                        val response = nfcv.transceive(byteArrayOf(0x22, 0x20, block.toByte()) + tag.id)
                        if (response.isEmpty()) {
                            dump.append(String.format(Locale.US, "%02d: empty response\n", block))
                        } else {
                            val errorFlag = response[0].toInt() and 0x01
                            val bytes = if (response.size > 1) response.copyOfRange(1, response.size) else byteArrayOf()
                            dump.append(String.format(
                                Locale.US, "%02d: %s%s\n", block,
                                if (errorFlag != 0) "ERROR " else "",
                                bytes.joinToString(" ") { "%02X".format(it) }
                            ))
                        }
                    } catch (e: Exception) {
                        dump.append(String.format(Locale.US, "%02d: read failed (%s)\n", block, e.message ?: "unknown"))
                    }
                }
                details += "\nRead-only block scan (0–65):\n" + dump
            } catch (e: Exception) {
                details += "\nNFC-V communication error: " + (e.message ?: e.javaClass.simpleName)
            } finally {
                try { nfcv.close() } catch (_: Exception) { }
            }
        } else {
            details += "\nTag detected, but Android did not expose NFC-V technology."
        }

        runOnUiThread {
            status.text = if (nfcv != null) "NFC-V TAG DETECTED" else "TAG DETECTED"
            report.text = details + "\n\nSend this report back for tag mapping."
            try { tone?.startTone(ToneGenerator.TONE_PROP_ACK, 180) } catch (_: Exception) { }
            window.decorView.setBackgroundColor(Color.rgb(25, 65, 105))
            window.decorView.postDelayed({
                window.decorView.setBackgroundColor(Color.rgb(12, 19, 35))
            }, 250)
        }
    }

    private fun demo(character: String, description: String) {
        status.text = character + " DEMO"
        report.text = description + "\n\nPlaceholder effect; tag-specific play behavior is not decoded yet."
        try { tone?.startTone(ToneGenerator.TONE_PROP_ACK, 260) } catch (_: Exception) { }
    }

    private fun handleNfcIntent(intent: Intent?) {
        if (intent?.action == NfcAdapter.ACTION_TECH_DISCOVERED) {
            @Suppress("DEPRECATION")
            val tag = intent.getParcelableExtra(NfcAdapter.EXTRA_TAG) as? Tag
            if (tag != null) readTag(tag)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNfcIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        if (scanActive) startScanning()
    }

    override fun onPause() {
        stopScanning()
        super.onPause()
    }

    override fun onDestroy() {
        tone?.release()
        super.onDestroy()
    }
}
