package org.ayudapy

import java.text.SimpleDateFormat
import java.util.*

class DataMapper {

    companion object {
        fun getHelpRequestFormattedFromSchema(helpRequest: HelpRequest): HelpRequest? {
            return HelpRequest(
                helpRequest.id,
                helpRequest.title,
                helpRequest.message,
                helpRequest.name,
                helpRequest.phone,
                helpRequest.address,
                helpRequest.city,
                helpRequest.location,
                helpRequest.active,
                formatDate(helpRequest.added)
            )
        }


        private fun formatDate(added: String): String {
            val timestamp = SimpleDateFormat(
                "yyyy-MM-dd'T'HH:mm:ss.SSSSSSXXX",
                Locale("es", "ES")
            ).parse(added).time

            val format = SimpleDateFormat("'Publicado el' dd 'de' MM 'de' yyyy 'a las' HH:mm");
            return format.format(timestamp)
        }

    }


}

