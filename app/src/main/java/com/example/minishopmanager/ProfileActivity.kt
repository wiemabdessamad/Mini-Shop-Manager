package com.example.minishopmanager

import android.content.Intent
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class ProfileActivity : AppCompatActivity() {

    private fun c(id: Int) = ContextCompat.getColor(this, id)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        // 🎨 Barre du haut et barre d'état aux couleurs de la boutique
        supportActionBar?.setBackgroundDrawable(ColorDrawable(c(R.color.shop_primary)))
        window.statusBarColor = c(R.color.shop_primary_dark)

        val prefs = getSharedPreferences("session", MODE_PRIVATE)
        val username = prefs.getString("nom", "Utilisateur") ?: "Utilisateur"

        // Avatar : initiale dans un cercle coloré avec un contour accent
        val tvAvatar = findViewById<TextView>(R.id.tvAvatar)
        tvAvatar.text = username.first().uppercase()
        tvAvatar.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(c(R.color.shop_primary))
            setStroke((4 * resources.displayMetrics.density).toInt(), c(R.color.shop_accent))
        }

        findViewById<TextView>(R.id.tvUsername).text = username

        // 📊 Statistiques basées sur les prix
        val liste = DBHelper(this).getProduits()
        val moyenne = if (liste.isEmpty()) 0.0 else liste.sumOf { it.prix } / liste.size
        val plusCher = liste.maxByOrNull { it.prix }
        val moinsCher = liste.minByOrNull { it.prix }

        findViewById<TextView>(R.id.tvProductCount).text = "📦 Produits : ${liste.size}"
        findViewById<TextView>(R.id.tvAvgPrice).text =
            "💰 Prix moyen : ${"%.2f".format(moyenne)} DT"
        findViewById<TextView>(R.id.tvMaxPrice).text =
            if (plusCher != null) "⭐ Le plus cher : ${plusCher.nom} (${"%.2f".format(plusCher.prix)} DT)"
            else "⭐ Le plus cher : —"
        findViewById<TextView>(R.id.tvMinPrice).text =
            if (moinsCher != null) "🏷️ Le moins cher : ${moinsCher.nom} (${"%.2f".format(moinsCher.prix)} DT)"
            else "🏷️ Le moins cher : —"

        findViewById<Button>(R.id.btnBack).setOnClickListener { finish() }

        findViewById<Button>(R.id.btnLogout).setOnClickListener {
            prefs.edit().clear().apply()
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
        }
    }
}