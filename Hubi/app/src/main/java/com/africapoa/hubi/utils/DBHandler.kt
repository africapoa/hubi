package com.africapoa.hubi.utils

import android.content.Context
import android.database.Cursor
import android.database.SQLException
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteStatement
import android.util.Log
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.africapoa.hubi.utils.HelperInterfaces.Changer
import java.io.File
import java.time.LocalDate
import java.util.Date

@Suppress("unused")
abstract class DBHandler protected constructor(c: Context) {
    private lateinit var sqlDB: SQLiteDatabase
    private val gson: Gson

    @Synchronized
    private fun initialize(c: Context) {
        val p = File(c.filesDir, databaseName)
        if (p.isFile() && p.length() > 10) {
            sqlDB = SQLiteDatabase.openDatabase(p.absolutePath, null, SQLiteDatabase.OPEN_READWRITE) { _-> createNewDB(c) }
        }
        else createNewDB(c)
    }

    private fun createNewDB(context: Context){
        val p = File(context.filesDir, databaseName)
        sqlDB = SQLiteDatabase.openOrCreateDatabase(p, null); createTables(context)
    }

    protected abstract val databaseVersion: Int
    protected abstract val databaseName: String
    private val isOldVersion: Boolean get() = !doesTableExists("db") ||
            singleValue("db","dbVersion",Int::class.java,0)<databaseVersion

    fun doesTableExists(tableName:String): Boolean{
        return fetchSingle("SELECT name FROM sqlite_master WHERE type='table' AND name='$tableName'",
            { cs: Cursor -> cs.getString(0) }) == tableName
    }

    fun howManyRowsMatching(tableName: String,where:String,vararg args: Any):Int{
        return fetchSingle("Select count(*)  from $tableName where $where",{cs:Cursor->cs.getInt(0)},args)?:0
    }
    fun anyRowMatching(tableName: String,whereCondition:String,vararg args: Any):Boolean{
         return fetchSingle("select 1 from $tableName where $whereCondition limit 1",{cs:Cursor->cs.getInt(0)},*args) ==1
    }
    fun isEmpty(tableName: String):Boolean{
        return fetchSingle("Select count(*)  from $tableName",{cs:Cursor->cs.getInt(0)})?.let{it>0}?:false
    }

    fun <T> singleValue(tableName: String, columnName: String,  clazz: Class<T>,defaultValue: T,criteria:String="max"): T {
        return fetchSingle("SELECT $criteria($columnName) FROM $tableName WHERE $columnName is not null  limit 1"
            ,{ resultSet -> resultSet.getString(0) })
            ?. let { gson.fromJson(it, clazz) }
            ?: defaultValue
    }

    private fun createTables(c: Context) {
        if (!doesTableExists("db")){
            sqlDB.execSQL("create table if not exists db( dbVersion integer, codeVersion integer)")
        }
        save("db", listOf("dbVersion","codeVersion"),"true",databaseVersion,databaseVersion)
        queries(getAssetText(c, "sql/db.sql"))
    }

    fun openCursor(sql: String, vararg args: Any): Cursor = sqlDB.rawQuery(sql, bindSelect(args))

    private fun runSQL(sql: String) = sqlDB.execSQL(sql)

    private fun queries(sqlString: String) {
        try {
            sqlDB.beginTransaction()
                sqlString.split("\\s*;\\s*".toRegex())
                .filter { sql: String -> sql.trim().isNotEmpty() }
                .forEach { sql: String -> runSQL(sql) }
            sqlDB.setTransactionSuccessful()
            sqlDB.endTransaction()
        } catch (e: SQLException) { Log.e(TAG, e.message, e) }
    }

    private suspend fun  syncTable(tableName: String, userId: Long) {
        val query = "select max(date),max(rowId) from syncEvents where tableName=?"
        val outData = fetchSingleJson(query, tableName)
        val sqlString = post("/update", outData)
        sqlDB.beginTransaction()
        sqlString.split(";".toRegex())
            .filter {it.trim() .isNotEmpty()}
            .forEach{ sql: String -> runSQL(sql) }
        sqlDB.setTransactionSuccessful()
        sqlDB.endTransaction()
    }

    private fun bindSelect(args: Array<out Any>): Array<String> {
        return args.map {arg->
            if (arg is Date) arg.toDBString()
            else arg.toString()
        }.toTypedArray()
    }

    private fun fetchSingleMap(sql: String, vararg args: Any): Map<String, String> {
        sqlDB.rawQuery(sql,bindSelect(args)).use{ cursor->
            if (cursor.moveToNext()) return ( 0 until cursor.columnCount).associate{
                cursor.getColumnName(it) to cursor.getString(it)
            }
        }
        return emptyMap()
    }

    private fun fetchSingleJson(sql: String, vararg args: Any): String {
        return gson.toJson(fetchSingleMap(sql, *args))
    }

    fun <T> fetchById(id:Int,table:String,maker:Changer<Cursor,T>):T?{
        return fetchSingle("SELECT * FROM  $table  where id=? LIMIT 1", maker,id)
    }
    fun <T> fetchSingle(sql: String, maker: Changer<Cursor, T>, vararg args: Any): T?{
        try {
            sqlDB.rawQuery(sql, bindSelect(args)).use { cs ->
                if (cs.moveToFirst()) return maker.change(cs)
            }
        }
        catch (e: Exception) { Log.e(TAG, TAG, e) }
        return null
    }

