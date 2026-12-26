package com.example.data

import java.text.SimpleDateFormat
import java.util.Locale

data class ParsedSt901Location(
    val latitude: Double,
    val longitude: Double,
    val speedKmh: Float = 0f,
    val batteryLevel: Int? = null,
    val fixStatus: String = "A",
    val deviceTimeLabel: String = "",
    val deviceReportedId: String = "",
    val rawMessage: String
)

data class ParsedSt901Config(
    val deviceId: String? = null,
    val mode: String? = null,
    val serverHost: String? = null,
    val serverPort: Int? = null,
    val apn: String? = null,
    val timezone: String? = null
)

sealed interface St901ParseResult {
    data class Location(val data: ParsedSt901Location) : St901ParseResult
    data class Config(val data: ParsedSt901Config, val rawMessage: String) : St901ParseResult
    data class Error(val reasonBn: String) : St901ParseResult
}

enum class CommandCategory(val titleBn: String) {
    LOCATION("অবস্থান ও তথ্য"),
    NETWORK("মোড ও ইন্টারনেট"),
    SECURITY("নিরাপত্তা ও ইঞ্জিন")
}

data class St901CommandSpec(
    val id: String,
    val category: CommandCategory,
    val titleBn: String,
    val descriptionBn: String,
    val smsText: String,
    val isDangerous: Boolean = false,
    val safetyNoteBn: String? = null,
    val isDialAction: Boolean = false
)

object St901SmsParser {

