package com.example.minishopmanager

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class PanierActivity : AppCompatActivity() {

    private lateinit var db: DBHelper
    private lateinit var adapter: PanierAdapter
    private lateinit var tvTotal: TextView
    private var username = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_panier)

        // 🎨 Barre du haut et barre d'état aux couleurs de la boutique
        supportActionBar?.setBackgroundDrawable(ColorDrawable(c(R.color.shop_primary)))
        window.statusBarColor = c(R.color.shop_primary_dark)

        db = DBHelper(this)
        username = getSharedPreferences("session", MODE_PRIVATE).getString("username", "") ?: ""
        tvTotal = findViewById(R.id.tvTotal)

        val lv = findViewById<ListView>(R.id.lvPanier)
        adapter = PanierAdapter()
        lv.adapter = adapter
        lv.emptyView = findViewById(R.id.tvEmpty)

        findViewById<Button>(R.id.btnRetour).setOnClickListener { finish() }

        findViewById<Button>(R.id.btnVider).setOnClickListener {
            if (adapter.count == 0) {
                Toast.makeText(this, "Le panier est déjà vide", Toast.LENGTH_SHORT).show()
            } else {
                AlertDialog.Builder(this)
                    .setTitle("Vider le panier ?")
                    .setMessage("Tous les produits seront retirés.")
                    .setPositiveButton("Vider") { _, _ ->
                        db.viderPanier(username)
                        charger()
                    }
                    .setNegativeButton("Annuler", null)
                    .show()
            }
        }

        charger()
    }

    private fun charger() {
        val liste = db.getPanier(username)
        adapter.setData(liste)
        tvTotal.text = "💰 Total : %.2f DT".format(liste.sumOf { it.prix })
    }

    // ───────────── Petits outils ─────────────
    private fun c(id: Int) = ContextCompat.getColor(this, id)
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    // ───────────── Adapter du panier ─────────────
    inner class PanierAdapter : BaseAdapter() {

        private var data: List<Produit> = emptyList()

        fun setData(newData: List<Produit>) {
            data = newData
            notifyDataSetChanged()
        }

        override fun getCount() = data.size
        override fun getItem(position: Int) = data[position]
        override fun getItemId(position: Int) = data[position].id.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val p = getItem(position)

            val ligne = LinearLayout(this@PanierActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(4), dp(12), dp(4), dp(12))
            }

            val tvNom = TextView(this@PanierActivity).apply {
                text = p.nom
                textSize = 16f
                setTextColor(c(R.color.shop_text))
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }

            val tvPrix = TextView(this@PanierActivity).apply {
                text = "%.2f DT".format(p.prix)
                textSize = 16f
                setTextColor(c(R.color.shop_primary))
                setTypeface(typeface, Typeface.BOLD)
                setPadding(dp(8), 0, dp(12), 0)
            }

            val btnRetirer = Button(this@PanierActivity).apply {
                text = "Retirer"
                isAllCaps = false
                isFocusable = false
                background = GradientDrawable().apply {
                    cornerRadius = dp(10).toFloat()
                    setColor(c(R.color.shop_danger))
                }
                setTextColor(Color.WHITE)
                minHeight = 0
                minimumHeight = 0
                setPadding(dp(14), dp(6), dp(14), dp(6))
                setOnClickListener {
                    db.retirerDuPanier(username, p.id)
                    charger()
                }
            }

            ligne.addView(tvNom)
            ligne.addView(tvPrix)
            ligne.addView(btnRetirer)
            return ligne
        }
    }
}