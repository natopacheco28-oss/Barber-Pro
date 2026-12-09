package com.barberpro.app.printer

import android.content.Context
import android.graphics.Bitmap
import com.barberpro.app.data.local.entities.BusinessEntity
import com.barberpro.app.data.repository.BusinessRepository
import com.barberpro.app.util.DateUtils
import com.barberpro.app.util.LogoStore
import com.barberpro.app.util.TicketOptions
import com.barberpro.app.util.TicketPrefs
import kotlinx.coroutines.flow.firstOrNull

/** Datos del negocio y opciones que usa el ticket. */
data class TicketContext(
    val business: BusinessEntity,
    val options: TicketOptions,
    val logo: Bitmap?
)

/**
 * Encabezado y pie comunes de todos los tickets.
 * El pie muestra los datos reales del negocio y después el mensaje
 * final que el negocio configuró en Ajustes.
 */
object TicketPrinter {

    suspend fun load(context: Context): TicketContext {
        val container = (context.applicationContext as com.barberpro.app.BarberProApp).container
        val business = try {
            BusinessRepository(container).get().firstOrNull()
        } catch (e: Exception) {
            null
        } ?: BusinessEntity()
        val options = try {
            TicketPrefs.options(context).firstOrNull()
        } catch (e: Exception) {
            null
        } ?: TicketOptions()
        val logo = if (options.showLogo) LogoStore.loadScaled(business.logoPath, maxPx = 512) else null
        return TicketContext(business, options, logo)
    }

    /** Encabezado: logo, nombre, dirección, contacto y nota superior. */
    suspend fun printHeader(pm: PrinterManager, t: TicketContext) {
        val b = t.business
        val widthDots = if (t.options.paperWidthMm == 58) 384 else 576
        pm.init(center = false)
        t.logo?.let { pm.printLogo(it, widthDots) }
        pm.alignCenter(true)
        pm.bold(true)
        pm.printText(b.name.ifBlank { "Barber Pro" })
        pm.bold(false)
        b.address.trim().takeIf { it.isNotBlank() }?.let { pm.printText(it) }
        contactLine(b)?.let { pm.printText(it) }
        b.email.trim().takeIf { it.isNotBlank() }?.let { pm.printText(it) }
        t.options.headerNote.trim().takeIf { it.isNotBlank() }?.let { pm.printText(it) }
        pm.alignCenter(false)
    }

    /**
     * Bloque de identificación del comprobante: título, folio, fecha y hora.
     * La fecha y la hora siempre salen en formato 12 h (ej. 6:05 PM) y el
     * folio es corto, nunca una fecha completa.
     */
    suspend fun printReceiptInfo(
        pm: PrinterManager,
        title: String,
        folio: String,
        date: String,
        time: String
    ) {
        pm.printText("--------------------------------")
        pm.alignCenter(true)
        pm.bold(true)
        pm.printText(title)
        pm.bold(false)
        pm.alignCenter(false)
        folio.trim().takeIf { it.isNotBlank() }?.let { pm.printText("Folio: $it") }
        pm.printText("Fecha: ${DateUtils.formatDateShort(date)}")
        pm.printText("Hora: ${DateUtils.formatTime(time)}")
        pm.printText("--------------------------------")
    }

    /** Pie: datos reales del negocio y el mensaje final configurado. */
    suspend fun printFooter(pm: PrinterManager, t: TicketContext) {
        val b = t.business
        pm.printText("--------------------------------")
        pm.alignCenter(true)
        pm.bold(true)
        pm.printText(b.name.ifBlank { "Barber Pro" })
        pm.bold(false)
        b.address.trim().takeIf { it.isNotBlank() }?.let { pm.printText(it) }
        contactLine(b)?.let { pm.printText(it) }
        b.email.trim().takeIf { it.isNotBlank() }?.let { pm.printText(it) }
        t.options.footer.trim().takeIf { it.isNotBlank() }?.let {
            pm.printText("--------------------------------")
            pm.printText(it)
        }
        pm.alignCenter(false)
    }

    fun contactLine(b: BusinessEntity): String? = listOfNotNull(
        b.phone.trim().takeIf { it.isNotBlank() }?.let { "Tel: $it" },
        b.whatsapp.trim().takeIf { it.isNotBlank() && it != b.phone.trim() }?.let { "WhatsApp: $it" }
    ).joinToString("  ·  ").takeIf { it.isNotBlank() }
}