    private val mapsCoordRegex = Regex(
        """[?&](?:q|ll|query|loc)=([+-]?\d{1,2}\.\d+)[,\s]+([+-]?\d{1,3}\.\d+)""",
        RegexOption.IGNORE_CASE
    )
    private val latLonLabeledRegex = Regex(
        """lat(?:itude)?\s*[:=]\s*([+-]?\d{1,2}\.\d+).*?lon(?:g|gitude)?\s*[:=]\s*([+-]?\d{1,3}\.\d+)""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )
    private val plainPairRegex = Regex(
        """([+-]?\d{1,2}\.\d{3,})\s*[,;\s]\s*([+-]?\d{1,3}\.\d{3,})"""
    )
    private val speedRegex = Regex("""speed\s*[:=]?\s*(\d+(?:\.\d+)?)\s*(?:km/h|kmh)?""", RegexOption.IGNORE_CASE)
    private val batteryRegex = Regex("""bat(?:tery)?\s*[:=]?\s*(\d{1,3})\s*%?""", RegexOption.IGNORE_CASE)
    private val fixRegex = Regex("""fix\s*[:=]\s*([AV])""", RegexOption.IGNORE_CASE)
    private val idRegex = Regex("""\bID\s*[:=]\s*(\d{6,16})""", RegexOption.IGNORE_CASE)
    private val dateRegex = Regex("""date\s*[:=]\s*([\d\-/]+)""", RegexOption.IGNORE_CASE)
    private val timeRegex = Regex("""time\s*[:=]\s*(\d{1,2}:\d{2}(?::\d{2})?)""", RegexOption.IGNORE_CASE)

    private val ipPortRegex = Regex("""(\d{1,3}(?:\.\d{1,3}){3})\s*[:,\s]\s*(\d{2,5})""")
    private val apnRegex = Regex("""APN\s*[:=]?\s*([A-Za-z0-9._\-]+)""", RegexOption.IGNORE_CASE)
    private val tzRegex = Regex("""TZ\s*[:=]?\s*([EWew]?\s*[+-]?\d{1,2})""", RegexOption.IGNORE_CASE)
    private val modeRegex = Regex("""\b(GPRS|SMS)\b""", RegexOption.IGNORE_CASE)

    fun parse(input: String): St901ParseResult {
        val text = input.trim()
        if (text.isBlank()) {
            return St901ParseResult.Error("অনুগ্রহ করে ST-901 থেকে আসা SMS বা লোকেশন লিংক পেস্ট করুন।")
        }

        val coordMatch = mapsCoordRegex.find(text)
            ?: latLonLabeledRegex.find(text)
            ?: plainPairRegex.find(text)

        if (coordMatch != null) {
            val lat = coordMatch.groupValues[1].toDoubleOrNull()
            val lng = coordMatch.groupValues[2].toDoubleOrNull()
            if (lat != null && lng != null && lat in -90.0..90.0 && lng in -180.0..180.0) {
                val speed = speedRegex.find(text)?.groupValues?.get(1)?.toFloatOrNull() ?: 0f
                val bat = batteryRegex.find(text)?.groupValues?.get(1)?.toIntOrNull()
                val fix = fixRegex.find(text)?.groupValues?.get(1)?.uppercase(Locale.US) ?: "A"
                val id = idRegex.find(text)?.groupValues?.get(1).orEmpty()
                val dateStr = dateRegex.find(text)?.groupValues?.get(1).orEmpty()
                val timeStr = timeRegex.find(text)?.groupValues?.get(1).orEmpty()
                val deviceTime = listOf(dateStr, timeStr).filter { it.isNotBlank() }.joinToString(" ")
                return St901ParseResult.Location(
                    ParsedSt901Location(
                        latitude = lat,
                        longitude = lng,
                        speedKmh = speed,
                        batteryLevel = bat,
                        fixStatus = fix,
                        deviceTimeLabel = deviceTime.ifBlank {
                            SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(System.currentTimeMillis())
                        },
                        deviceReportedId = id,
                        rawMessage = text
                    )
                )
            }
        }

        // Try RCONF configuration reply parsing
        if (text.contains("ID", ignoreCase = true) ||
            text.contains("APN", ignoreCase = true) ||
            text.contains("IP", ignoreCase = true) ||
            text.contains("RCONF", ignoreCase = true)
        ) {
            val ipPort = ipPortRegex.find(text)
            val cfg = ParsedSt901Config(
                deviceId = idRegex.find(text)?.groupValues?.get(1),
                mode = modeRegex.find(text)?.groupValues?.get(1)?.uppercase(Locale.US),
                serverHost = ipPort?.groupValues?.get(1),
                serverPort = ipPort?.groupValues?.get(2)?.toIntOrNull(),
                apn = apnRegex.find(text)?.groupValues?.get(1),
                timezone = tzRegex.find(text)?.groupValues?.get(1)?.uppercase(Locale.US)?.replace(" ", "")
            )
            if (cfg.deviceId != null || cfg.serverHost != null || cfg.apn != null || cfg.mode != null) {
                return St901ParseResult.Config(cfg, text)
            }
        }

        return St901ParseResult.Error(
            "লোকেশন পাওয়া যায়নি। উদাহরণ: http://maps.google.com/maps?q=+23.8103,+90.4125"
        )
    }

    fun normalizePassword(password: String): String {
        val digits = password.filter { it.isDigit() }
        return if (digits.length == 4) digits else "0000"
    }

    fun buildCommandCatalog(device: TrackerDeviceEntity): List<St901CommandSpec> {
        val pw = normalizePassword(device.smsPassword)
        val apn = device.apn.trim().ifBlank { "gpinternet" }
        val host = device.serverHost.trim().ifBlank { "45.112.204.245" }
        val port = if (device.serverPort in 1..65535) device.serverPort else 8090
        val tz = device.timezoneOffset.trim().ifBlank { "E06" }.uppercase(Locale.US)

        return listOf(
            // Location & Info
            St901CommandSpec(
                id = "loc_sms",
                category = CommandCategory.LOCATION,
                titleBn = "লোকেশন নিন (SMS লিংক)",
                descriptionBn = "ট্র্যাকারটি Google Maps লিংক, স্পিড ও ব্যাটারি স্ট্যাটাস সহ রিপ্লাই দেবে।",
                smsText = "669$pw"
            ),
            St901CommandSpec(
                id = "loc_call",
                category = CommandCategory.LOCATION,
                titleBn = "কল করে লোকেশন নিন",
                descriptionBn = "ট্র্যাকারে কল করলে এটি রিং কেটে অটোমেটিক লোকেশন SMS পাঠাবে।",
                smsText = device.simNumber.ifBlank { "SIM নম্বর সেট করুন" },
                isDialAction = true
            ),
            St901CommandSpec(
                id = "read_conf",
                category = CommandCategory.LOCATION,
                titleBn = "কনফিগারেশন ও স্ট্যাটাস (RCONF)",
                descriptionBn = "ডিভাইস ID, মোড, APN, সার্ভার IP, পোর্ট ও টাইমজোন দেখতে পাঠান।",
                smsText = "RCONF"
            ),
            // Network & Mode
            St901CommandSpec(
                id = "mode_sms",
                category = CommandCategory.NETWORK,
                titleBn = "SMS মোড চালু করুন",
                descriptionBn = "ইন্টারনেট ছাড়াই শুধু SMS-এ ট্র্যাক করতে ব্যবহার করুন (ব্যাটারি ও ডেটা সাশ্রয় হয়)।",
                smsText = "700$pw"
            ),
            St901CommandSpec(
                id = "mode_gprs",
                category = CommandCategory.NETWORK,
                titleBn = "GPRS / অনলাইন মোড চালু",
                descriptionBn = "SinoTrack Pro বা Traccar সার্ভারে লাইভ ডেটা পাঠানোর জন্য ইন্টারনেট মোড।",
                smsText = "710$pw"
            ),
            St901CommandSpec(
                id = "set_apn",
                category = CommandCategory.NETWORK,
                titleBn = "সিম APN সেট করুন",
                descriptionBn = "ট্র্যাকারের সিমের ইন্টারনেট চালুর জন্য APN কনফিগার করুন।",
                smsText = "803$pw $apn"
            ),
            St901CommandSpec(
                id = "set_server",
                category = CommandCategory.NETWORK,
                titleBn = "সার্ভার IP ও পোর্ট সেট করুন",
                descriptionBn = "SinoTrack Pro (45.112.204.245 8090) বা আপনার নিজস্ব Traccar সার্ভারে যুক্ত করুন।",
                smsText = "804$pw $host $port"
            ),
            St901CommandSpec(
                id = "set_tz",
                category = CommandCategory.NETWORK,
                titleBn = "বাংলাদেশ টাইমজোন (UTC+6)",
                descriptionBn = "সঠিক সময় লগ করার জন্য ট্র্যাকারের ঘড়ি সেট করুন।",
                smsText = "896$pw $tz"
            ),
            // Security & Engine
            St901CommandSpec(
                id = "geo_on",
                category = CommandCategory.SECURITY,
                titleBn = "জিও-ফেন্স অ্যালার্ট চালু",
                descriptionBn = "নির্ধারিত এলাকার বাইরে গাড়ি গেলে অ্যাডমিন নম্বরে SMS অ্যালার্ট আসবে।",
                smsText = "211$pw"
            ),
            St901CommandSpec(
                id = "geo_off",
                category = CommandCategory.SECURITY,
                titleBn = "জিও-ফেন্স অ্যালার্ট বন্ধ",
                descriptionBn = "জিও-ফেন্স সীমানা অ্যালার্ট নিষ্ক্রিয় করুন।",
                smsText = "210$pw"
            ),
            St901CommandSpec(
                id = "engine_cut",
                category = CommandCategory.SECURITY,
                titleBn = "ইঞ্জিন / ফুয়েল বন্ধ করুন",
                descriptionBn = "রিলে যুক্ত ৪-পিন ST-901 মডেলে রিমোটভাবে গাড়ির ইঞ্জিন বন্ধ করে।",
                smsText = "940$pw",
                isDangerous = true,
                safetyNoteBn = "নিরাপত্তা নোট: দুর্ঘটনা এড়াতে গাড়ির গতি ২০ কিমি/ঘণ্টার নিচে থাকলেই কেবল ST-901 ইঞ্জিন বন্ধ করে। রিলে ইনস্টল করা থাকতে হবে।"
            ),
            St901CommandSpec(
                id = "engine_restore",
                category = CommandCategory.SECURITY,
                titleBn = "ইঞ্জিন / ফুয়েল চালু করুন",
                descriptionBn = "বন্ধ থাকা ইঞ্জিনের পাওয়ার বা ফুয়েল লাইন পুনরায় সচল করুন।",
                smsText = "941$pw"
            )
        )
    }

    val bangladeshApnPresets = listOf(
        "GP" to "gpinternet",
        "Robi/Airtel" to "internet",
        "Banglalink" to "blweb",
        "Teletalk" to "wap"
    )
}
