package com.example.securechain

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions

class MainActivity : AppCompatActivity() {

    private lateinit var etProductId: EditText
    private lateinit var tvServer: TextView

    // Lanceur d'activité (Atelier « Les intents ») : ouvre la caméra et reçoit le contenu du QR code
    private val scanLauncher: ActivityResultLauncher<ScanOptions> =
        registerForActivityResult(ScanContract()) { result ->
            if (result.contents == null) {
                Toast.makeText(this, "Scan annulé", Toast.LENGTH_SHORT).show()
            } else {
                openProduct(parseProductId(result.contents))
            }
        }

    companion object {
        // Le QR code contient "securechain:PRD-001" -> on garde "PRD-001"
        fun parseProductId(contents: String): String {
            val text = contents.trim()
            return when {
                text.startsWith("securechain:", ignoreCase = true) -> text.substringAfter(":").trim()
                text.contains("/products/") -> text.substringAfter("/products/").substringBefore("/")
                else -> text
            }
        }

        fun scanOptions(): ScanOptions {
            val options = ScanOptions()
            options.setDesiredBarcodeFormats(ScanOptions.QR_CODE)
            options.setPrompt("Placez le QR code du produit dans le cadre")
            options.setBeepEnabled(true)
            options.setOrientationLocked(false)
            return options
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        etProductId = findViewById(R.id.etProductId)
        tvServer = findViewById(R.id.tvServer)

        // Écouteurs : références de méthodes (la technique recommandée dans l'Atelier 4)
        findViewById<Button>(R.id.btnScan).setOnClickListener(this::onScanClick)
        findViewById<Button>(R.id.btnVerify).setOnClickListener(this::onVerifyClick)
        findViewById<Button>(R.id.btnHistory).setOnClickListener(this::onHistoryClick)
        findViewById<Button>(R.id.btnActors).setOnClickListener(this::onActorsClick)
        findViewById<Button>(R.id.btnSettings).setOnClickListener(this::onSettingsClick)
    }

    override fun onResume() {
        super.onResume()
        val url = SettingsActivity.getServerUrl(this)
        tvServer.text = if (url.isEmpty()) "Serveur : non configuré" else "Serveur : $url"
    }

    private fun onScanClick(view: View) {
        scanLauncher.launch(scanOptions())
    }

    private fun onVerifyClick(view: View) {
        val id = etProductId.text.toString().trim()
        if (id.isEmpty()) {
            Toast.makeText(this, "Veuillez entrer un identifiant", Toast.LENGTH_SHORT).show()
            return
        }
        openProduct(parseProductId(id))
    }

    private fun onHistoryClick(view: View) {
        startActivity(Intent(this, HistoryActivity::class.java))
    }

    private fun onActorsClick(view: View) {
        startActivity(Intent(this, AddStepActivity::class.java))
    }

    private fun onSettingsClick(view: View) {
        startActivity(Intent(this, SettingsActivity::class.java))
    }

    // Intent explicite avec une donnée en extra (Atelier 5 - Les intents)
    private fun openProduct(productId: String) {
        val intent = Intent(this, ProductActivity::class.java)
        intent.putExtra(ProductActivity.EXTRA_PRODUCT_ID, productId)
        startActivity(intent)
    }
}
