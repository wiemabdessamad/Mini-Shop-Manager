package com.example.minishopmanager

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class RegisterActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        // 🎨 Écran plein couleur
        supportActionBar?.hide()
        window.statusBarColor = ContextCompat.getColor(this, R.color.shop_primary_dark)

        val etNom = findViewById<EditText>(R.id.etNom)
        val etUsername = findViewById<EditText>(R.id.etUsername)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val etConfirm = findViewById<EditText>(R.id.etConfirm)
        val db = DBHelper(this)

        findViewById<Button>(R.id.btnRegister).setOnClickListener {
            val nom = etNom.text.toString().trim()
            val username = etUsername.text.toString().trim()
            val password = etPassword.text.toString()
            val confirm = etConfirm.text.toString()

            when {
                nom.isEmpty() -> etNom.error = "Nom obligatoire"
                username.length < 3 -> etUsername.error = "Au moins 3 caractères"
                password.length < 4 -> etPassword.error = "Au moins 4 caractères"
                password != confirm -> etConfirm.error = "Les mots de passe ne correspondent pas"
                !db.inscrire(nom, username, password) ->
                    etUsername.error = "Ce nom d'utilisateur existe déjà"
                else -> {
                    // Compte créé : connexion automatique
                    getSharedPreferences("session", MODE_PRIVATE).edit()
                        .putBoolean("logged", true)
                        .putString("username", username)
                        .putString("nom", nom)
                        .apply()

                    val intent = Intent(this, CatalogueActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                }
            }
        }

        findViewById<Button>(R.id.btnBackLogin).setOnClickListener { finish() }
    }
}