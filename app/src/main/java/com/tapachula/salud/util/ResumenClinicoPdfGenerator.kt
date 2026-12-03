package com.tapachula.salud.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.tapachula.salud.data.alarms.MedicationAlarmManager
import com.tapachula.salud.data.alarms.TipoRecordatorio
import com.tapachula.salud.data.cartilla.CartillaDigitalManager
import com.tapachula.salud.data.citas.CitasAgendaManager
import com.tapachula.salud.data.local.TipoSignoVital
import com.tapachula.salud.data.local.UserHealthPrefsManager
import com.tapachula.salud.presentation.theme.AppStrings
import com.tapachula.salud.presentation.theme.StringsEs
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generador nativo de Resumen Clínico en PDF (android.graphics.pdf.PdfDocument, 0 KB extra en APK).
 * Crea un documento limpio de 1 página listo para entregar en consulta médica o compartir por WhatsApp.
 */
object ResumenClinicoPdfGenerator {

    fun generarYCompartir(
        context: Context,
        userHealthPrefsManager: UserHealthPrefsManager,
        alarmManager: MedicationAlarmManager,
        cartillaManager: CartillaDigitalManager,
        citasManager: CitasAgendaManager,
        strings: AppStrings = StringsEs
    ): Boolean {
        return runCatching {
            val perfil = userHealthPrefsManager.perfilActivo.value
            val ficha = userHealthPrefsManager.fichaIce.value
            val cartilla = cartillaManager.cartillas.value[perfil]
            val meds = alarmManager.recordatorios.value.filter {
                it.activo && it.tipo == TipoRecordatorio.MEDICAMENTO && it.perfilPersona == perfil
            }
            val vitales = userHealthPrefsManager.lecturasVitales.value
                .filter { it.perfil == perfil }
                .sortedByDescending { it.timestampMs }
                .take(8)
            val citasProx = citasManager.citas.value
                .filter { it.perfil == perfil && it.fechaHoraMs >= System.currentTimeMillis() - 86_400_000L }
                .take(3)

            val doc = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 72 dpi
            val page = doc.startPage(pageInfo)
            val canvas = page.canvas

            val headerBg = Paint().apply { color = Color.parseColor("#00796B") }
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 18f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val subHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E0F2F1")
                textSize = 10.5f
            }
            val secPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#00796B")
                textSize = 12.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1E293B")
                textSize = 10.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#334155")
                textSize = 10.5f
            }
            val linePaint = Paint().apply {
                color = Color.parseColor("#CBD5E1")
                strokeWidth = 1f
            }
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#64748B")
                textSize = 8.5f
            }

            // Encabezado teal
            canvas.drawRect(0f, 0f, 595f, 82f, headerBg)
            canvas.drawText(strings["pdf_header_title"], 36f, 36f, titlePaint)
            val fmtNow = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
            canvas.drawText(
                "${strings["app_title"]} · Tapachula, Chiapas · ${strings.perfilNombre(perfil)} · $fmtNow",
                36f,
                58f,
                subHeaderPaint
            )

            var y = 108f
            fun drawWrapped(text: String, x: Float = 36f, maxWidth: Float = 520f, paint: Paint = bodyPaint) {
                val words = text.split(" ")
                var line = ""
                for (w in words) {
                    val candidate = if (line.isEmpty()) w else "$line $w"
                    if (paint.measureText(candidate) > maxWidth) {
                        canvas.drawText(line, x, y, paint)
                        y += 15f
                        line = w
                    } else {
                        line = candidate
                    }
                }
                if (line.isNotEmpty()) {
                    canvas.drawText(line, x, y, paint)
                    y += 15f
                }
            }

            fun drawSection(title: String) {
                if (y > 760f) return
                y += 6f
                canvas.drawText(title, 36f, y, secPaint)
                y += 5f
                canvas.drawLine(36f, y, 559f, y, linePaint)
                y += 16f
            }

            // 1. Datos del Paciente e ICE
            drawSection("1. ${strings["pdf_sec_patient"]}")
            val nombre = ficha.nombreCompleto.ifBlank { cartilla?.nombreCompleto.orEmpty() }.ifBlank { strings.perfilNombre(perfil) }
            val sangre = ficha.tipoSangre.ifBlank { cartilla?.tipoSangre.orEmpty() }.ifBlank { "—" }
            val nss = ficha.nssOCurp.ifBlank { cartilla?.curp.orEmpty() }.ifBlank { "—" }
            drawWrapped("${strings["ice_nombre"]}: $nombre    |    ${strings["ice_tipo_sangre"]}: $sangre", paint = labelPaint)
            drawWrapped("CURP / NSS: $nss" + (if (!cartilla?.unidadMedica.isNullOrBlank()) "    |    ${cartilla?.unidadMedica}" else ""))
            drawWrapped("${strings["ice_alergias"]}: ${ficha.alergias.ifBlank { "Ninguna registrada" }}")
            drawWrapped("${strings["ice_padecimientos"]}: ${ficha.padecimientos.ifBlank { "Ninguno registrado" }}")
            if (ficha.contactoNombre.isNotBlank() || ficha.contactoTelefono.isNotBlank()) {
                drawWrapped("ICE: ${ficha.contactoNombre} (${ficha.contactoTelefono})")
            }

            // 2. Medicamentos activos
            drawSection("2. ${strings["pdf_sec_meds"]} (${meds.size})")
            if (meds.isEmpty()) {
                drawWrapped(strings["pdf_none_recorded"])
            } else {
                meds.take(8).forEach { m ->
                    val freq = if (m.cadaHoras > 0) "c/${m.cadaHoras}h" else "Única"
                    val stock = m.pastillasRestantes?.let { " · Restan: $it" } ?: ""
                    drawWrapped("• ${m.nombre} — ${m.dosis} ($freq)$stock")
                }
            }

            // 3. Últimos Signos Vitales
            drawSection("3. ${strings["pdf_sec_vitals"]} (${vitales.size})")
            val fmtShort = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault())
            if (vitales.isEmpty()) {
                drawWrapped(strings["pdf_none_recorded"])
            } else {
                vitales.forEach { v ->
                    val valorStr = when (v.tipo) {
                        TipoSignoVital.PRESION -> "${v.valorPrincipal.toInt()}/${(v.valorSecundario ?: 80.0).toInt()} mmHg"
                        TipoSignoVital.GLUCOSA -> "${v.valorPrincipal.toInt()} mg/dL"
                        TipoSignoVital.TEMPERATURA -> "${v.valorPrincipal} °C"
                    }
                    val sem = strings.semaforoVital(userHealthPrefsManager.evaluarSemaforo(v))
                    drawWrapped("• ${fmtShort.format(Date(v.timestampMs))} — ${strings.tipoSignoVital(v.tipo)}: $valorStr ($sem)")
                }
            }

            // 4. Vacunas de Cartilla Digital
            val vacunas = cartilla?.vacunas.orEmpty()
            drawSection("4. ${strings["pdf_sec_vaccines"]} (${vacunas.size})")
            if (vacunas.isEmpty()) {
                drawWrapped(strings["pdf_none_recorded"])
            } else {
                vacunas.take(8).forEach { vac ->
                    val info = listOf(vac.dosis, vac.fecha, vac.lote).filter { it.isNotBlank() }.joinToString(" · ")
                    drawWrapped("• ${vac.nombre}" + if (info.isNotBlank()) " ($info)" else "")
                }
            }

            // 5. Próximas citas médicas
            if (citasProx.isNotEmpty() && y < 740f) {
                drawSection("5. ${strings["pdf_sec_citas"]}")
                citasProx.forEach { c ->
                    drawWrapped("• ${fmtShort.format(Date(c.fechaHoraMs))} — ${c.especialidad} (${c.institucion})" +
                        if (c.consultorio.isNotBlank()) " · ${c.consultorio}" else "")
                }
            }

            // Pie de página
            canvas.drawLine(36f, 804f, 559f, 804f, linePaint)
            canvas.drawText(
                "Generado offline con Salud Tapachula (sevillalabs.org) · Documento informativo personal del paciente.",
                36f,
                820f,
                footerPaint
            )

            doc.finishPage(page)

            val pdfDir = File(context.cacheDir, "pdf_resumenes").apply { mkdirs() }
            val safeName = perfil.replace(Regex("[^a-zA-Z0-9]"), "_").ifBlank { "Personal" }
            val outFile = File(pdfDir, "Resumen_Clinico_${safeName}_SaludTapachula.pdf")
            FileOutputStream(outFile).use { doc.writeTo(it) }
            doc.close()

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, strings["pdf_header_title"])
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, strings["pdf_share_chooser"]))
            true
        }.getOrDefault(false)
    }
}
