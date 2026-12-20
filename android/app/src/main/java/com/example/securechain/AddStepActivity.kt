package com.example.securechain

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import org.json.JSONObject

/**
 * Espace des acteurs de la chaîne (fabricant, fournisseur, transporteur, distributeur) :
 * enregistrer un produit et ajouter chaque étape dans la blockchain.
 * Le backend vérifie la clé acteur (Paramètres) avant d'écrire.
 */
class AddStepActivity : AppCompatActivity() {

    private lateinit var etNewId: EditText
    private lateinit var etNewName: EditText
    private lateinit var etNewManufacturer: EditText
    private lateinit var etNewOrigin: EditText
    private lateinit var imgQr: ImageView

    private lateinit var etStepProductId: EditText
    private lateinit var spinnerRole: Spinner
    private lateinit var etActor: EditText
    private lateinit var etLocation: EditText
    private lateinit var etDescription: EditText
    private lateinit var progressBar: ProgressBar

    // Scanner le QR code pour remplir l'identifiant du produit
    private val scanLauncher: ActivityResultLauncher<ScanOptions> =
        registerForActivityResult(ScanContract()) { result ->
            if (result.contents != null) {
                etStepProductId.setText(MainActivity.parseProductId(result.contents))
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_add_step)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        etNewId = findViewById(R.id.etNewId)
        etNewName = findViewById(R.id.etNewName)
        etNewManufacturer = findViewById(R.id.etNewManufacturer)
        etNewOrigin = findViewById(R.id.etNewOrigin)
        imgQr = findViewById(R.id.imgQr)

        etStepProductId = findViewById(R.id.etStepProductId)
        spinnerRole = findViewById(R.id.spinnerRole)
        etActor = findViewById(R.id.etActor)
        etLocation = findViewById(R.id.etLocation)
        etDescription = findViewById(R.id.etDescription)
        progressBar = findViewById(R.id.progressBar)

        findViewById<Button>(R.id.btnRegisterProduct).setOnClickListener(this::onRegisterProductClick)
        findViewById<Button>(R.id.btnShowQr).setOnClickListener(this::onShowQrClick)
        findViewById<Button>(R.id.btnScanStep).setOnClickListener {
            scanLauncher.launch(MainActivity.scanOptions())
        }
        findViewById<Button>(R.id.btnAddStep).setOnClickListener(this::onAddStepClick)
    }

    // ------------------------------------------------------- nouveau produit

    private fun onRegisterProductClick(view: View) {
        val id = etNewId.text.toString().trim()
        val name = etNewName.text.toString().trim()
        val manufacturer = etNewManufacturer.text.toString().trim()
        val origin = etNewOrigin.text.toString().trim()

        if (id.isEmpty() || name.isEmpty() || manufacturer.isEmpty() || origin.isEmpty()) {
            Toast.makeText(this, "Informations manquantes !", Toast.LENGTH_SHORT).show()
            return
        }

        val body = JSONObject()
        body.put("id", id)
        body.put("name", name)
        body.put("manufacturer", manufacturer)
        body.put("origin", origin)

        progressBar.visibility = View.VISIBLE
        ApiClient.post(this, "/products", body, { json ->
            progressBar.visibility = View.GONE
            showMessage("Produit enregistré",
                "${json.getString("message")}\n\nTransaction :\n${json.getString("tx_hash")}\n\n" +
                        "Ajoutez maintenant l'étape « Fabricant » ci-dessous.")
            etStepProductId.setText(id)
            loadQrCode(id)
        }, { error ->
            progressBar.visibility = View.GONE
            showMessage("Erreur", error)
        })
    }

    private fun onShowQrClick(view: View) {
        val id = etNewId.text.toString().trim()
        if (id.isEmpty()) {
            Toast.makeText(this, "Entrez l'identifiant du produit", Toast.LENGTH_SHORT).show()
            return
        }
        loadQrCode(id)
    }

    private fun loadQrCode(productId: String) {
        ApiClient.getBitmap(this, "/products/" + ApiClient.encode(productId) + "/qrcode", { bitmap ->
            imgQr.setImageBitmap(bitmap)
            imgQr.visibility = View.VISIBLE
        }, { error ->
            Toast.makeText(this, error, Toast.LENGTH_LONG).show()
        })
    }

    // -------------------------------------------------------- nouvelle étape

    private fun onAddStepClick(view: View) {
        val productId = MainActivity.parseProductId(etStepProductId.text.toString())
        val actor = etActor.text.toString().trim()
        val location = etLocation.text.toString().trim()
        val description = etDescription.text.toString().trim()

        if (productId.isEmpty() || actor.isEmpty() || location.isEmpty() || description.isEmpty()) {
            Toast.makeText(this, "Informations manquantes !", Toast.LENGTH_SHORT).show()
            return
        }

        val body = JSONObject()
        body.put("role", spinnerRole.selectedItemPosition)   // 0=Fabricant ... 3=Distributeur
        body.put("actor_name", actor)
        body.put("location", location)
        body.put("description", description)
        body.put("event_time", System.currentTimeMillis() / 1000)

        progressBar.visibility = View.VISIBLE
        ApiClient.post(this, "/products/" + ApiClient.encode(productId) + "/steps", body, { json ->
            progressBar.visibility = View.GONE
            showMessage("Étape enregistrée",
                "${json.getString("message")}\n\nTransaction :\n${json.getString("tx_hash")}")
            etActor.setText("")
            etLocation.setText("")
            etDescription.setText("")
        }, { error ->
            progressBar.visibility = View.GONE
            showMessage("Erreur", error)
        })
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
