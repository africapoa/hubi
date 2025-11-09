@file:Suppress("unused")
package com.africapoa.hubi.utils

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import android.util.Log
import androidx.core.database.getStringOrNull
import com.google.api.client.util.DateTime
import com.google.api.services.calendar.model.Event
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Date
import java.util.Locale
import kotlin.properties.ReadOnlyProperty
import kotlin.reflect.KProperty
import kotlin.reflect.KProperty1
import kotlin.reflect.full.memberProperties
import kotlin.reflect.jvm.isAccessible


fun <T> ffill(list: List<T?>): List<T> {
    var lastValue=list.find { isValue(it)}?:return listOf()
    return list.map { if(isValue(it)){ lastValue=it!! }; lastValue; }
}

fun isValue(value: Any?): Boolean = when (value) {
    null -> false
    is String -> value.isNotBlank()
    is Collection<*> -> value.isNotEmpty()
    else -> true
}

fun<T> squash(rows:List<T>,getKey:(T)->String,merge:(T,T)->T):List<T>{
    val items= mutableMapOf<String, T>()
    rows.forEach{a->
        val key = getKey(a)
        items[key]=items[key]?.let{merge(it,a)}?: a
    }
    return items.values.toList()
}

fun generateMonths(start:LocalDate,end:LocalDate): List<LocalDate> {
    return generateSequence (start){month-> month.plusMonths(1) }
        .takeWhile { it<=end }.toList()
}

fun<T> removeDuplicates(rows:List<T>, getKey:(T)->String):List<T>{
    return squash(rows, getKey) { a, _ -> a }
}

fun String.toFloatSafe(default:Float=0f): Float {
    //regex not comprehensive needs tobe rechecked
    return this.replace("[^\\d.]+".toRegex(), "").toFloatOrNull() ?: default
}

fun String.toIntSafe(default:Int=0): Int {
    //regex not comprehensive needs tobe rechecked
    return this.replace("[^\\d.]+".toRegex(), "").toIntOrNull() ?: default
}


fun String.toDate():LocalDate {
   listOf(
        DateTimeFormatter.ISO_DATE_TIME,  // Handles datetime with timezone
        DateTimeFormatter.ISO_ZONED_DATE_TIME,  // Handles datetime with timezone
        DateTimeFormatter.ISO_LOCAL_DATE        // Handles date only
    ).map {fmt->
        try { return LocalDate.parse(this,fmt);}
        catch (_:DateTimeParseException){}
    }
    throw IllegalArgumentException("Invalid date format: $this")
}
fun String.toDateTime(): LocalDateTime {
    listOf(
        DateTimeFormatter.ISO_DATE_TIME,  // Handles datetime with timezone
        DateTimeFormatter.ISO_ZONED_DATE_TIME,  // Handles datetime with timezone
        DateTimeFormatter.ISO_LOCAL_DATE        // Handles date only
    ).map {fmt->
        try { return LocalDateTime.parse(this,fmt);}
        catch (_:DateTimeParseException){}
    }
    throw IllegalArgumentException("Invalid date format: $this")
}


fun DateTime.toLocalDate():LocalDate{
    return  Instant.ofEpochMilli(this.value)
        .atZone(ZoneId.systemDefault()).toLocalDate()
}

fun LocalDate.inEvent(event: Event):Boolean{
    val start=event.start.date.toLocalDate()
    val end=event.end.date.toLocalDate()
    return  this.isBefore(end) && (this.isAfter(start)|| this == start)
}

fun LocalDate.millisecs():Long{
    return this.atTime(LocalTime.MIDNIGHT).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
}

fun Any.log(caller: Any,message: String="") {
    val tag = caller.javaClass.simpleName
    Log.d(tag, "$message :$this")
}

fun Cursor.asString(column:String):String{
    val index=this.getColumnIndex(column)
    return if(index>=0)this.getStringOrNull(index)?:"" else ""
}
fun Cursor.asInt(column:String):Int= this.asString(column).toInt()
fun Cursor.asLong(column:String):Long = this.asString(column).toLong()
fun Cursor.asDouble(column:String):Double= this.asString(column).toDouble()
fun Cursor.asFloat(column:String):Float= this.asString(column).toFloat()
fun Cursor.asDate(column:String):LocalDate= this.asString(column).toDate()
fun Cursor.asDateTime(column:String):LocalDateTime= this.asString(column).toDateTime()

fun Date.toDBString(): String {
    return SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.ENGLISH).format(this)
}

fun SQLiteDatabase.sql(sql:String,vararg args:Any):Boolean{
    return try{ this.execSQL(sql,args);true }
    catch (e:SQLiteException){Log.e(this::class.java.simpleName,"SQL ERROR",e);false }
}

fun LocalDate.toDBString(): String{
    return this.atStartOfDay()
        .format(DateTimeFormatter.ISO_DATE_TIME)
}

fun <K,V> Map<K,V>.valuesOfKeys(vararg keys:K): List<V>?{
   return keys.mapNotNull { this[it]}.takeIf { it.size==keys.size }
}

fun <T : Any> T.toMapDeeply(): Map<String, Any?> {
    return this::class.memberProperties
        .onEach { it.isAccessible = true } // Make private properties accessible
        .associate { prop ->
            val value = (prop as KProperty1<Any, *>).get(this)
            prop.name to when (value) {
                is List<*> -> value.mapNotNull{it?.toMapDeeply()}
                else -> value?.toMapDeeply()
            }
        }
}
fun <T : Any> T.dataClassToMap(): Map<String, Any> {
    if(!this::class.isData) throw IllegalArgumentException("This method is intended to be valid only for Data Class")
    return this::class.memberProperties
        .onEach { it.isAccessible = true } // Make private properties accessible
        .mapNotNull { prop ->
            prop.call(this)?.let { value ->
                if (DBHandler.isDBSimpleValue(value)) prop.name to value else null
            }
        }.toMap()
}
fun String.toUnderscore(): String {
    return Regex("([a-z0-9])([A-Z])|[_ ]").replace(this) {
        when {
            it.value == "-" || it.value == " " -> "_"
            it.groups[1] != null && it.groups[2] != null -> "${it.groups[1]!!.value}_${it.groups[2]!!.value}"
            else -> ""
        }
    }.lowercase()  // Ensure the entire string is in lowercase
}

fun String.arg(value:String):String{
   return this.replace("\\{.+\\}".toRegex(),value)
}
fun String.ucWords(): String =
    this.lowercase().split("\\s+".toRegex()).joinToString(" ") {s->
        s.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
    }



fun <T> lazySuspend(scope: CoroutineScope, block: suspend () -> T): ReadOnlyProperty<Any?, Deferred<T>> {
    return object : ReadOnlyProperty<Any?, Deferred<T>> {
        private var deferred: Deferred<T>? = null

        override fun getValue(thisRef: Any?, property: KProperty<*>): Deferred<T> {
            if (deferred == null) {
                deferred = scope.async(start = CoroutineStart.LAZY) { block() }
            }
            return deferred!!
        }
    }
}