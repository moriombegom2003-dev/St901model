package com.example.data

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import java.util.Locale

object IntentHelpers {

    fun openSmsCommand(context: Context, simNumber: String, message: String): Boolean {
        val cleanNumber = simNumber.trim()
        val uri = Uri.parse("smsto:${Uri.encode(cleanNumber)}")
        val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
            putExtra("sms_body", message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrElse {
            Toast.makeText(context, "SMS অ্যাপ খোলা যায়নি", Toast.LENGTH_SHORT).show()
            false
        }
    }

    fun dialTracker(context: Context, simNumber: String): Boolean {
        val cleanNumber = simNumber.trim()
        if (cleanNumber.isBlank()) {
            Toast.makeText(context, "আগে সেটআপ/ট্র্যাকার ট্যাবে সিম নম্বর সেভ করুন", Toast.LENGTH_SHORT).show()
            return false
        }
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(cleanNumber)}")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrElse {
            Toast.makeText(context, "ডায়ালার খোলা যায়নি", Toast.LENGTH_SHORT).show()
            false
        }
    }

    fun openInGoogleMaps(context: Context, lat: Double, lng: Double, label: String = "ST-901") {
        val formattedLat = String.format(Locale.US, "%.6f", lat)
        val formattedLng = String.format(Locale.US, "%.6f", lng)
        val geoUri = Uri.parse("geo:$formattedLat,$formattedLng?q=$formattedLat,$formattedLng(${Uri.encode(label)})")
        val mapIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
            setPackage("com.google.android.apps.maps")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launched = runCatching {
            context.startActivity(mapIntent)
            true
        }.getOrDefault(false)

        if (!launched) {
            val webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=$formattedLat,$formattedLng")
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, webUri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }.onFailure {
                Toast.makeText(context, "Google Maps খোলা যায়নি", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun openGoogleMapsTraffic(context: Context, lat: Double, lng: Double, zoom: Int = 15) {
        val fLat = String.format(Locale.US, "%.6f", lat)
        val fLng = String.format(Locale.US, "%.6f", lng)
        // data=!5m1!1e1 enables the real live traffic overlay in Google Maps app & web
        val trafficUri = Uri.parse("https://www.google.com/maps/@$fLat,$fLng,${zoom}z/data=!5m1!1e1")
        val gmapsIntent = Intent(Intent.ACTION_VIEW, trafficUri).apply {
            setPackage("com.google.android.apps.maps")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launched = runCatching {
            context.startActivity(gmapsIntent)
            true
        }.getOrDefault(false)

        if (!launched) {
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, trafficUri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }.onFailure {
                Toast.makeText(context, "Google Maps লাইভ ট্রাফিক খোলা যায়নি", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun openGoogleMapsDirections(context: Context, lat: Double, lng: Double) {
        val fLat = String.format(Locale.US, "%.6f", lat)
        val fLng = String.format(Locale.US, "%.6f", lng)
        val navUri = Uri.parse("google.navigation:q=$fLat,$fLng")
        val navIntent = Intent(Intent.ACTION_VIEW, navUri).apply {
            setPackage("com.google.android.apps.maps")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launched = runCatching {
            context.startActivity(navIntent)
            true
        }.getOrDefault(false)

        if (!launched) {
            val webDir = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$fLat,$fLng")
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, webDir).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }.onFailure {
                Toast.makeText(context, "দিকনির্দেশনা খোলা যায়নি", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun shareLocation(context: Context, lat: Double, lng: Double, deviceName: String) {
        val link = String.format(Locale.US, "https://maps.google.com/?q=%.6f,%.6f", lat, lng)
        val text = "$deviceName লোকেশন:\n$link"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(intent, "লোকেশন শেয়ার করুন").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, "কপি হয়েছে: $text", Toast.LENGTH_SHORT).show()
    }

    fun readClipboardText(context: Context): String {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val item = clipboard.primaryClip?.getItemAt(0) ?: return ""
        return item.coerceToText(context)?.toString().orEmpty()
    }
}
