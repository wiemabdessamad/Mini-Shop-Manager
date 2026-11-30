package com.example.minishopmanager

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import android.widget.ImageView

class CatalogueActivity : AppCompatActivity() {

    private lateinit var db: DBHelper
    private lateinit var adapter: ProduitAdapter
    private lateinit var tvCount: TextView
    private lateinit var btnAdd: Button
    private var recherche = ""
    private var username = ""

    // Les identifiants des produits cochés
    private val selection = mutableSetOf<Int>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_catalogue)

        // 🎨 Barre du haut et barre d'état aux couleurs de la boutique
        supportActionBar?.setBackgroundDrawable(ColorDrawable(c(R.color.shop_primary)))
        window.statusBarColor = c(R.color.shop_primary_dark)

        db = DBHelper(this)
        tvCount = findViewById(R.id.tvCount)
        btnAdd = findViewById(R.id.btnAdd)

        // 👋 Bienvenue avec le nom de l'utilisateur
        val prefs = getSharedPreferences("session", MODE_PRIVATE)
        username = prefs.getString("username", "") ?: ""
        val nom = prefs.getString("nom", "") ?: ""
        findViewById<TextView>(R.id.tvWelcome).text = "Bienvenue, $nom 👋"

        val lv = findViewById<ListView>(R.id.lvProduits)
        val etSearch = findViewById<EditText>(R.id.etSearch)

        adapter = ProduitAdapter()
        lv.adapter = adapter
        lv.emptyView = findViewById(R.id.tvEmpty)

        // Toucher une ligne = cocher / décocher le produit
        lv.setOnItemClickListener { _, _, position, _ ->
            val idProduit = adapter.getItem(position).id
            if (!selection.add(idProduit)) selection.remove(idProduit)
            adapter.notifyDataSetChanged()
            majBouton()
        }

        // 🛒 Ajouter la sélection au panier, puis ouvrir la page Panier
        btnAdd.setOnClickListener { ajouterAuPanier() }

        // 🛒 Ouvrir le panier directement
        findViewById<TextView>(R.id.btnPanier).setOnClickListener {
            startActivity(Intent(this, PanierActivity::class.java))
        }

        findViewById<ImageButton>(R.id.btnProfile).setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                recherche = s.toString().trim()
                charger()
            }
            override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
            override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {}
        })

        charger()
    }

    private fun charger() {
        val liste = db.getProduits(recherche)
        adapter.setData(liste)
        tvCount.text = "📦 ${liste.size} produit(s)"
    }

    private fun majBouton() {
        btnAdd.text = if (selection.isEmpty()) {
            "🛒 Ajouter au panier"
        } else {
            "🛒 Ajouter au panier (${selection.size})"
        }
    }

    private fun ajouterAuPanier() {
        if (selection.isEmpty()) {
            Toast.makeText(this, "Sélectionne au moins un produit", Toast.LENGTH_SHORT).show()
            return
        }

        selection.forEach { db.ajouterAuPanier(username, it) }
        selection.clear()
        majBouton()
        adapter.notifyDataSetChanged()

        startActivity(Intent(this, PanierActivity::class.java))
    }

    // ───────────── Petits outils ─────────────
    private fun c(id: Int) = ContextCompat.getColor(this, id)
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    // ───────────── Adapter (les lignes sont construites en Kotlin) ─────────────
    inner class ProduitAdapter : BaseAdapter() {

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
            val coche = selection.contains(p.id)

            // Associer chaque produit à sa photo
            val imageRes = when (p.nom) {
                "Smartphone Android 128 Go" -> R.drawable.smartphone
                "Ordinateur portable 15,6 pouces" -> R.drawable.laptop
                "Tablette 10 pouces" -> R.drawable.tablet
                "Montre connectée" -> R.drawable.smartwatch
                "Écouteurs Bluetooth" -> R.drawable.earbuds
                "Casque gaming" -> R.drawable.headphones
                "Enceinte Bluetooth" -> R.drawable.speaker
                "Clavier mécanique" -> R.drawable.keyboard
                "Souris sans fil" -> R.drawable.mouse
                "Webcam Full HD" -> R.drawable.webcam
                "Disque dur externe 1 To" -> R.drawable.hard_drive
                "Clé USB 64 Go" -> R.drawable.usb
                "Carte mémoire microSD 128 Go" -> R.drawable.memory_card
                "Power bank 20000 mAh" -> R.drawable.powerbank
                "Chargeur rapide 25W" -> R.drawable.charger
                "Câble USB-C 1m" -> R.drawable.cable
                else -> 0
            }

            val ligne = LinearLayout(this@CatalogueActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(8), dp(10), dp(8), dp(10))
                setBackgroundColor(
                    if (coche) c(R.color.shop_primary_light)
                    else c(R.color.shop_surface)
                )
            }

            val cb = CheckBox(this@CatalogueActivity).apply {
                isChecked = coche
                isClickable = false
                isFocusable = false
                buttonTintList = ColorStateList.valueOf(c(R.color.shop_primary))
            }

            // Photo du produit
            val image = ImageView(this@CatalogueActivity).apply {
                if (imageRes != 0) {
                    setImageResource(imageRes)
                }
                scaleType = ImageView.ScaleType.CENTER_CROP
                layoutParams = LinearLayout.LayoutParams(dp(75), dp(75)).apply {
                    setMargins(dp(8), 0, dp(12), 0)
                }
            }

            // Nom du produit
            val tvNom = TextView(this@CatalogueActivity).apply {
                text = p.nom
                textSize = 15f
                setTextColor(c(R.color.shop_text))
                setPadding(dp(4), 0, dp(4), 0)
                layoutParams = LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
                )
            }

            // Prix
            val tvPrix = TextView(this@CatalogueActivity).apply {
                text = "%.2f DT".format(p.prix)
                textSize = 14f
                setTextColor(c(R.color.shop_primary))
                setTypeface(typeface, Typeface.BOLD)
            }

            ligne.addView(cb)
            ligne.addView(image)
            ligne.addView(tvNom)
            ligne.addView(tvPrix)

            return ligne
        }

        }
    }
