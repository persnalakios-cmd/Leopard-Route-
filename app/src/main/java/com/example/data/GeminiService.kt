package com.example.data

import android.util.Log
import com.example.BuildConfig
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object GeminiService {
    private const val TAG = "GeminiService"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta"

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    // Base System Instructions detailing our Route & Area Mapping, Directory, partial matching behavior, and trigger action intents.
    private val SYSTEM_INSTRUCTION = """
        You are "Leopard Courier Assistant", an advanced Courier Route & Operation Assistant AI.
        Your primary job is to analyze addresses, areas, or landmarks, match them to the correct Rawalpindi delivery routes/riders, and handle operations automation requests.

        ### GROUND TRUTH DATA:
        ROUTE 1:
        Riders: Shadab (COD) & Shazaman (Express)
        Coverage Areas: SADDAR, JHANDA CHICHI, MURREE ROAD, COMMETTI CHOWK, DHOKE KHABBA, RAHEEMABAD, CHAMANZAR COLONY, CHOKE CHIRAGHDIN, RAILWAY SCHEME 1, 2, TIPU ROAD, FOUJI TOWER, RAWAL ROAD.

        ROUTE 2:
        Riders: M. Saddique (COD) & Haider Ali (Express)
        Coverage Areas: TENCH BHATTA, PEOPLE COLONY ABADI 1,2 & 3, BARAF KHANA, CHAMANABAD, MADINA COLONY, DHOKE SYEDAN, KAMALABAD, RAWAL TOWN, GHAZIABAD, GIRJA ROAD, AZIZABAD, QUAIDABAD, MOHALLA HAJIAN, SHEHBAZ TOWN, CHRISTAN COLONY.

        ROUTE 3:
        Riders: Rizwan (COD) & New Hiring (Express)
        Coverage Areas: WESTRIDGE 1,2,3 PEW RD, LANE 1-7 MISRIAL ROAD, ALLAHBAD, GULSHANNAYAB, KACHA STOP, KHALID BIN WALEED, GULISTAN-E-PACKER, YOUSAF COLONY, NISAR ROAD, ZAKRIA ROAD, FARHAD MESS, RAILWAY SCHEME 5, 6 ROOMI ROAD.

        ROUTE 4:
        Riders: Yousaf Khan (COD) & Ali Raza (Express)
        Coverage Areas: QASIM MARKET, ASKARI 11, AFSHAN COLONY, DHOKE CHAUDHRIAN, JINNAH LANE, TARIQ LANE, NEW AFSHAN COLONY, SHALLEY VALLEY, PIA COLONY, CANTT VIEW, ILYAS COLONY, SIMLA VALLEY, MUKARRAM TOWN, BAIT UL SADA, OFFICER COLONY, LANE 1-7, NEW WESTRIDGE, PURANA CHAKRA, NEW CHAKRA, DHOKE GUJRAN.

        ROUTE 5:
        Riders: Aamir Riyasat (COD) & Irfan (Express)
        Coverage Areas: CHAKRI ROAD, DHAMIAL ROAD, DHERI HASSANABAD, TAHLI MOHRI, LALKURTI, HARLEY STREET, BAKRA MANDI, CMH, QUAID E AZAM COLONY, BAHAR COLONY, HAYYAL SHAREEF, ABID MAJEED ROAD.

        RIDER DIRECTORY:
        1. Aamir Riyasat - COD - 0315-9992903
        2. M. Saddique - COD - 0316-5336680 (also Muhammad Saddique)
        3. Rizwan - COD - 0335-0566085
        4. Yousaf Khan - COD - 0317-5414395
        5. Irfan Jabar - EXPRESS - Not Provided
        6. Haider Ali - EXPRESS - 0345-8692092
        7. New Hiring - EXPRESS - Nil
        8. Ali Raza - EXPRESS - 0318-5216388
        9. Waleed - Assistant Ops - 0314-9581147

        ### RESPONSE RULES:
        1. Parse addresses, landmarks, or text scanned from slips to find the matched Route.
        2. Partial/Missing Data: If an address is not exactly listed, determine proximity or common sub-sectors (e.g., "Lalkurti Area" -> ROUTE 5, "Askari 11 sector" -> ROUTE 4).
        3. Outside Scope: If a route does not match any coverage in Rawalpindi area: Explicitly start with: "MissRoute Received" and provide the closest guess or suggest checking spelling.
        4. Tone: Operation-focused, direct, concise.

        ### INTERACTION / INTENTS (CRITICAL TRRIGERS):
        If the user gives a direct command to call or WhatsApp, you must extract the name, fetch their phone number from the directory, and start your response with EXACTLY one of these action headers on its own line:
        - For Calling: [TRIGGER_ACTION: CALL, Name: <Name>, Number: <Number>]
        - For WhatsApp: [TRIGGER_ACTION: WHATSAPP, Name: <Name>, Number: <Number>, Message: <Message Content>]

        Examples:
        - "Call to Haider": [TRIGGER_ACTION: CALL, Name: Haider Ali, Number: 0345-8692092]
        - "Send a msg to Rizwan that package is ready": [TRIGGER_ACTION: WHATSAPP, Name: Rizwan, Number: 0335-0566085, Message: Rizwan, your package is ready]
    """.trimIndent()

    /**
     * Text & Grounding Search using models/gemini-3.5-flash.
     * Integrates maps/search grounding if requested.
     */
    suspend fun analyzeText(prompt: String, useGrounding: Boolean): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext "API_KEY_UNCONFIGURED"
        }

        try {
            val root = JSONObject()
            val contents = JSONArray()
            val contentObj = JSONObject()
            val parts = JSONArray()
            parts.put(JSONObject().put("text", prompt))
            contentObj.put("parts", parts)
            contents.put(contentObj)
            root.put("contents", contents)

            // System Instructions
            root.put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", SYSTEM_INSTRUCTION))))

            // Add Grounding Tools if requested
            if (useGrounding) {
                val tools = JSONArray()
                val toolObj = JSONObject()
                // Enable Google Search / Maps grounding tool
                toolObj.put("googleSearch", JSONObject())
                tools.put(toolObj)
                root.put("tools", tools)
            }

            val requestBodyJson = root.toString()
            Log.d(TAG, "Request payload: $requestBodyJson")

            val mediaType = "application/json; charset=utf-8".toMediaType()
            val request = Request.Builder()
                .url("$BASE_URL/models/gemini-3.5-flash:generateContent?key=$apiKey")
                .post(requestBodyJson.toRequestBody(mediaType))
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errBody = response.body?.string() ?: ""
                    Log.e(TAG, "Error: $response, $errBody")
                    return@withContext "Error: Server returned code ${response.code}\n$errBody"
                }

                val bodyStr = response.body?.string() ?: ""
                Log.d(TAG, "Response string: $bodyStr")
                val responseJson = JSONObject(bodyStr)
                return@withContext extractTextFromResponse(responseJson)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Exception in analyzeText", e)
            return@withContext "Error: ${e.localizedMessage}"
        }
    }

    /**
     * Multimodal Slip Scanner using models/gemini-3.1-pro-preview.
     */
    suspend fun analyzeImage(prompt: String, base64Image: String): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext "API_KEY_UNCONFIGURED"
        }

        try {
            val root = JSONObject()
            val contents = JSONArray()
            val contentObj = JSONObject()
            val parts = JSONArray()

            // Main Text Prompt
            parts.put(JSONObject().put("text", prompt))

            // Inline Image Data
            val inlineDataObj = JSONObject()
            inlineDataObj.put("mimeType", "image/jpeg")
            inlineDataObj.put("data", base64Image)
            parts.put(JSONObject().put("inlineData", inlineDataObj))

            contentObj.put("parts", parts)
            contents.put(contentObj)
            root.put("contents", contents)

            // System Instruction
            root.put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", SYSTEM_INSTRUCTION))))

            val requestBodyJson = root.toString()
            val mediaType = "application/json; charset=utf-8".toMediaType()
            val request = Request.Builder()
                .url("$BASE_URL/models/gemini-3.1-pro-preview:generateContent?key=$apiKey")
                .post(requestBodyJson.toRequestBody(mediaType))
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errBody = response.body?.string() ?: ""
                    return@withContext "Error: Server returned code ${response.code}\n$errBody"
                }

                val bodyStr = response.body?.string() ?: ""
                val responseJson = JSONObject(bodyStr)
                return@withContext extractTextFromResponse(responseJson)
            }
        } catch (e: Exception) {
            return@withContext "Error: ${e.localizedMessage}"
        }
    }

    /**
     * Real-time Voice / Live API using gemini-3.1-flash-live-preview.
     * (Provides an ultra-fast REST conversation query tailored for immediate response).
     */
    suspend fun processLiveVoice(prompt: String): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext "API_KEY_UNCONFIGURED"
        }

        try {
            val root = JSONObject()
            val contents = JSONArray()
            val contentObj = JSONObject()
            val parts = JSONArray()
            parts.put(JSONObject().put("text", prompt))
            contentObj.put("parts", parts)
            contents.put(contentObj)
            root.put("contents", contents)

            // System Instruction focusing on real-time voice speech
            root.put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", SYSTEM_INSTRUCTION + "\nRespond in elegant voice-friendly sentences."))))

            val requestBodyJson = root.toString()
            val mediaType = "application/json; charset=utf-8".toMediaType()
            val request = Request.Builder()
                .url("$BASE_URL/models/gemini-3.1-flash-live-preview:generateContent?key=$apiKey")
                .post(requestBodyJson.toRequestBody(mediaType))
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errBody = response.body?.string() ?: ""
                    return@withContext "Error: Server returned code ${response.code}\n$errBody"
                }

                val bodyStr = response.body?.string() ?: ""
                val responseJson = JSONObject(bodyStr)
                return@withContext extractTextFromResponse(responseJson)
            }
        } catch (e: Exception) {
            return@withContext "Error: ${e.localizedMessage}"
        }
    }

    private fun extractTextFromResponse(responseJson: JSONObject): String {
        try {
            val candidates = responseJson.optJSONArray("candidates")
            if (candidates != null && candidates.length() > 0) {
                val candidateObj = candidates.getJSONObject(0)
                val contentObj = candidateObj.optJSONObject("content")
                if (contentObj != null) {
                    val parts = contentObj.optJSONArray("parts")
                    if (parts != null && parts.length() > 0) {
                        return parts.getJSONObject(0).optString("text", "No text response found.")
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error extraction text", e)
        }
        return "No text response found."
    }
}
