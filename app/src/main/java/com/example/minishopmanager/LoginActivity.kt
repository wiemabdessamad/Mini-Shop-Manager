package com.example.minishopmanager

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class LoginActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("session", MODE_PRIVATE)

        // Déjà connecté (avec un vrai nom) ? On saute directement au catalogue
        val dejaConnecte = prefs.getBoolean("logged", false) &&
                !prefs.getString("nom", null).isNullOrEmpty()
        if (dejaConnecte) {
            allerAuCatalogue()
            return
        }

        setContentView(R.layout.activity_login)

        // 🎨 Écran plein couleur
        supportActionBar?.hide()
        window.statusBarColor = ContextCompat.getColor(this, R.color.shop_primary_dark)

        val etUsername = findViewById<EditText>(R.id.etUsername)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val btnLogin = findViewById<Button>(R.id.btnLogin)
        val btnRegister = findViewById<Button>(R.id.btnRegister)
        val db = DBHelper(this)

        btnLogin.setOnClickListener {
            val username = etUsername.text.toString().trim()
            val password = etPassword.text.toString()

            val nomComplet = db.verifierLogin(username, password)
            if (nomComplet != null) {
                prefs.edit()
                    .putBoolean("logged", true)
                    .putString("username", username)
                    .putString("nom", nomComplet)
                    .apply()
                allerAuCatalogue()
            } else {
                etPassword.error = "Identifiants incorrects"
            }
        }

        btnRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun allerAuCatalogue() {
        startActivity(Intent(this, CatalogueActivity::class.java))
        finish() // empêche le retour vers Login avec le bouton Back
    }
}