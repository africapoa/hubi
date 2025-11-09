package com.africapoa.hubi.data

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import com.africapoa.hubi.*

data class Purchase(val item: String, val price:Float, val quantity: Float,val units:String, val shopName: String, val time:LocalDateTime,val latitude:Long,val longitude:Long) {
    constructor(map: MutableMap<*, *>) : this(
        item = map["item"] as String,
        price = map.asFloat( "price" ) *1000,
        quantity = map.asFloat( "quantity" ),
        units = map[ "units" ] as? String?:"units",
        shopName = map["shop_place"] as String,
        time= LocalDateTime.ofInstant(
            Instant.ofEpochMilli(map.asLong( "reported_time" ))
            , ZoneId.systemDefault()
        ),
        latitude = map.asLong( "latitude" ),
        longitude = map.asLong( "longitude" )
    )
}

