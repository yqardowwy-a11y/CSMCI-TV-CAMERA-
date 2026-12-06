package com.csmci.tvcamera

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class LoginActivity : AppCompatActivity() {

    companion object {
        private const val AUTHORIZED_EMAIL = "madjilissecsmci23@gmail.com"
        private const val PREFS_NAME = "csmci_auth"
        private const val KEY_LOGGED_IN = "is_logged_in"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        if (prefs.getBoolean(KEY_LOGGED_IN, false)) {
            goToStudio()
            return
        }

        setContentView(R.layout.activity_login)

        val etEmail = findViewById<EditText>(R.id.etEmail)
        val btnLogin = findViewById<Button>(R.id.btnLogin)

        btnLogin.setOnClickListener {
            val entered = etEmail.text.toString().trim().lowercase()
            if (entered == AUTHORIZED_EMAIL) {
                prefs.edit().putBoolean(KEY_LOGGED_IN, true).apply()
                goToStudio()
            } else {
                Toast.makeText(
                    this,
                    "Accès refusé : seul l'email autorisé peut accéder.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun goToStudio() {
        startActivity(Intent(this, StudioActivity::class.java))
        finish()
    }
}
