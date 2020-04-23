package org.ayudapy.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity
data class HelpItem(
    @PrimaryKey var id: Int,
    var title: String,
    var message: String,
    var name: String,
    var phone: String,
    var address: String,
    var city: String,
    var latitude: Double,
    var longitud: Double,
    var active: Boolean,
    var added: String,
    var completed: Boolean
)