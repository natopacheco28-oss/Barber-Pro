package com.barberpro.app.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.net.URLEncoder

object WhatsAppHelper {
    fun normalizePhone(phone: String, defaultCountryCode: String = "52"): String {
        var digits = phone.replace(Regex("[^0-9]"), "")
        if (digits.startsWith("00")) digits = digits.substring(2)
        if (digits.length == 10 && !digits.startsWith(defaultCountryCode)) {
            digits = defaultCountryCode + digits
        }
        if (digits.startsWith("0") && digits.length == 11) {
            digits = defaultCountryCode + digits.substring(1)
        }
        // avoid duplicate country code
        if (digits.startsWith(defaultCountryCode + defaultCountryCode)) {
            digits = digits.substring(defaultCountryCode.length)
        }
        return digits
    }

    fun buildLink(phone: String, message: String): String {
        val normalized = normalizePhone(phone)
        val encoded = URLEncoder.encode(message, "UTF-8").replace("+", "%20")
        return "https://wa.me/$normalized?text=$encoded"
    }

    fun openWhatsApp(context: Context, phone: String, message: String): Boolean {
        val url = buildLink(phone, message)
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            // fallback to sharesheet
            val share = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(share, "Compartir"))
            false
        }
    }

    fun isWhatsAppInstalled(context: Context): Boolean {
        return try {
            context.packageManager.getPackageInfo("com.whatsapp", 0)
            true
        } catch (e: Exception) { false }
    }

    fun confirmationMessage(
        clientName: String,
        businessName: String,
        service: String,
        date: String,
        time: String,
        barber: String
    ): String = "¡Hola, $clientName! 💈\n\nTe confirmamos que tu cita en $businessName ha sido agendada correctamente.\n\n✂️ Servicio: $service\n📅 Fecha: $date\n🕒 Hora: $time\n💈 Barbero: $barber\n\n¡Te esperamos!\n\nGracias por tu preferencia."

    fun reminderMessage(
        clientName: String,
        businessName: String,
        service: String,
        date: String,
        time: String
    ): String = "¡Hola, $clientName! 💈\n\nTe recordamos que tienes una cita programada en $businessName.\n\n✂️ Servicio: $service\n📅 Fecha: $date\n🕒 Hora: $time\n\n¡Te esperamos! No olvides tu cita."
}