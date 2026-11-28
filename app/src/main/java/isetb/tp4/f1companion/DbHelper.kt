package isetb.tp4.f1companion

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class Standing(
    val position: Int,
    val driver: String,
    val team: String,
    val points: Double,
    val favorite: Boolean
)

class DbHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        const val DATABASE_VERSION = 1
        const val DATABASE_NAME = "F1Companion"
        const val TABLE = "standings"
        const val C_ID = "id"
        const val C_POS = "position"
        const val C_DRIVER = "driver"
        const val C_TEAM = "team"
        const val C_POINTS = "points"
        const val C_FAV = "favorite"
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE $TABLE (" +
                    "$C_ID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "$C_POS INTEGER NOT NULL, " +
                    "$C_DRIVER TEXT NOT NULL UNIQUE, " +
                    "$C_TEAM TEXT, " +
                    "$C_POINTS REAL, " +
                    "$C_FAV INTEGER NOT NULL DEFAULT 0)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE")
        onCreate(db)
    }

    fun saveStandings(list: List<DriverStanding>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            for (s in list) {
                val name = s.driver.givenName + " " + s.driver.familyName
                val values = ContentValues().apply {
                    put(C_POS, s.position.toIntOrNull() ?: 0)
                    put(C_DRIVER, name)
                    put(C_TEAM, s.constructors.firstOrNull()?.name ?: "-")
                    put(C_POINTS, s.points.toDoubleOrNull() ?: 0.0)
                }
                val updated = db.update(TABLE, values, "$C_DRIVER=?", arrayOf(name))
                if (updated == 0) {
                    db.insert(TABLE, null, values)
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun getAllStandings(): List<Standing> {
        val result = ArrayList<Standing>()
        val cursor = readableDatabase.query(
            TABLE, null, null, null, null, null, "$C_POS ASC"
        )
        while (cursor.moveToNext()) {
            result.add(
                Standing(
                    cursor.getInt(cursor.getColumnIndexOrThrow(C_POS)),
                    cursor.getString(cursor.getColumnIndexOrThrow(C_DRIVER)),
                    cursor.getString(cursor.getColumnIndexOrThrow(C_TEAM)),
                    cursor.getDouble(cursor.getColumnIndexOrThrow(C_POINTS)),
                    cursor.getInt(cursor.getColumnIndexOrThrow(C_FAV)) == 1
                )
            )
        }
        cursor.close()
        return result
    }

    fun setFavorite(driver: String, favorite: Boolean) {
        val values = ContentValues().apply {
            put(C_FAV, if (favorite) 1 else 0)
        }
        writableDatabase.update(TABLE, values, "$C_DRIVER=?", arrayOf(driver))
    }
}