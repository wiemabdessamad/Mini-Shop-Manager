package com.example.minishopmanager

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONObject

// La "fiche produit" : juste un nom et un prix
data class Produit(
    val id: Int = 0,
    val nom: String,
    val prix: Double
)

class DBHelper(private val context: Context) :
    SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    companion object {
        const val DB_NAME = "shop.db"
        const val DB_VERSION = 5   // ← 5 : ajout de la table panier

        const val TABLE_PRODUITS = "produits"
        const val COL_ID = "id"
        const val COL_NOM = "nom"
        const val COL_PRIX = "prix"

        const val TABLE_USERS = "utilisateurs"
        const val COL_FULLNAME = "nom_complet"
        const val COL_USERNAME = "username"
        const val COL_PASSWORD = "password"

        const val TABLE_PANIER = "panier"
        const val COL_PRODUIT_ID = "produit_id"
    }

    // 🏗️ Appelé une seule fois : étagères + remplissage
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE $TABLE_PRODUITS (" +
                    "$COL_ID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "$COL_NOM TEXT NOT NULL, " +
                    "$COL_PRIX REAL NOT NULL)"
        )
        db.execSQL(
            "CREATE TABLE $TABLE_USERS (" +
                    "$COL_ID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "$COL_FULLNAME TEXT NOT NULL, " +
                    "$COL_USERNAME TEXT NOT NULL UNIQUE, " +
                    "$COL_PASSWORD TEXT NOT NULL)"
        )
        creerTablePanier(db)
        chargerProduitsDepuisJson(db)
    }

    // 🛒 Un produit ne peut être qu'une fois dans le panier d'un utilisateur
    private fun creerTablePanier(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS $TABLE_PANIER (" +
                    "$COL_ID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "$COL_USERNAME TEXT NOT NULL, " +
                    "$COL_PRODUIT_ID INTEGER NOT NULL, " +
                    "UNIQUE($COL_USERNAME, $COL_PRODUIT_ID))"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 4) {
            // Très ancienne version : on reconstruit tout
            db.execSQL("DROP TABLE IF EXISTS $TABLE_PANIER")
            db.execSQL("DROP TABLE IF EXISTS $TABLE_PRODUITS")
            db.execSQL("DROP TABLE IF EXISTS $TABLE_USERS")
            onCreate(db)
        } else if (oldVersion < 5) {
            // Version 4 -> 5 : on garde les comptes, on ajoute juste le panier
            creerTablePanier(db)
        }
    }

    // 📄 Lecture du bon de livraison (assets/produits.json)
    private fun chargerProduitsDepuisJson(db: SQLiteDatabase) {
        val json = context.assets.open("produits.json")
            .bufferedReader()
            .use { it.readText() }

        val tableau = JSONObject(json).getJSONArray("produits")
        for (i in 0 until tableau.length()) {
            val o = tableau.getJSONObject(i)
            val values = ContentValues().apply {
                put(COL_NOM, o.getString("nom"))
                put(COL_PRIX, o.getDouble("prix"))
            }
            db.insert(TABLE_PRODUITS, null, values)
        }
    }

    // ───────────── Produits ─────────────

    fun getProduits(recherche: String = ""): List<Produit> {
        val liste = mutableListOf<Produit>()
        readableDatabase.query(
            TABLE_PRODUITS, null,
            "$COL_NOM LIKE ?", arrayOf("%$recherche%"),
            null, null, "$COL_NOM COLLATE NOCASE ASC"
        ).use { c ->
            while (c.moveToNext()) {
                liste.add(
                    Produit(
                        id = c.getInt(c.getColumnIndexOrThrow(COL_ID)),
                        nom = c.getString(c.getColumnIndexOrThrow(COL_NOM)),
                        prix = c.getDouble(c.getColumnIndexOrThrow(COL_PRIX))
                    )
                )
            }
        }
        return liste
    }

    fun ajouterProduit(p: Produit): Long =
        writableDatabase.insert(TABLE_PRODUITS, null, p.toValues())

    fun modifierProduit(p: Produit): Int =
        writableDatabase.update(TABLE_PRODUITS, p.toValues(), "$COL_ID = ?", arrayOf(p.id.toString()))

    fun supprimerProduit(p: Produit): Int =
        writableDatabase.delete(TABLE_PRODUITS, "$COL_ID = ?", arrayOf(p.id.toString()))

    private fun Produit.toValues() = ContentValues().apply {
        put(COL_NOM, nom)
        put(COL_PRIX, prix)
    }

    // ───────────── Panier ─────────────

    /** Ajoute un produit au panier. Retourne false s'il y est déjà. */
    fun ajouterAuPanier(username: String, produitId: Int): Boolean {
        val values = ContentValues().apply {
            put(COL_USERNAME, username)
            put(COL_PRODUIT_ID, produitId)
        }
        return writableDatabase.insert(TABLE_PANIER, null, values) != -1L
    }

    /** Les produits du panier de l'utilisateur (jointure avec la table produits) */
    fun getPanier(username: String): List<Produit> {
        val liste = mutableListOf<Produit>()
        readableDatabase.rawQuery(
            "SELECT p.$COL_ID, p.$COL_NOM, p.$COL_PRIX " +
                    "FROM $TABLE_PANIER c " +
                    "JOIN $TABLE_PRODUITS p ON p.$COL_ID = c.$COL_PRODUIT_ID " +
                    "WHERE c.$COL_USERNAME = ? ORDER BY c.$COL_ID",
            arrayOf(username)
        ).use { c ->
            while (c.moveToNext()) {
                liste.add(Produit(id = c.getInt(0), nom = c.getString(1), prix = c.getDouble(2)))
            }
        }
        return liste
    }

    fun retirerDuPanier(username: String, produitId: Int): Int =
        writableDatabase.delete(
            TABLE_PANIER, "$COL_USERNAME = ? AND $COL_PRODUIT_ID = ?",
            arrayOf(username, produitId.toString())
        )

    fun viderPanier(username: String): Int =
        writableDatabase.delete(TABLE_PANIER, "$COL_USERNAME = ?", arrayOf(username))

    // ───────────── Utilisateurs ─────────────

    /** Crée un compte. Retourne false si l'identifiant existe déjà. */
    fun inscrire(nomComplet: String, username: String, password: String): Boolean {
        val values = ContentValues().apply {
            put(COL_FULLNAME, nomComplet)
            put(COL_USERNAME, username)
            put(COL_PASSWORD, password)
        }
        return writableDatabase.insert(TABLE_USERS, null, values) != -1L
    }

    /** Retourne le nom complet si identifiants corrects, sinon null. */
    fun verifierLogin(username: String, password: String): String? {
        readableDatabase.query(
            TABLE_USERS, arrayOf(COL_FULLNAME),
            "$COL_USERNAME = ? AND $COL_PASSWORD = ?", arrayOf(username, password),
            null, null, null
        ).use { c ->
            return if (c.moveToFirst()) c.getString(0) else null
        }
    }
}