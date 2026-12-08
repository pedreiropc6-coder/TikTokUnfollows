package com.example.tiktokunfollow

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var tvStatus: TextView
    private lateinit var etMaxLimit: EditText
    private lateinit var etDelayMs: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvStatus = findViewById(R.id.tvStatus)
        etMaxLimit = findViewById(R.id.etMaxLimit)
        etDelayMs = findViewById(R.id.etDelayMs)

        etMaxLimit.setText(ServicePrefs.getMaxLimit(this).toString())
        etDelayMs.setText(ServicePrefs.getDelayMs(this).toString())

        findViewById<Button>(R.id.btnOpenAccessibility).setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        findViewById<Button>(R.id.btnShowFloating).setOnClickListener {
            if (!isAccessibilityServiceEnabled()) {
                Toast.makeText(this, "Ative o serviço de acessibilidade primeiro", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            sendBroadcast(Intent(TikTokUnfollowService.ACTION_SHOW_OVERLAY))
            Toast.makeText(this, "Botão flutuante exibido", Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.btnSaveConfig).setOnClickListener {
            val limit = etMaxLimit.text.toString().toIntOrNull()
            val delay = etDelayMs.text.toString().toLongOrNull()

            if (limit == null || limit !in 1..30) {
                etMaxLimit.error = "Digite um limite entre 1 e 30"
                return@setOnClickListener
            }
            if (delay == null || delay < 3000L) {
                etDelayMs.error = "Use um intervalo de pelo menos 3000 ms"
                return@setOnClickListener
            }

            ServicePrefs.save(this, limit, delay)
            Toast.makeText(this, "Configurações salvas", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onResume() {
        super.onResume()
        val enabled = isAccessibilityServiceEnabled()
        tvStatus.text = if (enabled) {
            "Serviço de Acessibilidade: Ativo"
        } else {
            "Serviço de Acessibilidade: Desativado"
        }
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val am = getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
        val enabledServices = am.getEnabledAccessibilityServiceList(
            AccessibilityServiceInfo.FEEDBACK_ALL_MASK
        )
        return enabledServices.any {
            it.resolveInfo.serviceInfo.packageName == packageName &&
                it.resolveInfo.serviceInfo.name == TikTokUnfollowService::class.java.name
        }
    }
}
