package com.tapachula.salud.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import androidx.core.content.ContextCompat
import com.tapachula.salud.data.local.FichaMedicaIce
import com.tapachula.salud.domain.model.CentroSalud
import java.text.Normalizer
import java.time.DayOfWeek
import java.time.LocalDateTime
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

enum class EstadoHorario(val etiqueta: String) {
    ABIERTO_24H("Abierto 24h"),
    ABIERTO("Abierto ahora"),
    CERRADO("Cerrado ahora"),
    CONSULTAR("Ver horario")
}

object CentroActionsHelper {

    fun normalizarTexto(texto: String): String {
        return Normalizer.normalize(texto, Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .lowercase()
    }

    fun llamar(context: Context, telefono: String) {
        if (telefono.isBlank()) return
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$telefono"))
        runCatching { context.startActivity(intent) }
    }

    /** Marca automáticamente al 911 tras enviar SOS (usa CALL_PHONE si está permitido, o abre marcador listo). */
    fun llamarEmergenciaDirecta(context: Context) {
        val tieneCallPhone = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED
        if (tieneCallPhone) {
            val callIntent = Intent(Intent.ACTION_CALL, Uri.parse("tel:911")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (runCatching { context.startActivity(callIntent) }.isSuccess) {
                return
            }
        }
        val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:911")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(dialIntent) }
    }

    fun abrirEnlace(context: Context, url: String) {
        if (url.isBlank()) return
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        runCatching { context.startActivity(intent) }
    }

    fun comoLlegar(context: Context, centro: CentroSalud) {
        val gmmUri = Uri.parse(
            "geo:${centro.latitud},${centro.longitud}?q=${centro.latitud},${centro.longitud}(${Uri.encode(centro.nombre)})"
        )
        val mapIntent = Intent(Intent.ACTION_VIEW, gmmUri)
        runCatching {
            context.startActivity(mapIntent)
        }.onFailure {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://www.google.com/maps/dir/?api=1&destination=${centro.latitud},${centro.longitud}")
            )
            runCatching { context.startActivity(webIntent) }
        }
    }

    fun compartirCentro(context: Context, centro: CentroSalud) {
        val sb = StringBuilder()
        sb.appendLine("🏥 *${centro.nombre}*")
        sb.appendLine("Categoría: ${centro.tipo.etiqueta}")
        sb.appendLine("Dirección: ${centro.direccion}")
        if (centro.telefono.isNotBlank()) {
            sb.appendLine("Teléfono: ${centro.telefono}")
        }
        sb.appendLine("Horario: ${centro.horario}")
        sb.append("Ubicación GPS: https://maps.google.com/?q=${centro.latitud},${centro.longitud}")
        compartirTexto(context, sb.toString(), "Compartir unidad médica")
    }

    fun reportarCambioCentro(context: Context, centro: CentroSalud, motivo: String, detalle: String) {
        val texto = buildString {
            appendLine("📋 Reporte de actualización — Salud Tapachula")
            appendLine("Unidad: ${centro.nombre} (ID: ${centro.id})")
            appendLine("Motivo: $motivo")
            if (detalle.isNotBlank()) appendLine("Detalle sugerido: $detalle")
            append("Teléfono registrado actual: ${centro.telefono.ifBlank { "Sin teléfono" }}")
        }
        compartirTexto(context, texto, "Enviar reporte de cambio")
    }

    fun compartirTexto(context: Context, texto: String, chooserTitle: String = "Compartir") {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, texto)
        }
        runCatching {
            context.startActivity(Intent.createChooser(sendIntent, chooserTitle))
        }
    }

    fun crearIntentAlertaSos(
        fichaIce: FichaMedicaIce,
        ubicacion: Pair<Double, Double>?
    ): Intent {
        val mensaje = buildString {
            appendLine("🆘 *ALERTA SOS DE EMERGENCIA — Salud Tapachula*")
            appendLine("Necesito ayuda médica urgente.")
            if (ubicacion != null) {
                appendLine("📍 Mi ubicación GPS actual: https://maps.google.com/?q=${ubicacion.first},${ubicacion.second}")
            } else {
                appendLine("📍 Ubicación GPS no disponible en este instante (permiso/señal).")
            }
            if (fichaIce.estaCompleta()) {
                appendLine()
                appendLine("🪪 *Datos Médicos (ICE):*")
                if (fichaIce.nombreCompleto.isNotBlank()) appendLine("• Paciente: ${fichaIce.nombreCompleto}")
                if (fichaIce.tipoSangre.isNotBlank()) appendLine("• Tipo de sangre: ${fichaIce.tipoSangre}")
                if (fichaIce.alergias.isNotBlank()) appendLine("• Alergias: ${fichaIce.alergias}")
                if (fichaIce.padecimientos.isNotBlank()) appendLine("• Padecimientos: ${fichaIce.padecimientos}")
                if (fichaIce.nssOCurp.isNotBlank()) appendLine("• NSS / CURP: ${fichaIce.nssOCurp}")
                if (fichaIce.contactoNombre.isNotBlank() || fichaIce.contactoTelefono.isNotBlank()) {
                    append("• Contacto ICE: ${fichaIce.contactoNombre} ${fichaIce.contactoTelefono}")
                }
            }
        }.trim()
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, mensaje)
        }
        return Intent.createChooser(sendIntent, "Enviar Alerta SOS (y después llamar al 911)")
    }

    fun enviarAlertaSos(
        context: Context,
        fichaIce: FichaMedicaIce,
        ubicacion: Pair<Double, Double>?
    ) {
        val chooser = crearIntentAlertaSos(fichaIce, ubicacion)
        runCatching { context.startActivity(chooser) }
    }

    /** Expande términos cotidianos o síntomas a palabras clave del catálogo médico. */
    fun coincidePorSintomaOServicio(centro: CentroSalud, queryNormalizada: String): Boolean {
        val mapaSintomas = listOf(
            listOf("muela", "diente", "dental", "odontolog") to listOf("dental", "odontolog", "salud bucal", "clinica"),
            listOf("embarazo", "parto", "bebe", "gineco") to listOf("ginecolog", "obstetric", "materno", "perinatal", "embarazo"),
            listOf("rayos x", "radiografia", "placa", "ultrasonido", "tomografia") to listOf("rayos x", "ultrasonido", "imagenolog", "laboratorio", "diagnostico"),
            listOf("vacuna", "inyeccion", "inmunizacion") to listOf("vacuna", "inmunizacion", "centro de salud", "veterinari"),
            listOf("esterilizacion", "rabia", "perro", "gato", "mascota", "animal") to listOf("veterinari", "zoonosis", "mascota", "antirrabic"),
            listOf("dengue", "fiebre", "suero", "deshidratacion") to listOf("urgencias", "consulta", "farmacia", "vida suero"),
            listOf("diabetes", "azucar", "insulina", "presion", "hipertension") to listOf("cronic", "glucosa", "medicina interna", "farmacia"),
            listOf("pecho", "infarto", "accidente", "fractura", "herida") to listOf("urgencias", "hospital", "cirugia", "traumatolog")
        )

        val haystack = normalizarTexto(
            "${centro.nombre} ${centro.tipo.etiqueta} ${centro.localidad} ${centro.direccion} ${centro.servicios.joinToString(" ")}"
        )
        if (haystack.contains(queryNormalizada)) return true

        val palabrasExtra = mapaSintomas
            .filter { (triggers, _) -> triggers.any { queryNormalizada.contains(it) } }
            .flatMap { it.second }

        return palabrasExtra.any { haystack.contains(it) }
    }

    fun tienePermisoUbicacion(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    fun obtenerUltimaUbicacion(context: Context): Pair<Double, Double>? {
        if (!tienePermisoUbicacion(context)) return null
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        var bestLocation: Location? = null
        for (provider in providers) {
            val loc = runCatching { lm.getLastKnownLocation(provider) }.getOrNull() ?: continue
            if (bestLocation == null || loc.accuracy < bestLocation.accuracy) {
                bestLocation = loc
            }
        }
        return bestLocation?.let { it.latitude to it.longitude }
    }

    fun calcularDistanciaKm(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double
    ): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2.0) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2.0)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    fun formatearDistancia(distanciaKm: Double): String {
        return if (distanciaKm < 1.0) {
            val metros = (distanciaKm * 1000).toInt().coerceAtLeast(10)
            "A $metros m"
        } else {
            String.format("A %.1f km", distanciaKm)
        }
    }

    /** Evalúa de forma aproximada si la unidad atiende en el día y hora actual de Tapachula. */
    fun evaluarEstadoHorario(centro: CentroSalud, ahora: LocalDateTime = LocalDateTime.now()): EstadoHorario {
        val texto = normalizarTexto(centro.horario)
        if (centro.esUrgencias24h || texto.contains("24 horas") || texto.contains("24h")) {
            return EstadoHorario.ABIERTO_24H
        }

        val day = ahora.dayOfWeek
        val soloLunesAViernes = texto.contains("lunes a viernes") && !texto.contains("sabado") && !texto.contains("domingo")
        if (soloLunesAViernes && (day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY)) {
            return EstadoHorario.CERRADO
        }

        val lunesASabado = texto.contains("lunes a sabado") && !texto.contains("domingo")
        if (lunesASabado && day == DayOfWeek.SUNDAY) {
            return EstadoHorario.CERRADO
        }

        // Si menciona horario específico de sábado (ej. "Sábado 09:00 - 14:00") cuando es sábado
        val segmentParaHoy = if (day == DayOfWeek.SATURDAY && texto.contains("sabado")) {
            texto.substringAfter("sabado")
        } else if (day == DayOfWeek.SUNDAY && texto.contains("domingo")) {
            texto.substringAfter("domingo")
        } else {
            texto
        }

        val match = Regex("""(\d{1,2}):(\d{2})\s*[-–a]\s*(\d{1,2}):(\d{2})""").find(segmentParaHoy)
            ?: return EstadoHorario.CONSULTAR

        val hInicio = match.groupValues[1].toIntOrNull() ?: return EstadoHorario.CONSULTAR
        val mInicio = match.groupValues[2].toIntOrNull() ?: 0
        val hFin = match.groupValues[3].toIntOrNull() ?: return EstadoHorario.CONSULTAR
        val mFin = match.groupValues[4].toIntOrNull() ?: 0

        val minutosAhora = ahora.hour * 60 + ahora.minute
        val minutosInicio = hInicio * 60 + mInicio
        val minutosFin = if (hFin <= hInicio) (hFin + 24) * 60 + mFin else hFin * 60 + mFin

        return if (minutosAhora in minutosInicio..minutosFin) {
            EstadoHorario.ABIERTO
        } else {
            EstadoHorario.CERRADO
        }
    }
}
