package com.example.securechain

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Base de données SQLite locale (Atelier 5 partie 2) :
 * garde l'historique des produits scannés sur le téléphone.
 */
class HistoryDbHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, 1) {

    companion object {
        const val DATABASE_NAME = "SecureChain_db"
        const val TABLE_NAME = "scan_table"
        const val COL_1 = "ID"
        const val COL_2 = "PRODUCT_ID"
        const val COL_3 = "NAME"
        const val COL_4 = "STATUS"
        const val COL_5 = "SCAN_DATE"
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("create table $TABLE_NAME (ID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "PRODUCT_ID TEXT, NAME TEXT, STATUS TEXT, SCAN_DATE TEXT)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_NAME")
        onCreate(db)
    }

    fun insertData(productId: String, name: String, status: String, date: String): Boolean {
        val db = this.writableDatabase
        val values = ContentValues()
        values.put(COL_2, productId)
        values.put(COL_3, name)
        values.put(COL_4, status)
        values.put(COL_5, date)
        val result = db.insert(TABLE_NAME, null, values)
        return result != -1L
    }

    // Les scans les plus récents en premier
    fun getAllData(): Cursor {
        val db = this.writableDatabase
        return db.rawQuery("select * from $TABLE_NAME order by ID desc", null)
    }

    fun deleteAll(): Int {
        val db = this.writableDatabase
        return db.delete(TABLE_NAME, null, null)
    }
}
