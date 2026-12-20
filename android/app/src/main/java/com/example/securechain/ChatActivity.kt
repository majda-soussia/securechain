package com.example.securechain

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
import org.json.JSONObject

/**
 * Questions du consommateur sur le produit.
 * Le backend envoie l'historique de la blockchain + les anomalies au LLM (Llama via Groq).
 */
class ChatActivity : AppCompatActivity() {

    private lateinit var productId: String
    private lateinit var etQuestion: EditText
    private lateinit var tvConversation: TextView
    private lateinit var progressBar: ProgressBar

    // La conversation est gardée lors d'une rotation de l'écran (Atelier 5 partie 1)
    private var conversation = ""
    private val STR_CONVERSATION = "CONVERSATION"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_chat)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        productId = intent.getStringExtra(ProductActivity.EXTRA_PRODUCT_ID) ?: ""
        val productName = intent.getStringExtra(ProductActivity.EXTRA_PRODUCT_NAME) ?: ""

        etQuestion = findViewById(R.id.etQuestion)
        tvConversation = findViewById(R.id.tvConversation)
        progressBar = findViewById(R.id.progressBar)
        findViewById<TextView>(R.id.tvProduct).text = "$productName ($productId)"

        // Les 3 questions du sujet : lambdas (Atelier 4)
        findViewById<Button>(R.id.btnQOrigin).setOnClickListener { ask(getString(R.string.q_origine)) }
        findViewById<Button>(R.id.btnQAnomalies).setOnClickListener { ask(getString(R.string.q_anomalies)) }
        findViewById<Button>(R.id.btnQSummary).setOnClickListener { ask(getString(R.string.q_resume)) }
        findViewById<Button>(R.id.btnSend).setOnClickListener(this::onSendClick)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STR_CONVERSATION, conversation)
    }

    override fun onRestoreInstanceState(savedInstanceState: Bundle) {
        super.onRestoreInstanceState(savedInstanceState)
        conversation = savedInstanceState.getString(STR_CONVERSATION, "")
        tvConversation.text = conversation
    }

    private fun onSendClick(view: View) {
        val question = etQuestion.text.toString().trim()
        if (question.isEmpty()) {
            Toast.makeText(this, "Veuillez écrire une question", Toast.LENGTH_SHORT).show()
            return
        }
        etQuestion.setText("")
        ask(question)
    }

    private fun ask(question: String) {
        addToConversation("Vous : $question")
        progressBar.visibility = View.VISIBLE

        val body = JSONObject()
        body.put("question", question)

        ApiClient.post(this, "/products/" + ApiClient.encode(productId) + "/ask", body, { json ->
            progressBar.visibility = View.GONE
            val source = if (json.getString("source").startsWith("groq")) "IA Llama (Groq)" else "mode hors-ligne"
            addToConversation("SecureChain ($source) :\n${json.getString("answer")}")
        }, { error ->
            progressBar.visibility = View.GONE
            addToConversation("$error")
        })
    }

    private fun addToConversation(text: String) {
        conversation = if (conversation.isEmpty()) text else "$conversation\n\n$text"
        tvConversation.text = conversation
    }
}
