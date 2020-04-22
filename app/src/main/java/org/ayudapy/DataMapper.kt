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
            val formatAdded = SimpleDateFormat(
                "yyyy-MM-dd'T'HH:mm:ss.SSSSSSXXX",
                Locale("es", "ES")
            )

            val timestamp = formatAdded.parse(added)?.time

            val formatOutput = SimpleDateFormat(
                "'Publicado el' dd 'de' MMMM 'de' yyyy 'a las' HH:mm",
                Locale("es", "ES")
            );
            return formatOutput.format(timestamp)
        }

    }


}

