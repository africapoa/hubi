package com.africapoa.hubi.utils

import android.content.Context

open class DB private constructor(c: Context) : DBHandler(c.applicationContext) {
    override val databaseVersion: Int get() = 2
    override val databaseName: String get() = "cht-user"

    companion object {
        private lateinit var db: DB
        fun getInstance(c: Context): DB {
            if (!::db.isInitialized) db = DB(c);
            return db
        }
    }
}
