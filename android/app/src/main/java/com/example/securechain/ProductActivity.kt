package com.example.securechain

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Fiche d'un produit : statut d'authenticité, historique lu dans la blockchain
 * et anomalies détectées par le backend.
 */
class ProductActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_PRODUCT_ID = "product_id"
        const val EXTRA_PRODUCT_NAME = "product_name"

        fun formatDate(timestamp: Long): String =
            SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE).format(Date(timestamp * 1000))
    }

    private lateinit var productId: String
    private var productName = ""

    private lateinit var progressBar: ProgressBar
    private lateinit var tvStatus: TextView
    private lateinit var tvName: TextView
    private lateinit var tvInfo: TextView
    private lateinit var tvStepsTitle: TextView
    private lateinit var stepsContainer: LinearLayout
    private lateinit var tvAnomaliesTitle: TextView
    private lateinit var tvAnomalies: TextView
    private lateinit var btnAsk: Button
    private lateinit var btnReport: Button

    private lateinit var myDb: HistoryDbHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_product)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Donnée reçue avec l'intent (putExtra dans MainActivity)
        productId = intent.getStringExtra(EXTRA_PRODUCT_ID) ?: ""
        myDb = HistoryDbHelper(this)

        progressBar = findViewById(R.id.progressBar)
        tvStatus = findViewById(R.id.tvStatus)
        tvName = findViewById(R.id.tvName)
        tvInfo = findViewById(R.id.tvInfo)
        tvStepsTitle = findViewById(R.id.tvStepsTitle)
        stepsContainer = findViewById(R.id.stepsContainer)
        tvAnomaliesTitle = findViewById(R.id.tvAnomaliesTitle)
        tvAnomalies = findViewById(R.id.tvAnomalies)
        btnAsk = findViewById(R.id.btnAsk)
        btnReport = findViewById(R.id.btnReport)

        btnAsk.setOnClickListener(this::onAskClick)
        btnReport.setOnClickListener(this::onReportClick)

        // savedInstanceState == null : vrai premier affichage (pas une rotation de l'écran),
        // on n'ajoute le scan à l'historique qu'une seule fois (Atelier 5 partie 1).
        loadProduct(saveInHistory = savedInstanceState == null)
    }

    private fun loadProduct(saveInHistory: Boolean) {
        progressBar.visibility = View.VISIBLE
        btnAsk.visibility = View.GONE
        btnReport.visibility = View.GONE

        ApiClient.get(this, "/products/" + ApiClient.encode(productId), { json ->
            progressBar.visibility = View.GONE
            showProduct(json)
            if (saveInHistory) {
                myDb.insertData(productId, productName, json.getString("status"), formatDate(System.currentTimeMillis() / 1000))
            }
        }, { error ->
            progressBar.visibility = View.GONE
            tvStatus.text = "Erreur"
            tvStatus.setBackgroundColor(ContextCompat.getColor(this, R.color.text_secondary))
            showMessage("Erreur", error)
        })
    }

    private fun showProduct(json: JSONObject) {
        val status = json.getString("status")
        showStatus(status)

        if (!json.getBoolean("found")) {
            tvName.text = productId
            tvInfo.text = json.getString("message")
            tvStepsTitle.visibility = View.GONE
            tvAnomaliesTitle.visibility = View.GONE
            tvAnomalies.visibility = View.GONE
            productName = "Produit inconnu"
            return
        }

        productName = json.getString("name")
        tvName.text = productName
        tvInfo.text = "Identifiant : ${json.getString("id")}\n" +
                "Fabricant : ${json.getString("manufacturer")}\n" +
                "Origine : ${json.getString("origin")}\n" +
                "Enregistré dans la blockchain le ${formatDate(json.getLong("created_at"))}"

        // Une vue item_step.xml par étape de la chaîne d'approvisionnement
        stepsContainer.removeAllViews()
        val steps = json.getJSONArray("steps")
        for (i in 0 until steps.length()) {
            val step = steps.getJSONObject(i)
            val item = layoutInflater.inflate(R.layout.item_step, stepsContainer, false)
            item.findViewById<TextView>(R.id.tvStepNumber).text = (i + 1).toString()
            item.findViewById<TextView>(R.id.tvStepRole).text = step.getString("role")
            item.findViewById<TextView>(R.id.tvStepActor).text =
                "${step.getString("actor_name")} — ${step.getString("location")}"
            item.findViewById<TextView>(R.id.tvStepDate).text = formatDate(step.getLong("event_time"))
            item.findViewById<TextView>(R.id.tvStepDescription).text = step.getString("description")
            item.findViewById<TextView>(R.id.tvStepRecordedBy).text =
                "Signé par ${step.getString("recorded_by").take(10)}…"
            stepsContainer.addView(item)
        }
        if (steps.length() == 0) {
            val empty = TextView(this)
            empty.text = "Aucune étape enregistrée."
            stepsContainer.addView(empty)
        }

        val anomalies = json.getJSONArray("anomalies")
        if (anomalies.length() == 0) {
            tvAnomalies.text = "Aucune anomalie : le parcours est complet et cohérent."
        } else {
            val buffer = StringBuilder()
            for (i in 0 until anomalies.length()) {
                val a = anomalies.getJSONObject(i)
                val icon = if (a.getString("severity") == "faible") "[Info]" else "[Attention]"
                buffer.append("$icon ${a.getString("message")}\n")
            }
            tvAnomalies.text = buffer.toString().trim()
        }

        btnAsk.visibility = View.VISIBLE
        btnReport.visibility = View.VISIBLE
    }

    private fun showStatus(status: String) {
        val (text, color) = when (status) {
            "AUTHENTIQUE" -> "PRODUIT AUTHENTIQUE" to R.color.status_ok
            "INCOMPLET" -> "AUTHENTIQUE — PARCOURS INCOMPLET" to R.color.status_incomplete
            "A_VERIFIER" -> "ANOMALIES DÉTECTÉES — À VÉRIFIER" to R.color.status_warning
            else -> "PRODUIT INCONNU — CONTREFAÇON POSSIBLE" to R.color.status_unknown
        }
        tvStatus.text = text
        tvStatus.setBackgroundColor(ContextCompat.getColor(this, color))
    }

    private fun onAskClick(view: View) {
        val intent = Intent(this, ChatActivity::class.java)
        intent.putExtra(EXTRA_PRODUCT_ID, productId)
        intent.putExtra(EXTRA_PRODUCT_NAME, productName)
        startActivity(intent)
    }

    private fun onReportClick(view: View) {
        val intent = Intent(this, ReportActivity::class.java)
        intent.putExtra(EXTRA_PRODUCT_ID, productId)
        intent.putExtra(EXTRA_PRODUCT_NAME, productName)
        startActivity(intent)
    }

    private fun showMessage(title: String, message: String) {
        val builder = AlertDialog.Builder(this)
        builder.setCancelable(true)
        builder.setTitle(title)
        builder.setMessage(message)
        builder.setPositiveButton("OK", null)
        builder.show()
    }
}
