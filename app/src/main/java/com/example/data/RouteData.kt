package com.example.data

data class CourierRoute(
    val id: Int,
    val name: String,
    val codRider: String,
    val expressRider: String,
    val areas: List<String>
)

data class Rider(
    val name: String,
    val type: String, // "COD" or "EXPRESS" or "Assistant Ops"
    val phoneNumber: String?
)

object RouteData {
    val routes = listOf(
        CourierRoute(
            id = 1,
            name = "ROUTE 1",
            codRider = "Shadab",
            expressRider = "Shazaman",
            areas = listOf(
                "SADDAR", "JHANDA CHICHI", "MURREE ROAD", "COMMETTI CHOWK", 
                "DHOKE KHABBA", "RAHEEMABAD", "CHAMANZAR COLONY", "CHOKE CHIRAGHDIN", 
                "RAILWAY SCHEME 1", "RAILWAY SCHEME 2", "TIPU ROAD", "FOUJI TOWER", "RAWAL ROAD"
            )
        ),
        CourierRoute(
            id = 2,
            name = "ROUTE 2",
            codRider = "M. Saddique",
            expressRider = "Haider Ali",
            areas = listOf(
                "TENCH BHATTA", "PEOPLE COLONY ABADI 1", "PEOPLE COLONY ABADI 2", "PEOPLE COLONY ABADI 3",
                "BARAF KHANA", "CHAMANABAD", "MADINA COLONY", "DHOKE SYEDAN", "KAMALABAD", 
                "RAWAL TOWN", "GHAZIABAD", "GIRJA ROAD", "AZIZABAD", "QUAIDABAD", 
                "MOHALLA HAJIAN", "SHEHBAZ TOWN", "CHRISTAN COLONY"
            )
        ),
        CourierRoute(
            id = 3,
            name = "ROUTE 3",
            codRider = "Rizwan",
            expressRider = "New Hiring",
            areas = listOf(
                "WESTRIDGE 1", "WESTRIDGE 2", "WESTRIDGE 3", "PEW RD", 
                "LANE 1 MISRIAL ROAD", "LANE 2 MISRIAL ROAD", "LANE 3 MISRIAL ROAD", "LANE 4 MISRIAL ROAD",
                "LANE 5 MISRIAL ROAD", "LANE 6 MISRIAL ROAD", "LANE 7 MISRIAL ROAD",
                "ALLAHBAD", "GULSHANNAYAB", "KACHA STOP", "KHALID BIN WALEED", "GULISTAN-E-PACKER", 
                "YOUSAF COLONY", "NISAR ROAD", "ZAKRIA ROAD", "FARHAD MESS", 
                "RAILWAY SCHEME 5", "RAILWAY SCHEME 6", "ROOMI ROAD"
            )
        ),
        CourierRoute(
            id = 4,
            name = "ROUTE 4",
            codRider = "Yousaf Khan",
            expressRider = "Ali Raza",
            areas = listOf(
                "QASIM MARKET", "ASKARI 11", "AFSHAN COLONY", "DHOKE CHAUDHRIAN", 
                "JINNAH LANE", "TARIQ LANE", "NEW AFSHAN COLONY", "SHALLEY VALLEY", 
                "PIA COLONY", "CANTT VIEW", "ILYAS COLONY", "SIMLA VALLEY", 
                "MUKARRAM TOWN", "BAIT UL SADA", "OFFICER COLONY", "LANE 1", "LANE 2", 
                "LANE 3", "LANE 4", "LANE 5", "LANE 6", "LANE 7", "NEW WESTRIDGE", 
                "PURANA CHAKRA", "NEW CHAKRA", "DHOKE GUJRAN"
            )
        ),
        CourierRoute(
            id = 5,
            name = "ROUTE 5",
            codRider = "Aamir Riyasat",
            expressRider = "Irfan",
            areas = listOf(
                "CHAKRI ROAD", "DHAMIAL ROAD", "DHERI HASSANABAD", "TAHLI MOHRI", 
                "LALKURTI", "HARLEY STREET", "BAKRA MANDI", "CMH", 
                "QUAID E AZAM COLONY", "BAHAR COLONY", "HAYYAL SHAREEF", "ABID MAJEED ROAD"
            )
        )
    )

    val riders = listOf(
        Rider("Aamir Riyasat", "COD", "0315-9992903"),
        Rider("M. Saddique", "COD", "0316-5336680"),
        Rider("Muhammad Saddique", "COD", "0316-5336680"),
        Rider("Rizwan", "COD", "0335-0566085"),
        Rider("Yousaf Khan", "COD", "0317-5414395"),
        Rider("Irfan Jabar", "EXPRESS", null),
        Rider("Irfan", "EXPRESS", null),
        Rider("Haider Ali", "EXPRESS", "0345-8692092"),
        Rider("New Hiring", "EXPRESS", null),
        Rider("Ali Raza", "EXPRESS", "0318-5216388"),
        Rider("Waleed", "Assistant Ops", "0314-9581147")
    )

    fun getRiderPhone(name: String): String? {
        val normalizedName = name.lowercase().trim()
        val match = riders.find { 
            it.name.lowercase().contains(normalizedName) || normalizedName.contains(it.name.lowercase()) 
        }
        return match?.phoneNumber
    }

    /**
     * Highly intelligent fallback area matching when offline or API key is not yet configured.
     * Searches for exact or sub-phrase matches in listed coverage areas.
     */
    fun findClosestLocalRoute(input: String): Pair<CourierRoute, String>? {
        val query = input.uppercase().trim()
        if (query.isEmpty()) return null

        // Try exact match or containment
        for (route in routes) {
            for (area in route.areas) {
                if (query.contains(area) || area.contains(query)) {
                    return Pair(route, area)
                }
            }
        }

        // Try word token overlap
        val queryWords = query.split(Regex("[\\s,.-]+")).filter { it.length > 3 }
        for (route in routes) {
            for (area in route.areas) {
                val areaWords = area.split(Regex("[\\s,.-]+")).filter { it.length > 3 }
                for (qw in queryWords) {
                    if (areaWords.any { it.contains(qw) || qw.contains(it) }) {
                        return Pair(route, area)
                    }
                }
            }
        }
        return null
    }
}
