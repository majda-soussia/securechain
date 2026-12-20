package com.example.securechain

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Communication avec le backend FastAPI (HTTP + JSON).
 *
 * Android interdit le réseau sur le thread principal : chaque requête est faite
 * dans un Thread, puis le résultat est renvoyé à l'activité avec runOnUiThread
 * (on peut alors modifier les vues).
 */
object ApiClient {

    fun get(activity: Activity, path: String,
            onSuccess: (JSONObject) -> Unit, onError: (String) -> Unit) {
        request(activity, "GET", path, null, onSuccess, onError)
    }

    fun post(activity: Activity, path: String, body: JSONObject,
             onSuccess: (JSONObject) -> Unit, onError: (String) -> Unit) {
        request(activity, "POST", path, body, onSuccess, onError)
    }

    // Télécharge une image (le QR code d'un produit)
    fun getBitmap(activity: Activity, path: String,
                  onSuccess: (Bitmap) -> Unit, onError: (String) -> Unit) {
        Thread {
            try {
                val connection = openConnection(activity, "GET", path)
                val code = connection.responseCode
                val bitmap = if (code in 200..299) BitmapFactory.decodeStream(connection.inputStream) else null
                connection.disconnect()
                activity.runOnUiThread {
                    if (bitmap != null) onSuccess(bitmap) else onError("Erreur $code")
                }
            } catch (e: Exception) {
                activity.runOnUiThread { onError(networkError(e)) }
            }
        }.start()
    }

    private fun request(activity: Activity, method: String, path: String, body: JSONObject?,
                        onSuccess: (JSONObject) -> Unit, onError: (String) -> Unit) {
        Thread {
            try {
                val connection = openConnection(activity, method, path)
                if (body != null) {
                    connection.doOutput = true
                    connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                }

                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
                connection.disconnect()

                if (code in 200..299) {
                    val json = JSONObject(text)
                    activity.runOnUiThread { onSuccess(json) }
                } else {
                    val message = extractError(text, code)
                    activity.runOnUiThread { onError(message) }
                }
            } catch (e: Exception) {
                activity.runOnUiThread { onError(networkError(e)) }
            }
        }.start()
    }

    private fun openConnection(activity: Activity, method: String, path: String): HttpURLConnection {
        val url = URL(SettingsActivity.getServerUrl(activity) + path)
        val connection = url.openConnection() as HttpURLConnection
        connection.requestMethod = method
        connection.connectTimeout = 15000
        connection.readTimeout = 90000   // le LLM et Render (réveil) peuvent prendre du temps
        connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
        connection.setRequestProperty("Accept", "application/json")
        connection.setRequestProperty("X-Actor-Key", SettingsActivity.getActorKey(activity))
        return connection
    }

    // FastAPI renvoie les erreurs sous la forme {"detail": "..."}
    private fun extractError(text: String, code: Int): String {
        return try {
            val detail = JSONObject(text).opt("detail")
            if (detail is String) detail else "Erreur $code : données invalides"
        } catch (e: Exception) {
            "Erreur $code"
        }
    }

    private fun networkError(e: Exception): String {
        return "Serveur injoignable. Vérifiez l'adresse dans Paramètres " +
                "et que le téléphone est sur le même Wi-Fi que le PC.\n(${e.javaClass.simpleName})"
    }

    // Encode l'identifiant pour l'utiliser dans une URL (espaces, accents...)
    fun encode(productId: String): String =
        java.net.URLEncoder.encode(productId, "UTF-8").replace("+", "%20")
}
