package com.example.securechain

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

/** Liste des produits scannés, lue dans la base SQLite locale. */
class HistoryActivity : AppCompatActivity() {

    private lateinit var myDb: HistoryDbHelper
    private lateinit var listHistory: ListView
    private lateinit var tvEmpty: TextView

    // Identifiants des produits, dans le même ordre que les lignes de la liste
    private val productIds = ArrayList<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_history)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        myDb = HistoryDbHelper(this)
        listHistory = findViewById(R.id.listHistory)
        tvEmpty = findViewById(R.id.tvEmpty)

        // Clic sur une ligne : on rouvre la fiche du produit
        listHistory.setOnItemClickListener { _, _, position, _ ->
            val intent = Intent(this, ProductActivity::class.java)
            intent.putExtra(ProductActivity.EXTRA_PRODUCT_ID, productIds[position])
            startActivity(intent)
        }

        findViewById<Button>(R.id.btnClearHistory).setOnClickListener(this::onClearClick)
    }

    override fun onResume() {
        super.onResume()
        showHistory()
    }

    private fun showHistory() {
        val lines = ArrayList<String>()
        productIds.clear()

        val res = myDb.getAllData()
        while (res.moveToNext()) {
            productIds.add(res.getString(1))
            lines.add("${res.getString(1)} — ${res.getString(2)}\n${statusLabel(res.getString(3))} • ${res.getString(4)}")
        }
        res.close()

        listHistory.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, lines)
        tvEmpty.visibility = if (lines.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun statusLabel(status: String): String = when (status) {
        "AUTHENTIQUE" -> "Authentique"
        "INCOMPLET" -> "Parcours incomplet"
        "A_VERIFIER" -> "À vérifier"
        else -> "Inconnu"
    }

    private fun onClearClick(view: View) {
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Effacer l'historique")
        builder.setMessage("Voulez-vous vraiment supprimer tout l'historique des scans ?")
        builder.setPositiveButton("Oui") { _, _ ->
            val deleted = myDb.deleteAll()
            Toast.makeText(this, "$deleted scan(s) supprimé(s)", Toast.LENGTH_SHORT).show()
            showHistory()
        }
        builder.setNegativeButton("Non", null)
        builder.show()
    }
}