    fun forEach(action: HelperInterfaces.Consumer<Cursor>, sql: String, vararg args: Any) {
        try {
            sqlDB.rawQuery(sql, bindSelect(args)).use { cs ->
                while (cs.moveToNext()) action.take(cs) }
        } catch (e: Exception) { Log.e(TAG, TAG, e) }
    }

    fun <T> forEach(action: HelperInterfaces.Consumer<T>, sql: String, maker: Changer<Cursor, T>, vararg args: Any) =
        fetch(sql, maker, *args).forEach { action.take(it) }

    fun <T> fetch(sql: String, maker: Changer<Cursor, T>, vararg args: Any): List<T> {
        return try {
            sqlDB.rawQuery(sql, bindSelect(args)).use { cs ->
                generateSequence { if(cs.moveToNext()) maker.change(cs) else null}.toList()
            }
        } catch (e: Exception) { Log.e(TAG, TAG, e) ;emptyList()}
    }

    private fun bindExecute(statement:SQLiteStatement, vararg args:Any?){
        args.forEachIndexed { idx, value ->

            when (value) {
                is LocalDate -> statement.bindString(idx+1, value.toDBString())
                is Date -> statement.bindString(idx+1, value.toDBString())
                is Long -> statement.bindLong(idx+1, value)
                is Int -> statement.bindLong(idx+1, value.toLong())
                is Double -> statement.bindDouble(idx+1, value)
                is Float -> statement.bindDouble(idx+1, value.toDouble())
                null -> statement.bindNull(idx+1)
                else -> statement.bindString(idx+1, value.toString())
            }
        }
    }

    private fun save(tableName:String,fields:List<String>,updateCondition:String="1",vararg args:Any): Long {
        val whereArgs=args.drop(fields.size)
        val isUpdate= anyRowMatching(tableName,updateCondition,*whereArgs.toTypedArray())
        val fieldList=fields.joinToString(",")
        val placeholders=fields.joinToString(","){"?"}
        val setFields=fields.joinToString(",") { "$it=?" }

        val (sql, params) =
            if (isUpdate) "UPDATE $tableName SET $setFields  WHERE $updateCondition" to args
            else  "INSERT INTO $tableName($fieldList) VALUES ($placeholders)" to args.take(fields.size).toTypedArray()

        return try {
            sqlDB.compileStatement(sql).use { st ->
                bindExecute(st,*params)
                if (isUpdate) st.executeUpdateDelete().toLong() else st.executeInsert()
            }
        } catch (e: SQLException) { Log.e(this::class.java.simpleName, null, e); 0 }
    }

    fun<T> saveList(tableName:String,fields:List<String>,updateCondition:String="1",data:List<T>,params:(T)-> Array<out Any>):List<Pair<T,Long>> {
        return data.map{item->
            item to save(tableName,fields, updateCondition,params(item))
        }
    }
    private fun createTableIfNotExists(data:Map<String,Any>):Boolean{
        val tableName=data["table_name"]?.toString()
            ?:throw IllegalArgumentException("Table name must be given")
        if(doesTableExists(tableName)){return false}

        val fields=data.filter{(k,_)->k!="table_name" && k!="id"}
            .map {(k,v)-> when(v){
                is Int, is Long->"$k integer"
                is Double,is Float -> "$k decimal"
                else -> "$k text" }
            }.joinToString(", ")

        val sql="""
            CREATE table if not exists $tableName(
                id integer primary key autoincrement,
                $fields
            )""".trimIndent()
        return   sqlDB.sql(sql)
    }

    fun saveDataMap(dataMap:Map<String,Any>,createTableIfNotExists: Boolean=false): Int {
        val data=dataMap.toMutableMap()


        val id:Int= data.getOrDefault("id",0) as Int
        if(id==0) data.remove("id")

        val (fields,values) = data
            .filter { (k, _)->k!="table_name"}
            .map { (k,v)-> k to v }.unzip()

        val updateCondition = "id=?".takeIf { id>0 } ?: " true "
        val args = values.toMutableList().apply { add(id) }.takeIf { id>0 } ?: values

        if(createTableIfNotExists){createTableIfNotExists(data)}
        val tableName=data["table_name"]?.toString()
            ?:throw IllegalArgumentException("Table name must be given")
        return save(tableName,fields.toList(),updateCondition,*(args.toTypedArray())).toInt()
    }
    fun  save(obj:Any,createTableIfNotExists:Boolean=false): Int {
        if(!obj::class.isData) throw IllegalArgumentException("you can save only data classes")
        val data=obj.dataClassToMap().toMutableMap()
        data["table_name"]=obj::class.java.simpleName.toUnderscore()
        return saveDataMap(data,createTableIfNotExists)
    }

    init {
        val gb = GsonBuilder()
        gb.setDateFormat(DATE_PATTERN)
        gson = gb.create()
        initialize(c)
    }

    companion object {
        private const val DATE_PATTERN = "yyyy-MM-dd HH:mm:ss"
        private const val TAG = "DB.java"

        private val DATE_ZERO = Date(-62167402799000L)
        fun isDBSimpleValue(type: Any): Boolean {
            return when(type) {
                is Int, is Byte, is Short, is Long, is Float, is Double, is Boolean, is Char, is LocalDate, is String,is Date -> true
                else -> false
            }
        }
    }
}

