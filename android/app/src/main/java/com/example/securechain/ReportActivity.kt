package com.example.securechain

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.io.FileOutputStream
import java.io.IOException

/**
 * Rapport explicatif de traçabilité généré par le LLM.
 * Il peut être sauvegardé dans un fichier (Atelier 5 partie 2)
 * ou partagé avec un intent implicite (Atelier 5 - Les intents).
 */
class ReportActivity : AppCompatActivity() {

    private lateinit var productId: String
    private lateinit var tvReport: TextView
    private lateinit var tvSource: TextView
    private lateinit var progressBar: ProgressBar
    private var report = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_report)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        productId = intent.getStringExtra(ProductActivity.EXTRA_PRODUCT_ID) ?: ""
        tvReport = findViewById(R.id.tvReport)
        tvSource = findViewById(R.id.tvSource)
        progressBar = findViewById(R.id.progressBar)

        findViewById<Button>(R.id.btnSave).setOnClickListener(this::onSaveClick)
        findViewById<Button>(R.id.btnShare).setOnClickListener(this::onShareClick)
        findViewById<Button>(R.id.btnRegenerate).setOnClickListener { loadReport() }

        loadReport()
    }

    private fun loadReport() {
        progressBar.visibility = View.VISIBLE
        tvReport.text = "Génération du rapport par l'IA…"
        ApiClient.get(this, "/products/" + ApiClient.encode(productId) + "/report", { json ->
            progressBar.visibility = View.GONE
            report = json.getString("report")
            tvReport.text = report
            tvSource.text = if (json.getString("source").startsWith("groq"))
                "Rapport rédigé par l'IA Llama (Groq) à partir des données de la blockchain"
            else
                "Rapport généré hors-ligne à partir des données de la blockchain"
        }, { error ->
            progressBar.visibility = View.GONE
            tvReport.text = "$error"
        })
    }

    // Sauvegarde dans un fichier privé de l'application : /data/data/<package>/files/
    private fun onSaveClick(view: View) {
        if (report.isEmpty()) {
            Toast.makeText(this, "Le rapport n'est pas encore prêt.", Toast.LENGTH_SHORT).show()
            return
        }
        val filename = "rapport_$productId.txt"
        try {
            val fos: FileOutputStream = openFileOutput(filename, MODE_PRIVATE)
            fos.write(report.toByteArray())
            fos.close()
            Toast.makeText(this, "Rapport sauvegardé dans $filename", Toast.LENGTH_LONG).show()
        } catch (e: IOException) {
            e.printStackTrace()
            Toast.makeText(this, "Erreur lors de la sauvegarde du fichier.", Toast.LENGTH_SHORT).show()
        }
    }

    // Intent implicite : Android propose Gmail, WhatsApp, Messages...
    private fun onShareClick(view: View) {
        if (report.isEmpty()) {
            Toast.makeText(this, "Le rapport n'est pas encore prêt.", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(Intent.ACTION_SEND)
        intent.type = "text/plain"
        intent.putExtra(Intent.EXTRA_SUBJECT, "Rapport de traçabilité SecureChain - $productId")
        intent.putExtra(Intent.EXTRA_TEXT, report)
        startActivity(Intent.createChooser(intent, "Partager le rapport avec…"))
    }
}
