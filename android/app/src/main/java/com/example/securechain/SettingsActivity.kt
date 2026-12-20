package com.example.securechain

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

/**
 * Paramètres de l'application, sauvegardés avec les préférences partagées
 * (SharedPreferences, Atelier 5 partie 1) : ils restent après la fermeture de l'appli.
 */
class SettingsActivity : AppCompatActivity() {

    companion object {
        const val STR_URL = "SERVER_URL"
        const val STR_ACTOR_KEY = "ACTOR_KEY"
        const val DEFAULT_URL = "http://192.168.1.10:8000"
        const val DEFAULT_ACTOR_KEY = "securechain2026"

        private fun prefs(context: Context): SharedPreferences =
            context.getSharedPreferences(context.getString(R.string.fichier_parametres), Context.MODE_PRIVATE)

        fun getServerUrl(context: Context): String =
            (prefs(context).getString(STR_URL, DEFAULT_URL) ?: DEFAULT_URL).trim().trimEnd('/')

        fun getActorKey(context: Context): String =
            prefs(context).getString(STR_ACTOR_KEY, DEFAULT_ACTOR_KEY) ?: DEFAULT_ACTOR_KEY
    }

    private lateinit var sharedpreferences: SharedPreferences
    private lateinit var etServerUrl: EditText
    private lateinit var etActorKey: EditText
    private lateinit var tvTestResult: TextView
    private lateinit var progressBar: ProgressBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_settings)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        etServerUrl = findViewById(R.id.etServerUrl)
        etActorKey = findViewById(R.id.etActorKey)
        tvTestResult = findViewById(R.id.tvTestResult)
        progressBar = findViewById(R.id.progressBar)
        sharedpreferences = prefs(this)

        // Récupérer les valeurs sauvegardées
        etServerUrl.setText(getServerUrl(this))
        etActorKey.setText(getActorKey(this))

        findViewById<Button>(R.id.btnSaveSettings).setOnClickListener(this::onSaveClick)
        findViewById<Button>(R.id.btnTest).setOnClickListener(this::onTestClick)
    }

    private fun onSaveClick(view: View) {
        if (save()) {
            Toast.makeText(this, "Paramètres sauvegardés avec succès !", Toast.LENGTH_SHORT).show()
        }
    }

    private fun save(): Boolean {
        val url = etServerUrl.text.toString().trim()
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            Toast.makeText(this, "L'adresse doit commencer par http:// ou https://", Toast.LENGTH_LONG).show()
            return false
        }
        val editor = sharedpreferences.edit()
        editor.putString(STR_URL, url)
        editor.putString(STR_ACTOR_KEY, etActorKey.text.toString().trim())
        editor.commit()
        return true
    }

    private fun onTestClick(view: View) {
        if (!save()) return
        progressBar.visibility = View.VISIBLE
        tvTestResult.text = "Connexion à ${getServerUrl(this)}…\n(un serveur Render endormi peut mettre ~1 minute à répondre)"

        ApiClient.get(this, "/", { json ->
            progressBar.visibility = View.GONE
            val chain = json.getJSONObject("blockchain")
            tvTestResult.text = "Connecté !\n" +
                    "Blockchain : ${chain.getString("mode")} (chain id ${chain.get("chain_id")})\n" +
                    "Contrat : ${chain.getString("contract_address")}\n" +
                    "Bloc actuel : ${chain.get("block_number")}\n" +
                    "LLM : ${json.getString("llm")}"
        }, { error ->
            progressBar.visibility = View.GONE
            tvTestResult.text = "$error"
        })
    }
}
