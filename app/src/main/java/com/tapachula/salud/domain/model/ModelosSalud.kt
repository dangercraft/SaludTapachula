package com.tapachula.salud.domain.model

enum class TipoCentro(val etiqueta: String, val colorHex: Long) {
    HOSPITAL_URGENCIAS("Hospitales 24h", 0xFFFF3B30L),
    CLINICA_IMSS("IMSS", 0xFF00796BL),
    CLINICA_ISSSTE("ISSSTE / ISSTECH", 0xFF0A84FFL),
    CRUZ_ROJA("Cruz Roja", 0xFFD32F2FL),
    CENTRO_SALUD("Centros Públicos", 0xFF0D9488L),
    CLINICA_PRIVADA("Clínicas Privadas", 0xFF5856D6L),
    LABORATORIO("Laboratorios y Estudios", 0xFF0284C7L),
    DENTAL("Clínicas Dentales", 0xFF0891B2L),
    ESPECIALIDADES("Especialistas", 0xFF7C3AEDL),
    FARMACIA_CLINICA("Farmacias y Consultorios", 0xFF2E7D32L),
    VETERINARIA("Salud Animal", 0xFFE67E22L)
}

data class CentroSalud(
    val id: String,
    val nombre: String,
    val tipo: TipoCentro,
    val direccion: String,
    val localidad: String,
    val telefono: String,
    val telefonoAlternativo: String? = null,
    val horario: String,
    val servicios: List<String>,
    val latitud: Double,
    val longitud: Double,
    val esUrgencias24h: Boolean = false,
    val enlaceCitasWeb: String? = null
)

data class ContactoEmergencia(
    val id: String,
    val titulo: String,
    val entidad: String,
    val telefono: String,
    val telefonoAlternativo: String? = null,
    val descripcion: String,
    val disponibilidad: String = "24 Horas / 365 Días",
    val esPrioritario: Boolean = false
)

data class PortalCita(
    val id: String,
    val institucion: String,
    val titulo: String,
    val tipoPoblacion: String,
    val urlWeb: String,
    val urlRespaldo: String? = null,
    val telefonoCitas: String?,
    val requisitos: List<String>,
    val instrucciones: String
)

data class ConsejoSalud(
    val id: String,
    val categoria: String,
    val titulo: String,
    val descripcion: String,
    val recomendaciones: List<String>,
    val cuandoAcudirAUrgencias: String
)

data class GuiaPrimerosAuxilios(
    val id: String,
    val titulo: String,
    val nivelUrgencia: String,
    val resumen: String,
    val pasos: List<String>,
    val noHacer: List<String>
)
