package com.tapachula.salud.data.repository

import com.tapachula.salud.domain.model.CentroSalud
import com.tapachula.salud.domain.model.ConsejoSalud
import com.tapachula.salud.domain.model.ContactoEmergencia
import com.tapachula.salud.domain.model.GuiaPrimerosAuxilios
import com.tapachula.salud.domain.model.PortalCita
import com.tapachula.salud.domain.model.TipoCentro
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SaludTapachulaRepository {

    private val baseCentros: List<CentroSalud> by lazy { construirCentrosBase() }
    private val _centrosFlow = MutableStateFlow(construirCentrosBase())
    val centrosFlow: StateFlow<List<CentroSalud>> = _centrosFlow.asStateFlow()

    fun obtenerCentrosDeSalud(): List<CentroSalud> = _centrosFlow.value

    /** Fusiona unidades recibidas vía OTA manteniendo intacto el catálogo base verificado. */
    fun aplicarCentrosOta(extraCentros: List<CentroSalud>) {
        if (extraCentros.isEmpty()) {
            _centrosFlow.value = baseCentros
            return
        }
        val combinados = linkedMapOf<String, CentroSalud>()
        baseCentros.forEach { combinados[it.id] = it }
        extraCentros.forEach { combinados[it.id] = it }
        _centrosFlow.value = combinados.values.toList()
    }

    private fun construirCentrosBase(): List<CentroSalud> {
        return listOf(
            // =========================================================
            // 1. HOSPITALES PÚBLICOS 24 HORAS
            // =========================================================
            CentroSalud(
                id = "hosp_general_tapachula",
                nombre = "Hospital General de Tapachula \"Dr. Manuel Velasco Suárez\" (IMSS-Bienestar)",
                tipo = TipoCentro.HOSPITAL_URGENCIAS,
                direccion = "Carretera Tapachula - Puerto Madero Km 12.5 S/N, Zona Sur-Poniente",
                localidad = "Público · Segundo Nivel Tapachula",
                telefono = "9626281050",
                horario = "Urgencias y Hospitalización las 24 Horas / 365 Días",
                servicios = listOf(
                    "Urgencias Médicas 24 Horas",
                    "Cirugía General y Quirófano",
                    "Ginecología, Obstetricia y Neonatología",
                    "Pediatría, Medicina Interna y Traumatología",
                    "Laboratorio Clínico e Imagenología"
                ),
                latitud = 14.842575,
                longitud = -92.319002,
                esUrgencias24h = true,
                enlaceCitasWeb = "https://registro.imssbienestar.gob.mx/"
            ),
            CentroSalud(
                id = "hosp_antiguo_aeropuerto",
                nombre = "Hospital Regional Tapachula / Área Antiguo Aeropuerto (IMSS-Bienestar)",
                tipo = TipoCentro.HOSPITAL_URGENCIAS,
                direccion = "Carretera Antiguo Aeropuerto S/N, Fracc. Valle Verde / Col. Los Cerritos, C.P. 30700",
                localidad = "Público · Zona Sur-Poniente Tapachula",
                telefono = "9626281050",
                horario = "Atención Médica y Servicios Regionales 24 Horas",
                servicios = listOf(
                    "Atención Médica de Primer y Segundo Nivel",
                    "Orientación y Referencia Hospitalaria",
                    "Servicios Clínicos y Laboratorio"
                ),
                latitud = 14.886780,
                longitud = -92.290603,
                esUrgencias24h = true,
                enlaceCitasWeb = "https://registro.imssbienestar.gob.mx/"
            ),
            CentroSalud(
                id = "hrae_ciudad_salud",
                nombre = "Hospital Regional de Alta Especialidad \"Ciudad Salud\" (3er Nivel)",
                tipo = TipoCentro.HOSPITAL_URGENCIAS,
                direccion = "Carretera Tapachula - Puerto Madero Km 15+200 (Fed. 225), Col. Los Toros, C.P. 30700",
                localidad = "Público · Tercer Nivel Regional",
                telefono = "9626201100",
                telefonoAlternativo = "9621512322",
                horario = "Atención Especializada y Urgencias Referidas 24 Horas",
                servicios = listOf(
                    "Alta Especialidad Médico-Quirúrgica (con hoja de referencia)",
                    "Oncología, Cardiología y Neurocirugía",
                    "Terapia Intensiva y Urgencias Gineco-Obstétricas",
                    "Imagenología Avanzada (TAC y Resonancia)"
                ),
                latitud = 14.808045,
                longitud = -92.344568,
                esUrgencias24h = true,
                enlaceCitasWeb = "https://www.gob.mx/salud"
            ),

            // =========================================================
            // 2. SEGURIDAD SOCIAL (IMSS / ISSSTE / ISSTECH / CRUZ ROJA)
            // =========================================================
            CentroSalud(
                id = "imss_hgz1_tapachula",
                nombre = "IMSS — Hospital General de Zona No. 1 \"Nueva Frontera\" y UMF No. 11",
                tipo = TipoCentro.CLINICA_IMSS,
                direccion = "Carretera Costera y Anillo Periférico S/N, C.P. 30700",
                localidad = "Público · Derechohabientes IMSS",
                telefono = "9626261480",
                telefonoAlternativo = "8006812525",
                horario = "Consulta Medicina Familiar: 08:00 - 20:00 | Urgencias 24h",
                servicios = listOf(
                    "Medicina Familiar (UMF 11)",
                    "Urgencias Adultos y Pediatría 24h",
                    "Especialidades, Hospitalización y Farmacia IMSS",
                    "Incapacidades y Salud en el Trabajo"
                ),
                latitud = 14.919818,
                longitud = -92.265671,
                esUrgencias24h = true,
                enlaceCitasWeb = "https://citamedicadigital.imss.gob.mx/"
            ),
            CentroSalud(
                id = "issste_roberto_nettel",
                nombre = "ISSSTE — Hospital General \"Dr. Roberto Nettel Flores\"",
                tipo = TipoCentro.CLINICA_ISSSTE,
                direccion = "Avenida Tuxtepec y Calle Oaxaca S/N, Fracc. Francisco Villa, C.P. 30740",
                localidad = "Público · Derechohabientes ISSSTE",
                telefono = "9626261927",
                telefonoAlternativo = "5540001000",
                horario = "Consulta Externa: L-V 08:00 - 20:00 | Urgencias 24h",
                servicios = listOf(
                    "Medicina General y Familiar ISSSTE",
                    "Urgencias 24 Horas",
                    "Especialidades Médicas y Cirugía",
                    "Laboratorio y Farmacia Institucional"
                ),
                latitud = 14.899403,
                longitud = -92.249681,
                esUrgencias24h = true,
                enlaceCitasWeb = "https://oficinavirtual.issste.gob.mx/"
            ),
            CentroSalud(
                id = "isstech_tapachula",
                nombre = "ISSTECH — Clínica Hospital Tapachula",
                tipo = TipoCentro.CLINICA_ISSSTE,
                direccion = "Prolongación 3ª / 5ª Avenida Sur y 20ª Calle Oriente S/N, Col. Benito Juárez / Framboyanes, C.P. 30790",
                localidad = "Público · Trabajadores del Estado de Chiapas",
                telefono = "9626253063",
                telefonoAlternativo = "9626253065",
                horario = "Consulta Externa: L-V 08:00 - 20:00 | Urgencias 24h",
                servicios = listOf(
                    "Consulta Médica Familiar ISSTECH",
                    "Urgencias para Derechohabientes Estatales",
                    "Farmacia y Laboratorio Clínico",
                    "Trámites con ISSTECH Digital"
                ),
                latitud = 14.892751,
                longitud = -92.266358,
                esUrgencias24h = true,
                enlaceCitasWeb = "https://servicios.isstech.gob.mx/Isstech.php"
            ),
            CentroSalud(
                id = "cruz_roja_tapachula",
                nombre = "Cruz Roja Mexicana — Delegación Tapachula",
                tipo = TipoCentro.CRUZ_ROJA,
                direccion = "9ª Avenida Norte esq. 1ª Calle Oriente, Col. Centro, C.P. 30700",
                localidad = "Asistencia · Tapachula Centro",
                telefono = "9626261949",
                telefonoAlternativo = "9626253506",
                horario = "Servicio de Ambulancias y Urgencias 24 Horas / 365 Días",
                servicios = listOf(
                    "Atención Prehospitalaria y Ambulancias 24h",
                    "Curaciones y Primeros Auxilios",
                    "Consulta Médica General de Bajo Costo",
                    "Traslados de Urgencia"
                ),
                latitud = 14.904809,
                longitud = -92.258271,
                esUrgencias24h = true,
                enlaceCitasWeb = null
            ),

            // =========================================================
            // 3. CENTROS DE SALUD PÚBLICOS (PRIMER NIVEL)
            // =========================================================
            CentroSalud(
                id = "jurisdiccion_vii_tapachula",
                nombre = "Jurisdicción Sanitaria VII y Centro de Salud Urbano Tapachula",
                tipo = TipoCentro.CENTRO_SALUD,
                direccion = "Carretera Antiguo Aeropuerto S/N, Col. Nuevo Milenio / Los Cerritos, C.P. 30797",
                localidad = "Público · Primer Nivel / Salud Pública",
                telefono = "9626281050",
                horario = "Lunes a Viernes de 08:00 a 16:00 hrs",
                servicios = listOf(
                    "Vacunación Universal y Cuadro Básico",
                    "Control Prenatal y Planificación Familiar",
                    "Detección de Dengue, Diabetes e Hipertensión",
                    "Campañas Sanitarias del Soconusco"
                ),
                latitud = 14.886064,
                longitud = -92.290343,
                esUrgencias24h = false,
                enlaceCitasWeb = "https://www.saludchiapas.gob.mx/"
            ),
            CentroSalud(
                id = "cs_5_de_febrero",
                nombre = "Centro de Salud Urbano \"5 de Febrero\" (10 Núcleos Básicos)",
                tipo = TipoCentro.CENTRO_SALUD,
                direccion = "Av. 8ª Norte S/N (entre 19ª y 21ª Pte., a un costado del DIF), Col. 5 de Febrero, C.P. 30710",
                localidad = "Público · Zona Norte Tapachula",
                telefono = "",
                horario = "Lunes a Viernes de 08:00 a 16:00 hrs",
                servicios = listOf(
                    "Consulta Médica General Gratuita",
                    "Vacunación y Control de Niño Sano",
                    "Control Prenatal y Salud Reproductiva",
                    "Curaciones y Prevención de Enfermedades"
                ),
                latitud = 14.904200,
                longitud = -92.271700,
                esUrgencias24h = false,
                enlaceCitasWeb = "https://www.saludchiapas.gob.mx/"
            ),
            CentroSalud(
                id = "cs_indeco_cebadilla",
                nombre = "Centro de Salud Urbano \"Indeco Cebadilla\"",
                tipo = TipoCentro.CENTRO_SALUD,
                direccion = "Av. Juan Aldama S/N (atrás de Esc. Prim. Venustiano Carranza), Col. Indeco Cebadilla, C.P. 30786",
                localidad = "Público · Zona Sur-Poniente Tapachula",
                telefono = "",
                horario = "Lunes a Viernes de 08:00 a 16:00 hrs",
                servicios = listOf(
                    "Medicina General de Primer Nivel",
                    "Vacunación Universal y Vida Suero Oral",
                    "Seguimiento de Diabetes, Hipertensión y Embarazo"
                ),
                latitud = 14.882000,
                longitud = -92.276400,
                esUrgencias24h = false,
                enlaceCitasWeb = "https://www.saludchiapas.gob.mx/"
            ),
            CentroSalud(
                id = "cs_puerto_madero",
                nombre = "Centro de Salud \"Puerto Madero\" (San Benito)",
                tipo = TipoCentro.CENTRO_SALUD,
                direccion = "Calzada Escolleras / 4ª Av. Oriente S/N, Poblado Puerto Madero (San Benito), C.P. 30830",
                localidad = "Público · Puerto Madero, Tapachula",
                telefono = "",
                horario = "Lunes a Viernes de 08:00 a 16:00 hrs",
                servicios = listOf(
                    "Consulta Médica General Comunitaria",
                    "Vacunación y Atención Materno-Infantil",
                    "Prevención de Dengue y Golpe de Calor"
                ),
                latitud = 14.716300,
                longitud = -92.421300,
                esUrgencias24h = false,
                enlaceCitasWeb = "https://www.saludchiapas.gob.mx/"
            ),

            // =========================================================
            // 4. CLÍNICAS Y HOSPITALES PRIVADOS PARA PERSONAS
            // =========================================================
            CentroSalud(
                id = "hosp_santa_fe",
                nombre = "Hospital Santa Fe Tapachula",
                tipo = TipoCentro.CLINICA_PRIVADA,
                direccion = "Av. Las Palmas #2 / #3, Fracc. Los Laureles 1, C.P. 30780",
                localidad = "Privado · Zona Laureles Tapachula",
                telefono = "9626424401",
                horario = "Urgencias y Hospitalización 24 Horas / 365 Días",
                servicios = listOf(
                    "Urgencias Médicas Privadas 24h",
                    "Cirugía, Quirófano y Hospitalización",
                    "Especialidades Médicas y Diagnóstico"
                ),
                latitud = 14.894654,
                longitud = -92.249850,
                esUrgencias24h = true,
                enlaceCitasWeb = null
            ),
            CentroSalud(
                id = "hosp_cofat",
                nombre = "Hospital COFAT (Centro de Orientación Familiar de Tapachula)",
                tipo = TipoCentro.CLINICA_PRIVADA,
                direccion = "Calle 45 Poniente #9 / Carr. a Nueva Alemania Km 3, Col. Burocrática, C.P. 30710",
                localidad = "Privado · Zona Norte Tapachula",
                telefono = "9626265163",
                horario = "Urgencias y Atención Hospitalaria 24 Horas",
                servicios = listOf(
                    "Urgencias 24 Horas y Hospitalización",
                    "Ginecología, Obstetricia y Maternidad",
                    "Cirugía General y Consulta de Especialidades"
                ),
                latitud = 14.945645,
                longitud = -92.253017,
                esUrgencias24h = true,
                enlaceCitasWeb = null
            ),
            CentroSalud(
                id = "hosp_metropolitano_sur",
                nombre = "Hospital Metropolitano del Sur",
                tipo = TipoCentro.CLINICA_PRIVADA,
                direccion = "Calle Central Oriente, Zona Centro, C.P. 30700",
                localidad = "Privado · Tapachula Centro",
                telefono = "9621118061",
                horario = "Atención Médica Privada y Especialidades",
                servicios = listOf(
                    "Consulta Médica General y Especialidades",
                    "Atención Hospitalaria Privada",
                    "Estudios Clínicos y Valoración"
                ),
                latitud = 14.901539,
                longitud = -92.257076,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),
            CentroSalud(
                id = "clinica_guadalupe",
                nombre = "Clínica Guadalupe",
                tipo = TipoCentro.CLINICA_PRIVADA,
                direccion = "7ª Calle Oriente #44 (entre 5ª y 7ª Av. Norte), Col. Centro, C.P. 30700",
                localidad = "Privado · Tapachula Centro",
                telefono = "9626264092",
                horario = "Consulta y Hospitalización Privada",
                servicios = listOf(
                    "Hospitalización y Consultorios Médicos",
                    "Medicina General y Especialidades",
                    "Curaciones y Atención Ambulatoria"
                ),
                latitud = 14.908500,
                longitud = -92.260500,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),
            CentroSalud(
                id = "sanatorio_jesus",
                nombre = "Sanatorio de Jesús",
                tipo = TipoCentro.CLINICA_PRIVADA,
                direccion = "11ª Avenida Sur #84 (entre 22ª y 24ª Oriente), Col. Calcáneo Beltrán, C.P. 30790",
                localidad = "Privado · Zona Centro-Sur Tapachula",
                telefono = "9626266686",
                horario = "Atención Médica y Hospitalaria",
                servicios = listOf(
                    "Consultorios Médicos Privados",
                    "Hospitalización y Procedimientos",
                    "Atención General y Especializada"
                ),
                latitud = 14.903800,
                longitud = -92.261200,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),
            CentroSalud(
                id = "sanatorio_lourdes",
                nombre = "Sanatorio Lourdes",
                tipo = TipoCentro.CLINICA_PRIVADA,
                direccion = "7ª Calle Poniente #13, Zona Centro, C.P. 30700",
                localidad = "Privado · Tapachula Centro",
                telefono = "9626264660",
                telefonoAlternativo = "9626264662",
                horario = "Consulta Externa y Hospitalización",
                servicios = listOf(
                    "Atención Médica Privada y Quirúrgica",
                    "Hospitalización y Cuidados Generales",
                    "Consultas de Especialidad"
                ),
                latitud = 14.910500,
                longitud = -92.262200,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),
            CentroSalud(
                id = "clinica_las_flores",
                nombre = "Clínica de Especialidades Médicas Las Flores",
                tipo = TipoCentro.CLINICA_PRIVADA,
                direccion = "Av. Las Flores #17 (a 100 m del Par Vial), Col. Villa de las Flores, C.P. 30782",
                localidad = "Privado · Zona Poniente Tapachula",
                telefono = "9621200983",
                telefonoAlternativo = "9624897630",
                horario = "Consulta de Especialidades y Atención Privada",
                servicios = listOf(
                    "Especialidades Médicas Privadas",
                    "Consulta Externa y Seguimiento Clínico",
                    "Valoración Médica Integral"
                ),
                latitud = 14.893500,
                longitud = -92.274100,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),

            // =========================================================
            // 5. FARMACIAS Y CONSULTORIOS (DR. SIMI, DEL AHORRO, GUADALAJARA, ETC.)
            // =========================================================
            CentroSalud(
                id = "simi_9a_norte",
                nombre = "Farmacias Similares (Dr. Simi) + Consultorio — Suc. 9ª Norte",
                tipo = TipoCentro.FARMACIA_CLINICA,
                direccion = "Av. 9ª Norte #6 (entre Central Oriente y 1ª Oriente), Col. Centro, C.P. 30700",
                localidad = "Privado · Farmacia con Consultorio Médico",
                telefono = "9626264559",
                telefonoAlternativo = "8009116666",
                horario = "Lunes a Sábado 09:00 - 21:00 hrs (Consultorio por turno)",
                servicios = listOf(
                    "Consultorio Médico Adyacente (por orden de llegada)",
                    "Toma de Presión, Glucosa e Inyecciones",
                    "Medicamentos Genéricos Similares"
                ),
                latitud = 14.907000,
                longitud = -92.261000,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),
            CentroSalud(
                id = "simi_14_poniente",
                nombre = "Farmacias Similares (Dr. Simi) + Consultorio — Suc. 14ª Poniente",
                tipo = TipoCentro.FARMACIA_CLINICA,
                direccion = "14ª Calle Poniente, Zona Centro / San Sebastián, C.P. 30700",
                localidad = "Privado · Farmacia con Consultorio Médico",
                telefono = "8009116666",
                horario = "Lunes a Sábado 09:00 - 21:00 hrs",
                servicios = listOf(
                    "Consulta Médica General de Primer Contacto",
                    "Aplicación de Inyecciones y Curaciones",
                    "Surtido de Recetas y Genéricos"
                ),
                latitud = 14.899393,
                longitud = -92.267912,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),
            CentroSalud(
                id = "simi_4a_sur",
                nombre = "Farmacias Similares (Dr. Simi) + Consultorio — Suc. 4ª Sur",
                tipo = TipoCentro.FARMACIA_CLINICA,
                direccion = "4ª Avenida Sur #117, Col. San Sebastián, C.P. 30790",
                localidad = "Privado · Farmacia con Consultorio Médico",
                telefono = "8009116666",
                horario = "Lunes a Sábado 09:00 - 21:00 hrs",
                servicios = listOf(
                    "Consultorio Médico Dr. Simi",
                    "Control de Presión y Glucosa Capilar",
                    "Medicamentos Genéricos y Curación"
                ),
                latitud = 14.899000,
                longitud = -92.265000,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),
            CentroSalud(
                id = "simi_indeco",
                nombre = "Farmacias Similares (Dr. Simi) + Consultorio — Suc. Indeco",
                tipo = TipoCentro.FARMACIA_CLINICA,
                direccion = "Calle Flor Blanca, Col. Indeco Cebadilla, Zona Sur",
                localidad = "Privado · Farmacia con Consultorio Médico",
                telefono = "8009116666",
                horario = "Lunes a Sábado 09:00 - 21:00 hrs",
                servicios = listOf(
                    "Consulta Médica de Primer Contacto",
                    "Inyecciones y Toma de Signos Vitales",
                    "Venta de Medicamentos Genéricos"
                ),
                latitud = 14.876013,
                longitud = -92.263048,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),
            CentroSalud(
                id = "simi_perla_soconusco",
                nombre = "Farmacias Similares (Dr. Simi) + Consultorio — Perla del Soconusco",
                tipo = TipoCentro.FARMACIA_CLINICA,
                direccion = "Col. Perla del Soconusco, Zona Sur-Oriente, Tapachula",
                localidad = "Privado · Farmacia con Consultorio Médico",
                telefono = "8009116666",
                horario = "Lunes a Sábado 09:00 - 21:00 hrs",
                servicios = listOf(
                    "Consultorio Médico Adyacente",
                    "Medicamentos Genéricos y Primeros Auxilios",
                    "Toma de Presión Arterial"
                ),
                latitud = 14.878807,
                longitud = -92.251535,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),
            CentroSalud(
                id = "simi_santa_ofelia",
                nombre = "Farmacias Similares (Dr. Simi) + Consultorio — Santa Ofelia",
                tipo = TipoCentro.FARMACIA_CLINICA,
                direccion = "Calle Santa Ofelia, Zona Sur-Poniente, Tapachula",
                localidad = "Privado · Farmacia con Consultorio Médico",
                telefono = "8009116666",
                horario = "Lunes a Sábado 09:00 - 21:00 hrs",
                servicios = listOf(
                    "Consulta Médica General Dr. Simi",
                    "Medicamentos Genéricos",
                    "Inyecciones y Curaciones Básicas"
                ),
                latitud = 14.869740,
                longitud = -92.303669,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),
            CentroSalud(
                id = "ahorro_6a_norte",
                nombre = "Farmacias del Ahorro + Orientación Médica — Suc. 6ª Norte",
                tipo = TipoCentro.FARMACIA_CLINICA,
                direccion = "6ª Avenida Norte, Col. Centro, C.P. 30700",
                localidad = "Privado · Farmacia con Consultorio Médico",
                telefono = "9626268161",
                telefonoAlternativo = "8007112222",
                horario = "Lunes a Domingo 07:00 - 23:00 hrs",
                servicios = listOf(
                    "Orientación Médica Gratuita (Consultorio)",
                    "Aplicación de Inyecciones y Toma de Presión",
                    "Farmacia Completa y Envío a Domicilio"
                ),
                latitud = 14.909989,
                longitud = -92.264431,
                esUrgencias24h = false,
                enlaceCitasWeb = "https://www.fahorro.com/"
            ),
            CentroSalud(
                id = "ahorro_3a_poniente",
                nombre = "Farmacias del Ahorro + Orientación Médica — Suc. 3ª Poniente",
                tipo = TipoCentro.FARMACIA_CLINICA,
                direccion = "3ª Calle Poniente, Col. Centro, C.P. 30700",
                localidad = "Privado · Farmacia con Consultorio Médico",
                telefono = "8007112222",
                telefonoAlternativo = "9626268161",
                horario = "Lunes a Domingo 07:00 - 23:00 hrs",
                servicios = listOf(
                    "Orientación Médica Gratuita (según turno)",
                    "Medicamentos de Patente, Genéricos y Cuidado Personal",
                    "Pedido a Domicilio 800 711 2222"
                ),
                latitud = 14.909665,
                longitud = -92.263914,
                esUrgencias24h = false,
                enlaceCitasWeb = "https://www.fahorro.com/"
            ),
            CentroSalud(
                id = "ahorro_4a_sur",
                nombre = "Farmacias del Ahorro + Orientación Médica — Suc. 4ª Sur / Universidad",
                tipo = TipoCentro.FARMACIA_CLINICA,
                direccion = "4ª Avenida Sur S/N, Zona Centro-Sur, C.P. 30700",
                localidad = "Privado · Farmacia con Consultorio Médico",
                telefono = "8007112222",
                horario = "Lunes a Domingo 07:00 - 23:00 hrs",
                servicios = listOf(
                    "Orientación Médica Gratuita Adyacente",
                    "Toma de Glucosa, Presión e Inyecciones",
                    "Farmacia y Dermocosmética"
                ),
                latitud = 14.896991,
                longitud = -92.272288,
                esUrgencias24h = false,
                enlaceCitasWeb = "https://www.fahorro.com/"
            ),
            CentroSalud(
                id = "ahorro_17_oriente",
                nombre = "Farmacias del Ahorro + Orientación Médica — Suc. 17 Oriente (Cadelatos)",
                tipo = TipoCentro.FARMACIA_CLINICA,
                direccion = "Calle 17 Oriente #35 (Local A-B-C-D), Col. Centro, C.P. 30700",
                localidad = "Privado · Zona Centro-Oriente Tapachula",
                telefono = "8007112222",
                horario = "Horario Extendido / 24 Horas (confirmar consultorio)",
                servicios = listOf(
                    "Orientación Médica Gratuita",
                    "Farmacia de Amplia Cobertura",
                    "Servicio a Domicilio y Recetas"
                ),
                latitud = 14.911292,
                longitud = -92.253157,
                esUrgencias24h = false,
                enlaceCitasWeb = "https://www.fahorro.com/"
            ),
            CentroSalud(
                id = "ahorro_11_norte",
                nombre = "Farmacias del Ahorro + Orientación Médica — Suc. 11ª Norte",
                tipo = TipoCentro.FARMACIA_CLINICA,
                direccion = "11ª Avenida Norte, Col. Centro, C.P. 30700",
                localidad = "Privado · Zona Centro Tapachula",
                telefono = "8007112222",
                horario = "Lunes a Domingo 07:00 - 23:00 hrs",
                servicios = listOf(
                    "Orientación Médica Gratuita",
                    "Surtido de Medicamentos y Genéricos",
                    "Atención en Mostrador y Domicilio"
                ),
                latitud = 14.902896,
                longitud = -92.257801,
                esUrgencias24h = false,
                enlaceCitasWeb = "https://www.fahorro.com/"
            ),
            CentroSalud(
                id = "ahorro_laureles",
                nombre = "Farmacias del Ahorro + Orientación Médica — Suc. Los Laureles",
                tipo = TipoCentro.FARMACIA_CLINICA,
                direccion = "Av. Las Palmas #79, Fracc. Los Laureles, C.P. 30780",
                localidad = "Privado · Zona Laureles Tapachula",
                telefono = "8007112222",
                horario = "Lunes a Domingo 07:00 - 23:00 hrs",
                servicios = listOf(
                    "Orientación Médica Gratuita",
                    "Aplicación de Inyecciones y Curación Básica",
                    "Medicamentos y Material de Curación"
                ),
                latitud = 14.891242,
                longitud = -92.251082,
                esUrgencias24h = false,
                enlaceCitasWeb = "https://www.fahorro.com/"
            ),
            CentroSalud(
                id = "guadalajara_central_norte",
                nombre = "Farmacias Guadalajara — Suc. Central Norte",
                tipo = TipoCentro.FARMACIA_CLINICA,
                direccion = "Av. Central Norte #3 (zona 39ª Poniente), Col. 5 de Febrero, C.P. 30710",
                localidad = "Privado · Zona Norte Tapachula",
                telefono = "9623110909",
                horario = "Horario Extendido / Superfarmacia",
                servicios = listOf(
                    "Superfarmacia con Medicamentos de Patente y Genéricos",
                    "Material de Curación, Sueros y Botiquín",
                    "Atención Continua"
                ),
                latitud = 14.925818,
                longitud = -92.253680,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),
            CentroSalud(
                id = "guadalajara_central_sur",
                nombre = "Farmacias Guadalajara — Suc. Central Sur",
                tipo = TipoCentro.FARMACIA_CLINICA,
                direccion = "Av. Central Sur #130 (entre 2ª y 4ª Oriente), Col. Centro, C.P. 30700",
                localidad = "Privado · Tapachula Centro",
                telefono = "9623110931",
                horario = "Horario Extendido / Superfarmacia",
                servicios = listOf(
                    "Medicamentos de Patente y Genéricos",
                    "Artículos de Primeros Auxilios y Salud",
                    "Atención en Zona Centro"
                ),
                latitud = 14.904100,
                longitud = -92.262500,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),
            CentroSalud(
                id = "farmacia_esquivar",
                nombre = "Súper Farmacias Esquivar — 20ª Poniente",
                tipo = TipoCentro.FARMACIA_CLINICA,
                direccion = "20ª Calle Poniente, Zona Sur-Centro, Tapachula",
                localidad = "Privado · Farmacia Local Tapachula",
                telefono = "",
                horario = "Horario Comercial Diario",
                servicios = listOf(
                    "Venta de Medicamentos y Genéricos",
                    "Material de Curación e Insumos Médicos"
                ),
                latitud = 14.898303,
                longitud = -92.271457,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),
            CentroSalud(
                id = "farmacia_medico_del_sur",
                nombre = "Farmacia y Material Médico del Sur",
                tipo = TipoCentro.FARMACIA_CLINICA,
                direccion = "Carretera Tapachula - Puerto Madero (zona Hospital General), Tapachula",
                localidad = "Privado · Zona Hospitales Sur",
                telefono = "",
                horario = "Atención Cercana a Zona Hospitalaria",
                servicios = listOf(
                    "Medicamentos Especializados y Material Médico",
                    "Insumos Hospitalarios y Curaciones"
                ),
                latitud = 14.842854,
                longitud = -92.315093,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),

            // =========================================================
            // 6. CENTROS DE SALUD ANIMAL / VETERINARIAS (PÚBLICAS Y PRIVADAS)
            // =========================================================
            CentroSalud(
                id = "zoonosis_distrito_vii",
                nombre = "Módulo de Salud Animal y Zoonosis — Distrito de Salud VII",
                tipo = TipoCentro.VETERINARIA,
                direccion = "Carretera Antiguo Aeropuerto S/N (Jurisdicción Sanitaria VII), Col. Nuevo Milenio, C.P. 30797",
                localidad = "Público · Salud Animal y Zoonosis",
                telefono = "9626281050",
                horario = "Lunes a Viernes de 08:00 a 16:00 hrs + Brigadas en Colonias",
                servicios = listOf(
                    "Vacunación Antirrábica Gratuita Canina y Felina",
                    "Orientación y Control de Zoonosis (mordeduras)",
                    "Información de Campañas Municipales de Esterilización"
                ),
                latitud = 14.886064,
                longitud = -92.290343,
                esUrgencias24h = false,
                enlaceCitasWeb = "https://www.saludchiapas.gob.mx/"
            ),
            CentroSalud(
                id = "vet_del_bosque",
                nombre = "Clínica Veterinaria del Bosque",
                tipo = TipoCentro.VETERINARIA,
                direccion = "9ª Avenida Sur, Zona Sur, Tapachula",
                localidad = "Privado · Clínica Veterinaria",
                telefono = "",
                horario = "Horario Comercial (Lunes a Sábado)",
                servicios = listOf(
                    "Consulta Veterinaria para Mascotas",
                    "Vacunación y Desparasitación",
                    "Atención Clínica Veterinaria"
                ),
                latitud = 14.879046,
                longitud = -92.274313,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),
            CentroSalud(
                id = "vet_kennel",
                nombre = "Clínica Veterinaria Kennel",
                tipo = TipoCentro.VETERINARIA,
                direccion = "8ª Avenida Norte y Calle 33 Poniente, Col. 5 de Febrero, C.P. 30710",
                localidad = "Privado · Zona Norte Tapachula",
                telefono = "9621062300",
                horario = "Lunes a Sábado 08:00 - 18:00 | Domingo 10:00 - 12:00 hrs",
                servicios = listOf(
                    "Consulta Veterinaria, Cirugías y Quirófano",
                    "Ultrasonido y Hospitalización para Mascotas",
                    "Vacunación, Desparasitación y Estética"
                ),
                latitud = 14.922500,
                longitud = -92.263000,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),
            CentroSalud(
                id = "vet_clinicachorros_norte",
                nombre = "CliniCachorros Norte (Clínica Veterinaria Cachorros)",
                tipo = TipoCentro.VETERINARIA,
                direccion = "7ª Avenida Norte #140, Col. 5 de Febrero, C.P. 30710",
                localidad = "Privado · Zona Norte Tapachula",
                telefono = "9626265869",
                horario = "Lunes a Sábado 09:00 - 18:00 hrs",
                servicios = listOf(
                    "Medicina General para Perros y Gatos",
                    "Hospitalización y Curaciones Veterinarias",
                    "Vacunas y Control Preventivo"
                ),
                latitud = 14.920500,
                longitud = -92.261500,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),
            CentroSalud(
                id = "vet_angeles",
                nombre = "Clínica Veterinaria Ángeles",
                tipo = TipoCentro.VETERINARIA,
                direccion = "Av. Miguel Lerdo de Tejada (Prol. 7ª Sur) #36-A, Col. Benito Juárez, C.P. 30790",
                localidad = "Privado · Zona Benito Juárez Tapachula",
                telefono = "9621523629",
                horario = "Lunes a Viernes 10:00 - 19:00 | Sábado 10:00 - 16:00 hrs",
                servicios = listOf(
                    "Consulta Médica Veterinaria",
                    "Vacunación, Desparasitación y Profilaxis",
                    "Atención por Cita y WhatsApp"
                ),
                latitud = 14.890100,
                longitud = -92.266400,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),
            CentroSalud(
                id = "vet_animals",
                nombre = "Veterinaria Animal's",
                tipo = TipoCentro.VETERINARIA,
                direccion = "Calle Central Sur Oriente #90, Col. Centro, C.P. 30700",
                localidad = "Privado · Tapachula Centro",
                telefono = "9626261943",
                horario = "Horario Comercial (Lunes a Sábado)",
                servicios = listOf(
                    "Consultas y Revisiones Veterinarias",
                    "Farmacia y Alimentos Veterinarios",
                    "Cuidado Preventivo para Mascotas"
                ),
                latitud = 14.904500,
                longitud = -92.261200,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),
            CentroSalud(
                id = "vet_tapachula",
                nombre = "Veterinaria Tapachula",
                tipo = TipoCentro.VETERINARIA,
                direccion = "2ª Avenida Norte y 3ª Poniente / 2ª Oriente, Col. Centro, C.P. 30700",
                localidad = "Privado · Tapachula Centro",
                telefono = "9626262360",
                horario = "Horario Comercial (confirmar guardias por teléfono)",
                servicios = listOf(
                    "Consulta Veterinaria, Cirugías y Ultrasonido",
                    "Internamiento de Mascotas",
                    "Venta de Fármacos Veterinarios"
                ),
                latitud = 14.907200,
                longitud = -92.261800,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),

            // =========================================================
            // 7. LABORATORIOS CLÍNICOS, RAYOS X E IMAGENOLOGÍA
            // =========================================================
            CentroSalud(
                id = "lab_salud_digna_tapachula",
                nombre = "Salud Digna Tapachula",
                tipo = TipoCentro.LABORATORIO,
                direccion = "2ª Calle Oriente esq. 7ª Avenida Sur, Col. Centro, C.P. 30700",
                localidad = "Estudios y Diagnóstico · Tapachula Centro",
                telefono = "9626881266",
                telefonoAlternativo = "9616003852",
                horario = "Lunes a Viernes 07:00 - 19:00 | Sábado 07:00 - 17:00 | Domingo 07:00 - 14:00 hrs",
                servicios = listOf(
                    "Laboratorio Clínico y Análisis de Sangre",
                    "Ultrasonido, Rayos X y Mastografía",
                    "Electrocardiograma, Papanicolaou y Densitometría",
                    "Óptica y Lentes"
                ),
                latitud = 14.904100,
                longitud = -92.259800,
                esUrgencias24h = false,
                enlaceCitasWeb = "https://www.salud-digna.org/"
            ),
            CentroSalud(
                id = "lab_lacer_tapachula",
                nombre = "Laboratorios LACER (LASE) Tapachula",
                tipo = TipoCentro.LABORATORIO,
                direccion = "2ª Calle Oriente #27, Col. Centro / Los Naranjos, C.P. 30700",
                localidad = "Laboratorio 24h · Tapachula Centro",
                telefono = "9626250357",
                horario = "Servicio de Laboratorio las 24 Horas / 365 Días",
                servicios = listOf(
                    "Análisis Clínicos Especializados 24 Horas",
                    "Biometría Hemática, Química Sanguínea y Dengue",
                    "Pruebas Hormonales, Microbiología y Referencia"
                ),
                latitud = 14.904550,
                longitud = -92.261100,
                esUrgencias24h = true,
                enlaceCitasWeb = "https://laboratorioslacer.mx/"
            ),
            CentroSalud(
                id = "lab_diagnolab_par_vial",
                nombre = "Grupo Diagnolab — Sucursal Par Vial",
                tipo = TipoCentro.LABORATORIO,
                direccion = "7ª Avenida Sur #21 (entre 4ª y 6ª Oriente), Col. Centro, C.P. 30700",
                localidad = "Imagenología y Lab · Tapachula Centro",
                telefono = "9626287053",
                horario = "Lunes a Viernes 07:00 - 19:00 | Sábado 07:00 - 15:00 hrs",
                servicios = listOf(
                    "Tomografía Simple y Contrastada",
                    "Rayos X Digital, Ultrasonido y Mastografía",
                    "Densitometría Ósea y Laboratorio Clínico"
                ),
                latitud = 14.902900,
                longitud = -92.259600,
                esUrgencias24h = false,
                enlaceCitasWeb = "https://diagnolab.org/"
            ),
            CentroSalud(
                id = "lab_diagnolab_akishino",
                nombre = "Grupo Diagnolab — Sucursal Akishino",
                tipo = TipoCentro.LABORATORIO,
                direccion = "Serviplaza Akishino, Blvd. Príncipe Akishino esq. Maya Sol #210, Fracc. Rinconada del Carmen",
                localidad = "Imagenología y Lab · Zona Sur-Oriente",
                telefono = "9626284556",
                horario = "Lunes a Viernes 07:00 - 19:00 | Sábado 07:00 - 15:00 hrs",
                servicios = listOf(
                    "Laboratorio Clínico y Análisis de Sangre",
                    "Ultrasonido, Rayos X y Estudios de Diagnóstico",
                    "Estudios Especializados y Check-up"
                ),
                latitud = 14.893600,
                longitud = -92.248400,
                esUrgencias24h = false,
                enlaceCitasWeb = "https://diagnolab.org/"
            ),
            CentroSalud(
                id = "lab_rayos_x_hv",
                nombre = "Centro de Rayos X HV Tapachula",
                tipo = TipoCentro.LABORATORIO,
                direccion = "15ª Calle Oriente #1 (esq. Central Norte), Col. Centro, C.P. 30700",
                localidad = "Imagenología · Zona Centro-Norte",
                telefono = "9626266120",
                telefonoAlternativo = "9621391382",
                horario = "Lunes a Viernes 08:00 - 19:00 | Sábado 08:00 - 14:00 hrs",
                servicios = listOf(
                    "Rayos X Digital y Placas Radiográficas",
                    "Ultrasonido, Doppler y Mastografía",
                    "Tomografía Computarizada"
                ),
                latitud = 14.913400,
                longitud = -92.263400,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),
            CentroSalud(
                id = "lab_clidi_imagen",
                nombre = "Diagnoimágenes CLIDI Tapachula",
                tipo = TipoCentro.LABORATORIO,
                direccion = "7ª Avenida Norte #17, Col. Centro / Los Naranjos, C.P. 30830",
                localidad = "Resonancia y TAC · Tapachula Centro",
                telefono = "9626267669",
                horario = "Lunes a Sábado (confirmar cita para resonancia/TAC)",
                servicios = listOf(
                    "Resonancia Magnética y Tomografía (TAC)",
                    "Ultrasonido y Estudios de Imagenología",
                    "Diagnóstico Radiológico Especializado"
                ),
                latitud = 14.907800,
                longitud = -92.259700,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),
            CentroSalud(
                id = "lab_preciado",
                nombre = "Laboratorios Clínicos Preciado",
                tipo = TipoCentro.LABORATORIO,
                direccion = "2ª Avenida Norte #87 (entre 13ª y 15ª Poniente), Col. Centro, C.P. 30700",
                localidad = "Análisis Clínicos · Tapachula Centro",
                telefono = "9626267258",
                telefonoAlternativo = "9621183966",
                horario = "Lunes a Viernes 07:00 - 18:00 | Sábado 07:00 - 14:00 hrs",
                servicios = listOf(
                    "Análisis Clínicos y Química Sanguínea",
                    "Pruebas de Dengue, Glucosa y Examen de Orina",
                    "Estudios Prenatales y Perfiles Bioquímicos"
                ),
                latitud = 14.912900,
                longitud = -92.264700,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),
            CentroSalud(
                id = "lab_diagnocenter",
                nombre = "Laboratorio Diagnocenter Tapachula",
                tipo = TipoCentro.LABORATORIO,
                direccion = "6ª Avenida Sur #16 (entre Central y 2ª Poniente), Col. Centro, C.P. 30700",
                localidad = "Análisis Clínicos · Tapachula Centro",
                telefono = "9621432378",
                horario = "Lunes a Sábado 07:00 - 15:00 hrs",
                servicios = listOf(
                    "Laboratorio de Análisis Clínicos",
                    "Estudios de Sangre, Orina y Pruebas Rápidas",
                    "Diagnóstico Clínico General"
                ),
                latitud = 14.904700,
                longitud = -92.266500,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),
            CentroSalud(
                id = "lab_zwali",
                nombre = "Laboratorio de Análisis Clínicos Zwali",
                tipo = TipoCentro.LABORATORIO,
                direccion = "3ª Calle Oriente #60, Col. Centro, C.P. 30700",
                localidad = "Análisis Clínicos · Tapachula Centro",
                telefono = "9626260380",
                horario = "Lunes a Sábado 07:00 - 15:00 hrs",
                servicios = listOf(
                    "Análisis Clínicos de Rutina y Especiales",
                    "Biometría Hemática y Pruebas de Laboratorio",
                    "Control de Glucosa, Lípidos y Tiroides"
                ),
                latitud = 14.906900,
                longitud = -92.259100,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),

            // =========================================================
            // 8. CLÍNICAS DENTALES Y ODONTOLOGÍA
            // =========================================================
            CentroSalud(
                id = "dental_serrano",
                nombre = "Clínica Dental Serrano",
                tipo = TipoCentro.DENTAL,
                direccion = "2ª Avenida Norte #68 (esq. 11ª Poniente), Col. Centro, C.P. 30700",
                localidad = "Odontología · Tapachula Centro",
                telefono = "9622026656",
                horario = "Lunes a Viernes 09:00 - 19:00 | Sábado 09:00 - 14:00 hrs",
                servicios = listOf(
                    "Odontología General y Urgencias Dentales",
                    "Ortodoncia (Brackets), Limpiezas y Resinas",
                    "Carillas y Rehabilitación Dental"
                ),
                latitud = 14.911400,
                longitud = -92.264600,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),
            CentroSalud(
                id = "dental_angeles_laureles",
                nombre = "Clínica Ángeles Odontología Integral",
                tipo = TipoCentro.DENTAL,
                direccion = "Prolongación Av. Palmas #13, Fracc. Los Laureles, C.P. 30780",
                localidad = "Odontología · Fracc. Los Laureles",
                telefono = "9626251531",
                telefonoAlternativo = "9627079548",
                horario = "Lunes a Sábado 09:00 - 19:00 hrs (previa cita)",
                servicios = listOf(
                    "Odontología Integral y Preventiva",
                    "Odontopediatría (Dentista Infantil)",
                    "Endodoncia, Ortodoncia y Cirugía Bucal"
                ),
                latitud = 14.896800,
                longitud = -92.253100,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),
            CentroSalud(
                id = "dental_especialidades_5sur",
                nombre = "Clínica de Especialidades Dentales Tapachula",
                tipo = TipoCentro.DENTAL,
                direccion = "5ª Avenida Sur #1, Col. Centro, C.P. 30700",
                localidad = "Endodoncia y Dental · Tapachula Centro",
                telefono = "9621180165",
                telefonoAlternativo = "9626923130",
                horario = "Lunes a Sábado 09:00 - 18:00 hrs",
                servicios = listOf(
                    "Especialistas en Endodoncia y Dolor de Muela",
                    "Odontología Restauradora y Extracciones",
                    "Atención Dental Especializada"
                ),
                latitud = 14.905200,
                longitud = -92.260700,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),
            CentroSalud(
                id = "dental_duran",
                nombre = "Durán Dental Clinic Tapachula",
                tipo = TipoCentro.DENTAL,
                direccion = "Zona Centro, C.P. 30700, Tapachula, Chiapas (previa cita)",
                localidad = "Dental y Ortodoncia · Tapachula",
                telefono = "9621351957",
                horario = "Lunes a Sábado (atención por cita y WhatsApp)",
                servicios = listOf(
                    "Endodoncia, Ortodoncia y Blanqueamiento",
                    "Limpieza Dental Profunda y Caries",
                    "Odontología Estética y General"
                ),
                latitud = 14.906100,
                longitud = -92.263200,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),
            CentroSalud(
                id = "dental_amident",
                nombre = "Amident Clínica Dental",
                tipo = TipoCentro.DENTAL,
                direccion = "Col. Centro, Tapachula de Córdova y Ordóñez, Chiapas",
                localidad = "Odontología · Tapachula Centro",
                telefono = "9622472123",
                horario = "Lunes a Sábado 09:00 - 18:00 hrs",
                servicios = listOf(
                    "Higiene Dental Profesional y Profilaxis",
                    "Odontología General y Preventiva",
                    "Resinas, Extracciones y Revisión Bucal"
                ),
                latitud = 14.905900,
                longitud = -92.262400,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),

            // =========================================================
            // 9. ESPECIALISTAS: DERMATOLOGÍA, VÁRICES, OFTALMOLOGÍA Y MÁS
            // =========================================================
            // --- Dermatología ---
            CentroSalud(
                id = "esp_derm_valenzuela",
                nombre = "Dra. Xóchitl Valenzuela Barba — Dermatología y Láser",
                tipo = TipoCentro.ESPECIALIDADES,
                direccion = "Av. Las Palmas #2, Col. El Silencio I / Los Laureles, C.P. 30780",
                localidad = "Dermatología · Los Laureles",
                telefono = "9621376030",
                horario = "Lunes a Viernes 09:00 - 19:00 | Sábado 09:00 - 14:00 hrs (cita)",
                servicios = listOf(
                    "Dermatología Clínica y Dermatopatología",
                    "Tratamiento de Acné, Manchas, Alergias y Hongos",
                    "Mapeo de Lunares y Dermatología Láser"
                ),
                latitud = 14.896200,
                longitud = -92.253900,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),
            CentroSalud(
                id = "esp_derm_zuniga",
                nombre = "Dr. Francisco G. Zúñiga — Consultorio Dermatológico",
                tipo = TipoCentro.ESPECIALIDADES,
                direccion = "Zona Centro / Col. Los Naranjos, C.P. 30700, Tapachula",
                localidad = "Dermatología · Tapachula Centro",
                telefono = "9626264401",
                horario = "Lunes a Viernes 09:00 - 18:00 hrs (confirmar cita)",
                servicios = listOf(
                    "Dermatología Clínica y Enfermedades de la Piel",
                    "Alergias Cutáneas, Dermatitis, Urticaria y Acné",
                    "Valoración de Piel, Cabello y Uñas"
                ),
                latitud = 14.908200,
                longitud = -92.261500,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),
            CentroSalud(
                id = "esp_nucleo_medico_torres",
                nombre = "Núcleo Médico Torres (Dermatología y Especialidades)",
                tipo = TipoCentro.ESPECIALIDADES,
                direccion = "6ª Calle Oriente #17 (entre 3ª y 5ª Sur), Col. Centro, C.P. 30700",
                localidad = "Torre de Especialistas · Tapachula Centro",
                telefono = "9627071305",
                horario = "Lunes a Sábado 09:00 - 19:00 hrs",
                servicios = listOf(
                    "Dermatología Clínica, Quirúrgica y Estética",
                    "Consultorios Médicos de Especialidades",
                    "Atención Ambulatoria Especializada"
                ),
                latitud = 14.902400,
                longitud = -92.261600,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),

            // --- Angiología y Clínicas de Várices ---
            CentroSalud(
                id = "esp_angio_durand",
                nombre = "Dr. Eudyenis Durand Paz — Angiólogo y Clínica de Várices",
                tipo = TipoCentro.ESPECIALIDADES,
                direccion = "15ª Calle Poniente #102 (esq. 2ª Av. Norte), Col. Villa Las Flores, C.P. 30700",
                localidad = "Angiología y Várices · Zona Centro-Norte",
                telefono = "9623530551",
                horario = "Lunes a Sábado 09:00 - 19:00 hrs (previa cita)",
                servicios = listOf(
                    "Angiología, Cirugía Vascular y Flebología",
                    "Tratamiento de Várices e Insuficiencia Venosa",
                    "Ultrasonido Doppler Vascular y Pie Diabético"
                ),
                latitud = 14.913600,
                longitud = -92.264900,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),
            CentroSalud(
                id = "esp_angio_antunez",
                nombre = "Dr. Flavio Antúnez Gil — Angiología y Várices",
                tipo = TipoCentro.ESPECIALIDADES,
                direccion = "9ª Calle Oriente #21-D (entre 3ª y 5ª Norte), Col. Centro, C.P. 30830",
                localidad = "Angiología y Várices · Tapachula Centro",
                telefono = "9621695710",
                horario = "Lunes a Viernes 09:00 - 19:00 | Sábado 09:00 - 14:00 hrs",
                servicios = listOf(
                    "Tratamiento de Várices (Láser y Escleroterapia)",
                    "Angiología y Cirugía Vascular Periférica",
                    "Valoración de Circulación y Úlceras Varicosas"
                ),
                latitud = 14.910200,
                longitud = -92.261200,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),

            // --- Oftalmología y Clínicas de Ojos ---
            CentroSalud(
                id = "esp_oftalmo_imoch",
                nombre = "Instituto de Microcirugía Ocular de Chiapas (IMOCH / CIDAO)",
                tipo = TipoCentro.ESPECIALIDADES,
                direccion = "Av. Central Sur #59, Col. Centro, C.P. 30700",
                localidad = "Oftalmología · Tapachula Centro",
                telefono = "9621359105",
                horario = "Lunes a Viernes 09:00 - 19:00 | Sábado 09:00 - 14:00 hrs",
                servicios = listOf(
                    "Oftalmología Avanzada y Cirugía Láser Ocular",
                    "Cirugía de Cataratas, Córnea y Retina",
                    "Diagnóstico Visual y Urgencias Oftalmológicas"
                ),
                latitud = 14.902200,
                longitud = -92.263600,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),
            CentroSalud(
                id = "esp_oftalmo_ochoa",
                nombre = "Consultorio Oftalmológico Ochoa (Dr. Sajjad Ochoa)",
                tipo = TipoCentro.ESPECIALIDADES,
                direccion = "Av. Central Sur #21-E (entre 2ª y 4ª Poniente), Col. Centro, C.P. 30700",
                localidad = "Oftalmología · Tapachula Centro",
                telefono = "9622420235",
                horario = "Lunes a Sábado 09:00 - 18:00 hrs (previa cita)",
                servicios = listOf(
                    "Consulta Oftalmológica y Revisión de la Vista",
                    "Tratamiento de Conjuntivitis, Ojo Seco y Cataratas",
                    "Control de Retinopatía Diabética"
                ),
                latitud = 14.904100,
                longitud = -92.263600,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),
            CentroSalud(
                id = "esp_oftalmo_algarin",
                nombre = "Dra. Teresa de Jesús Algarín — Clínica de Ojos",
                tipo = TipoCentro.ESPECIALIDADES,
                direccion = "5ª Avenida Norte #17, Col. Centro / Los Naranjos, C.P. 30700",
                localidad = "Oftalmología · Tapachula Centro",
                telefono = "9626264541",
                horario = "Lunes a Viernes 09:00 - 18:00 hrs",
                servicios = listOf(
                    "Oftalmología General y Clínica de Ojos",
                    "Graduación Médica y Diagnóstico Ocular",
                    "Tratamiento de Infecciones e Irritación Ocular"
                ),
                latitud = 14.907600,
                longitud = -92.260800,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),
            CentroSalud(
                id = "esp_oftalmo_miranda",
                nombre = "Dra. Anneé Miranda — Oftalmología y Glaucoma",
                tipo = TipoCentro.ESPECIALIDADES,
                direccion = "Callejón Belisario Domínguez #3-B, Col. Laureles II, C.P. 30780",
                localidad = "Oftalmología · Los Laureles",
                telefono = "9621673924",
                horario = "Lunes a Sábado (previa cita)",
                servicios = listOf(
                    "Especialista en Glaucoma y Uveítis",
                    "Cirugía Oftalmológica y Salud Visual",
                    "Valoración de Presión Intraocular"
                ),
                latitud = 14.895900,
                longitud = -92.252800,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),

            // --- Cardiología ---
            CentroSalud(
                id = "esp_cardio_vazquez",
                nombre = "Centro Cardiológico de Tapachula (Dr. Jorge Vázquez)",
                tipo = TipoCentro.ESPECIALIDADES,
                direccion = "Av. Central Sur #74-A, Col. Centro, C.P. 30700",
                localidad = "Cardiología · Tapachula Centro",
                telefono = "9626250760",
                horario = "Lunes a Viernes 09:00 - 19:00 | Sábado 09:00 - 14:00 hrs",
                servicios = listOf(
                    "Cardiología Clínica y Valoración del Corazón",
                    "Electrocardiograma, Ecocardiograma y Holter",
                    "Control de Hipertensión y Arritmias"
                ),
                latitud = 14.901300,
                longitud = -92.263600,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),
            CentroSalud(
                id = "esp_cardio_huembes",
                nombre = "Dr. Juan Antonio Huembes — Cardiología (SEMETAP)",
                tipo = TipoCentro.ESPECIALIDADES,
                direccion = "5ª Calle Oriente #32 (entre 3ª y 5ª Norte), Col. Centro, C.P. 30700",
                localidad = "Cardiología · Tapachula Centro",
                telefono = "9621182318",
                horario = "Lunes a Sábado (previa cita)",
                servicios = listOf(
                    "Cardiología y Riesgo Cardiovascular",
                    "Estudios del Corazón y Control de Presión Arterial",
                    "Valoración Preoperatoria"
                ),
                latitud = 14.908200,
                longitud = -92.261400,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),

            // --- Traumatología y Ortopedia ---
            CentroSalud(
                id = "esp_trauma_sandoval",
                nombre = "Dr. Ernesto Sandoval — Traumatología y Ortopedia",
                tipo = TipoCentro.ESPECIALIDADES,
                direccion = "7ª Avenida Sur #21, Col. Centro, C.P. 30700",
                localidad = "Traumatología · Tapachula Centro",
                telefono = "9626259552",
                telefonoAlternativo = "9622698648",
                horario = "Lunes a Sábado 09:00 - 19:00 hrs",
                servicios = listOf(
                    "Traumatología y Ortopedia Adultos y Pediátrica",
                    "Fracturas, Esguinces, Rodilla y Columna",
                    "Lesiones Deportivas y Yeso/Inmovilización"
                ),
                latitud = 14.903100,
                longitud = -92.259700,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),
            CentroSalud(
                id = "esp_trauma_ramos",
                nombre = "Dr. Cristóbal Ramos — Ortopedia y Traumatología",
                tipo = TipoCentro.ESPECIALIDADES,
                direccion = "Clínica San Rafael, 3ª Oriente #54 Int. 5 (entre 7ª y 9ª Norte), Col. Centro",
                localidad = "Traumatología · Tapachula Centro",
                telefono = "9627079776",
                horario = "Lunes a Sábado 09:00 - 19:00 hrs",
                servicios = listOf(
                    "Ortopedia, Traumatología y Cirugía Articular",
                    "Dolor de Espalda, Rodilla, Hombro y Fracturas",
                    "Valoración de Lesiones Musculoesqueléticas"
                ),
                latitud = 14.907100,
                longitud = -92.258900,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),
            CentroSalud(
                id = "esp_trauma_barrios",
                nombre = "Dr. Miguel Ángel Barrios — Traumatología (Clínica Santa Fe)",
                tipo = TipoCentro.ESPECIALIDADES,
                direccion = "Clínica Santa Fe, Av. Las Palmas #3, Fracc. Los Laureles, C.P. 30780",
                localidad = "Traumatología · Los Laureles",
                telefono = "9625885100",
                telefonoAlternativo = "9626956371",
                horario = "Lunes a Sábado (previa cita)",
                servicios = listOf(
                    "Traumatología y Ortopedia Especializada",
                    "Artroscopía, Prótesis y Rehabilitación Ósea",
                    "Urgencias Traumatológicas"
                ),
                latitud = 14.896400,
                longitud = -92.253700,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),

            // --- Otorrinolaringología ---
            CentroSalud(
                id = "esp_otorrino_munoz",
                nombre = "Dr. Pedro Aníbal Muñoz — Otorrinolaringología",
                tipo = TipoCentro.ESPECIALIDADES,
                direccion = "Av. Central Sur #59, 1er Piso, Col. Centro, C.P. 30700",
                localidad = "Otorrinolaringología · Tapachula Centro",
                telefono = "9626252809",
                horario = "Lunes a Viernes 09:00 - 19:00 | Sábado 09:00 - 14:00 hrs",
                servicios = listOf(
                    "Otorrinolaringología (Oído, Nariz y Garganta)",
                    "Sinusitis, Amigdalitis, Alergia Nasal y Vértigo",
                    "Lavado de Oído y Cirugía de Nariz/Oído"
                ),
                latitud = 14.902300,
                longitud = -92.263500,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),
            CentroSalud(
                id = "esp_otorrino_lima",
                nombre = "Dr. Teodoro Lima García — Otorrinolaringología",
                tipo = TipoCentro.ESPECIALIDADES,
                direccion = "7ª Calle Oriente #11, Col. Centro, C.P. 30700",
                localidad = "Otorrinolaringología · Tapachula Centro",
                telefono = "9626259444",
                horario = "Lunes a Viernes 09:00 - 18:00 hrs",
                servicios = listOf(
                    "Especialista en Oído, Nariz y Garganta",
                    "Infecciones de Oído (Otitis), Ronquido y Sinusitis",
                    "Valoración Auditiva y Garganta"
                ),
                latitud = 14.909200,
                longitud = -92.262500,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),

            // --- Ginecología y Pediatría ---
            CentroSalud(
                id = "esp_gine_clinica_mujer",
                nombre = "Clínica de la Mujer (Dr. Gabino López — Ginecología)",
                tipo = TipoCentro.ESPECIALIDADES,
                direccion = "6ª Avenida Norte #80, Col. Centro, C.P. 30700",
                localidad = "Ginecología y Obstetricia · Centro",
                telefono = "9626256185",
                telefonoAlternativo = "9622316438",
                horario = "Lunes a Sábado 09:00 - 19:00 hrs",
                servicios = listOf(
                    "Ginecología, Obstetricia y Control Prenatal",
                    "Ultrasonido de Embarazo y Colposcopía",
                    "Papanicolaou y Salud Femenina Integral"
                ),
                latitud = 14.911600,
                longitud = -92.266600,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),
            CentroSalud(
                id = "esp_gine_barragan",
                nombre = "Centro Especializado para la Mujer (Dra. Beatriz Barragán)",
                tipo = TipoCentro.ESPECIALIDADES,
                direccion = "6ª Avenida Sur #96, Col. Centro, C.P. 30700",
                localidad = "Ginecología · Tapachula Centro",
                telefono = "9626427697",
                telefonoAlternativo = "9626427699",
                horario = "Lunes a Sábado 09:00 - 19:00 hrs",
                servicios = listOf(
                    "Cirugía Gineco-Obstétrica y Control de Embarazo",
                    "Ginecología Preventiva y Planificación Familiar",
                    "Atención Especializada para la Mujer"
                ),
                latitud = 14.900100,
                longitud = -92.266500,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),
            CentroSalud(
                id = "esp_hosp_metropolitano_pediatria",
                nombre = "Hospital Metropolitano del Sur — Pediatría y Especialidades",
                tipo = TipoCentro.ESPECIALIDADES,
                direccion = "Av. Central Oriente #67, Col. Centro, C.P. 30700",
                localidad = "Pediatría y Especialidades · Centro",
                telefono = "9626266581",
                telefonoAlternativo = "9626266590",
                horario = "Consulta Especializada y Atención 24 Horas",
                servicios = listOf(
                    "Pediatría, Neonatología y Urgencias Pediátricas",
                    "Ginecología, Obstetricia y Cirugía",
                    "Consultorios de Especialidades Médicas"
                ),
                latitud = 14.905600,
                longitud = -92.258700,
                esUrgencias24h = true,
                enlaceCitasWeb = null
            ),

            // --- Urología, Gastroenterología y Endocrinología ---
            CentroSalud(
                id = "esp_uro_castillo",
                nombre = "Dr. Franklin Castillo — Urología",
                tipo = TipoCentro.ESPECIALIDADES,
                direccion = "2ª Avenida Norte esq. 15ª Poniente #102, Col. Centro, C.P. 30700",
                localidad = "Urología · Zona Centro-Norte",
                telefono = "9626225338",
                horario = "Lunes a Sábado (previa cita)",
                servicios = listOf(
                    "Urología, Próstata y Vías Urinarias",
                    "Cálculos Renales (Piedras en el Riñón)",
                    "Infecciones Urinarias y Cirugía Urológica"
                ),
                latitud = 14.913500,
                longitud = -92.264800,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),
            CentroSalud(
                id = "esp_gastro_canseco",
                nombre = "Dr. José Antonio Canseco — Gastroenterología y Endoscopia",
                tipo = TipoCentro.ESPECIALIDADES,
                direccion = "13ª Avenida Norte #73, Col. Centro, C.P. 30700",
                localidad = "Gastroenterología · Tapachula",
                telefono = "9626265970",
                telefonoAlternativo = "9626254690",
                horario = "Lunes a Viernes 09:00 - 19:00 | Sábado 09:00 - 14:00 hrs",
                servicios = listOf(
                    "Gastroenterología y Endoscopia Digestiva",
                    "Gastritis, Colitis, Reflujo, Hígado y Vesícula",
                    "Colonoscopía y Enfermedades del Estómago"
                ),
                latitud = 14.912200,
                longitud = -92.256800,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),
            CentroSalud(
                id = "esp_endo_campos",
                nombre = "Unidad Endocrinológica Siglo XXI (Dr. Efrén Campos)",
                tipo = TipoCentro.ESPECIALIDADES,
                direccion = "5ª Avenida Norte #40 (entre 7ª y 9ª Oriente), Col. Centro, C.P. 30830",
                localidad = "Endocrinología · Tapachula Centro",
                telefono = "9622167757",
                horario = "Lunes a Sábado (previa cita)",
                servicios = listOf(
                    "Endocrinología, Tiroides y Metabolismo",
                    "Control Especializado de Diabetes y Obesidad",
                    "Trastornos Hormonales"
                ),
                latitud = 14.909600,
                longitud = -92.260800,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),
            CentroSalud(
                id = "esp_endo_ped_winkler",
                nombre = "Dr. Mauricio Pérez Winkler — Endocrinología Pediátrica",
                tipo = TipoCentro.ESPECIALIDADES,
                direccion = "9ª Avenida Norte #80 (entre 15ª y 17ª Oriente), Col. Centro, C.P. 30830",
                localidad = "Endocrinología Pediátrica · Centro-Norte",
                telefono = "9621365614",
                horario = "Lunes a Sábado (previa cita)",
                servicios = listOf(
                    "Endocrinología Pediátrica y Crecimiento Infantil",
                    "Diabetes Infantil, Tiroides y Pubertad",
                    "Atención Especializada para Niños y Adolescentes"
                ),
                latitud = 14.913800,
                longitud = -92.258700,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),

            // --- Fisioterapia, Rehabilitación, Psicología y Psiquiatría ---
            CentroSalud(
                id = "esp_fisio_cris",
                nombre = "CRIS — Centro de Rehabilitación Integral del Soconusco",
                tipo = TipoCentro.ESPECIALIDADES,
                direccion = "3ª Avenida Sur Prolongación #57 (entre 5ª Sur y 28ª Oriente), Tapachula",
                localidad = "Rehabilitación Física · Zona Sur",
                telefono = "9621684740",
                horario = "Lunes a Viernes 08:00 - 19:00 | Sábado 08:00 - 14:00 hrs",
                servicios = listOf(
                    "Medicina Física, Fisioterapia y Rehabilitación",
                    "Terapia Postoperatoria, Columna y Lesiones",
                    "Electromiografía y Neuroconducción"
                ),
                latitud = 14.892400,
                longitud = -92.261500,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),
            CentroSalud(
                id = "esp_fisio_crebita",
                nombre = "Fisioterapia & Quiropráctico CREBITA",
                tipo = TipoCentro.ESPECIALIDADES,
                direccion = "4ª Avenida Sur #57, Col. Centro, C.P. 30700",
                localidad = "Fisioterapia y Quiropráctica · Centro",
                telefono = "9626969398",
                horario = "Lunes a Sábado 09:00 - 19:00 hrs",
                servicios = listOf(
                    "Fisioterapia Ortopédica, Deportiva y Neurológica",
                    "Ajustes Quiroprácticos y Dolor de Espalda",
                    "Rehabilitación Respiratoria y Geriátrica"
                ),
                latitud = 14.902500,
                longitud = -92.265400,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),
            CentroSalud(
                id = "esp_psico_palomeque",
                nombre = "Dra. Sonia Palomeque — Psicología Clínica",
                tipo = TipoCentro.ESPECIALIDADES,
                direccion = "Zona Antiguo Aeropuerto, Tapachula, Chiapas (previa cita)",
                localidad = "Salud Mental · Antiguo Aeropuerto",
                telefono = "9621860665",
                horario = "Lunes a Sábado (previa cita y WhatsApp)",
                servicios = listOf(
                    "Psicoterapia Clínica Individual y Grupal",
                    "Atención de Ansiedad, Depresión y Estrés",
                    "Psicología de la Salud"
                ),
                latitud = 14.887400,
                longitud = -92.287800,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            ),
            CentroSalud(
                id = "esp_psiquia_sanchez",
                nombre = "Dra. Ana Dilma Sánchez — Psiquiatría y Paidopsiquiatría",
                tipo = TipoCentro.ESPECIALIDADES,
                direccion = "Sanatorio de Jesús, entre 22ª y 24ª Oriente, Planta Alta Cons. 5, Tapachula",
                localidad = "Psiquiatría · Zona Sur-Oriente",
                telefono = "9621527588",
                horario = "Lunes a Sábado (previa cita)",
                servicios = listOf(
                    "Psiquiatría Adultos, Adolescentes e Infantil",
                    "Diagnóstico de Ansiedad, Depresión, TDAH e Insomnio",
                    "Tratamiento Médico Especializado en Salud Mental"
                ),
                latitud = 14.894200,
                longitud = -92.257200,
                esUrgencias24h = false,
                enlaceCitasWeb = null
            )
        )
    }

    fun obtenerContactosEmergencia(): List<ContactoEmergencia> {
        return listOf(
            ContactoEmergencia(
                id = "911",
                titulo = "911 — Emergencias Nacional",
                entidad = "Centro de Control y Comando (C5 Chiapas)",
                telefono = "911",
                descripcion = "Línea única oficial para solicitar ambulancias, auxilio médico, policía, bomberos y rescate en todo Tapachula y el Soconusco.",
                esPrioritario = true
            ),
            ContactoEmergencia(
                id = "cruz_roja_tapachula",
                titulo = "Cruz Roja Mexicana Delegación Tapachula",
                entidad = "Atención Prehospitalaria y Ambulancias",
                telefono = "9626261949",
                telefonoAlternativo = "9626253506",
                descripcion = "9ª Avenida Norte esq. 1ª Calle Oriente, Col. Centro. Ambulancias 24 horas, primeros auxilios y traslados urgentes.",
                esPrioritario = true
            ),
            ContactoEmergencia(
                id = "pc_tapachula",
                titulo = "Protección Civil Municipal Tapachula",
                entidad = "Gobierno Municipal de Tapachula",
                telefono = "9626261085",
                telefonoAlternativo = "9626263957",
                descripcion = "Rescate en accidentes, traslados médicos de emergencia, inundaciones, sismos y contingencias en Tapachula y ejidos.",
                esPrioritario = true
            ),
            ContactoEmergencia(
                id = "bomberos_tapachula",
                titulo = "Heroico Cuerpo de Bomberos de Tapachula",
                entidad = "Rescate y Combate a Incendios",
                telefono = "9626252065",
                descripcion = "8ª Av. Sur entre 8ª y 10ª Pte., Col. Centro. Atención a incendios, fugas de gas, rescates vehiculares y emergencias químicas.",
                esPrioritario = true
            ),
            ContactoEmergencia(
                id = "hosp_urgencias_tapachula",
                titulo = "Urgencias Hospital General de Tapachula",
                entidad = "IMSS-Bienestar / Segundo Nivel",
                telefono = "9626281050",
                descripcion = "Carretera Antiguo Aeropuerto S/N. Urgencias 24 horas, traumatología, quirófano, ginecología y pediatría.",
                esPrioritario = true
            ),
            ContactoEmergencia(
                id = "linea_vida",
                titulo = "Línea de la Vida (Salud Mental Federal)",
                entidad = "Secretaría de Salud Federal",
                telefono = "8009112000",
                descripcion = "Atención psicológica gratuita y confidencial, crisis de ansiedad, depresión, prevención del suicidio y apoyo en adicciones las 24 horas.",
                esPrioritario = false
            ),
            ContactoEmergencia(
                id = "089",
                titulo = "089 — Denuncia Anónima Chiapas",
                entidad = "Gobierno del Estado de Chiapas",
                telefono = "089",
                descripcion = "Línea confidencial 24 horas para reportes anónimos de delitos, extorsión o situaciones de riesgo ciudadano.",
                esPrioritario = false
            )
        )
    }

    fun obtenerPortalesCitas(): List<PortalCita> {
        return listOf(
            PortalCita(
                id = "cita_imss",
                institucion = "IMSS Ordinario",
                titulo = "Cita Médica Digital IMSS (HGZ 1 / UMF 11)",
                tipoPoblacion = "Trabajadores y derechohabientes asegurados al IMSS",
                urlWeb = "https://citamedicadigital.imss.gob.mx/",
                urlRespaldo = "https://www.imss.gob.mx/cita-medica",
                telefonoCitas = "8006812525",
                requisitos = listOf(
                    "CURP del paciente",
                    "Número de Seguridad Social (NSS)",
                    "Correo electrónico activo para confirmación",
                    "Adscripción vigente en UMF No. 11 o HGZ No. 1"
                ),
                instrucciones = "Ingresa al portal oficial de Cita Médica Digital del IMSS, selecciona tu consulta de medicina familiar en turno matutino o vespertino y guarda tu comprobante."
            ),
            PortalCita(
                id = "cita_imss_bienestar",
                institucion = "IMSS-Bienestar (Salud Gratuita)",
                titulo = "Registro y Credencialización IMSS-Bienestar Tapachula",
                tipoPoblacion = "Población sin seguridad social (Hospital General y Centros de Salud)",
                urlWeb = "https://registro.imssbienestar.gob.mx/",
                urlRespaldo = "https://imssbienestar.gob.mx/",
                telefonoCitas = "8000300325",
                requisitos = listOf(
                    "CURP",
                    "Identificación oficial con fotografía (INE)",
                    "Comprobante de domicilio reciente en Tapachula",
                    "Fotografía digital de rostro para credencialización"
                ),
                instrucciones = "Regístrate en línea para obtener tu credencial gratuita de servicios médicos y medicamentos en el Hospital General de Tapachula y Centros de Salud Urbanos."
            ),
            PortalCita(
                id = "cita_issste",
                institucion = "ISSSTE",
                titulo = "Oficina Virtual y Citas ISSSTE (Hospital Dr. Roberto Nettel Flores)",
                tipoPoblacion = "Trabajadores federales, docentes y pensionados ISSSTE",
                urlWeb = "https://oficinavirtual.issste.gob.mx/",
                telefonoCitas = "5540001000",
                requisitos = listOf(
                    "RFC con homoclave",
                    "CURP del trabajador o derechohabiente",
                    "Carnet de citas médicas"
                ),
                instrucciones = "Agenda tu cita médica en la Oficina Virtual ISSSTE o a través de la línea telefónica Asissste (55 4000 1000) teniendo a la mano tu RFC."
            ),
            PortalCita(
                id = "cita_isstech",
                institucion = "ISSTECH Chiapas",
                titulo = "Citas y Servicios ISSTECH (Clínica Hospital Tapachula)",
                tipoPoblacion = "Trabajadores del Gobierno del Estado de Chiapas y magisterio estatal",
                urlWeb = "https://servicios.isstech.gob.mx/Isstech.php",
                urlRespaldo = "https://www.isstech.gob.mx/portal/",
                telefonoCitas = "9626253063",
                requisitos = listOf(
                    "CLIP (Clave de Identificación Personal)",
                    "Código de Afiliación (RFC sin homoclave)",
                    "Credencial vigente de derechohabiente ISSTECH"
                ),
                instrucciones = "Accede a ISSTECH Digital con tu CLIP y Código de Afiliación para programar consultas familiares, verificar trámites o consultar resultados."
            ),
            PortalCita(
                id = "portal_ssa_chiapas",
                institucion = "Secretaría de Salud Chiapas",
                titulo = "Jurisdicción Sanitaria VII y Campañas en Tapachula",
                tipoPoblacion = "Toda la población de Tapachula y el Soconusco",
                urlWeb = "https://www.saludchiapas.gob.mx/",
                urlRespaldo = "https://tapachula.gob.mx/",
                telefonoCitas = null,
                requisitos = listOf(
                    "Cartilla Nacional de Salud",
                    "CURP"
                ),
                instrucciones = "Consulta el calendario de vacunación, brigadas de nebulización contra dengue, jornadas de mastografía y módulos itinerantes de salud en Tapachula."
            )
        )
    }

    fun obtenerConsejosSalud(): List<ConsejoSalud> {
        return listOf(
            ConsejoSalud(
                id = "dengue_tapachula",
                categoria = "Enfermedades por Vectores",
                titulo = "Prevención de Dengue, Zika y Chikungunya en Tapachula",
                descripcion = "Por el clima cálido-húmedo y las lluvias intensas de Tapachula, el mosquito Aedes aegypti se reproduce rápidamente en patios, azoteas y depósitos de agua limpia.",
                recomendaciones = listOf(
                    "LAVA con jabón y cepillo tinacos, piletas, cisternas, tambos y bebederos de mascotas cada semana.",
                    "TAPA todo recipiente donde almacenes agua para consumo o limpieza doméstica.",
                    "VOLTEA cubetas, macetas, llantas y recipientes en patios que puedan acumular agua de lluvia.",
                    "TIRA cacharros, botellas y latas en desuso y mantén limpias canaletas de techo.",
                    "Usa repelente y mosquiteros en puertas y ventanas, especialmente al amanecer y atardecer."
                ),
                cuandoAcudirAUrgencias = "Si presentas fiebre alta, dolor intenso detrás de los ojos, dolor abdominal fuerte, sangrado de encías o nariz, moretones o vómito persistente, NO te automediques (evita aspirina, ibuprofeno o naproxeno) y acude de inmediato a Urgencias del Hospital General de Tapachula o tu clínica."
            ),
            ConsejoSalud(
                id = "calor_soconusco",
                categoria = "Clima y Temporada",
                titulo = "Golpe de Calor y Deshidratación en la Costa de Chiapas",
                descripcion = "Las altas temperaturas y la humedad del Soconusco incrementan el riesgo de deshidratación y golpe de calor en niñas, niños menores de 5 años, adultos mayores y personas que trabajan al aire libre.",
                recomendaciones = listOf(
                    "Bebe al menos 2 litros de agua purificada o hervida al día, incluso antes de sentir sed.",
                    "Evita exposición directa al sol entre las 11:00 AM y las 4:00 PM.",
                    "Usa ropa ligera de algodón, colores claros, sombrero o sombrilla y protector solar.",
                    "Solicita sobres gratuitos de Vida Suero Oral en el Centro de Salud Urbano Tapachula o Jurisdicción Sanitaria VII."
                ),
                cuandoAcudirAUrgencias = "Piel muy caliente y enrojecida sin sudoración, mareos intensos, confusión, pulso acelerado o desmayo son urgencias médicas: traslada a la persona a un lugar fresco y llama al 911 o Cruz Roja Tapachula (962 626 1949)."
            ),
            ConsejoSalud(
                id = "cronicas_tapachula",
                categoria = "Salud del Adulto",
                titulo = "Control Oportuno de Diabetes e Hipertensión",
                descripcion = "La hipertensión arterial y la diabetes tipo 2 suelen avanzar sin síntomas evidentes, pero detectadas a tiempo pueden controlarse eficazmente en primer nivel.",
                recomendaciones = listOf(
                    "Acude una vez al mes a tu Centro de Salud Urbano, UMF 11, ISSSTE o ISSTECH para revisión gratuita de presión y glucosa.",
                    "Reduce el consumo de refrescos, bebidas azucaradas, sal en exceso y alimentos ultraprocesados.",
                    "Realiza al menos 30 minutos diarios de caminata en horarios frescos (mañana o tarde).",
                    "Respeta los horarios de tus medicamentos y nunca los suspendas sin indicación médica."
                ),
                cuandoAcudirAUrgencias = "Dolor opresivo en el pecho o brazo izquierdo, dificultad repentina para hablar o mover un lado del cuerpo, presión muy elevada con dolor de cabeza intenso o glucosa mayor a 300 mg/dL requieren atención inmediata en Urgencias."
            ),
            ConsejoSalud(
                id = "embarazo_tapachula",
                categoria = "Salud Materna",
                titulo = "Control Prenatal y Signos de Alarma en el Embarazo",
                descripcion = "Toda mujer embarazada en Tapachula tiene derecho a seguimiento prenatal gratuito y oportuno desde el primer trimestre, con red de atención de segundo y tercer nivel.",
                recomendaciones = listOf(
                    "Acude al menos a 5 consultas prenatales programadas durante todo el embarazo.",
                    "Toma ácido fólico y hierro diariamente siguiendo la receta de tu unidad médica.",
                    "Mantén completas tus vacunas maternas recomendadas (Tdpa, Influenza y Tétanos).",
                    "Ten definido tu plan de emergencia familiar hacia el Hospital General de Tapachula o tu hospital de adscripción."
                ),
                cuandoAcudirAUrgencias = "Dolor de cabeza intenso, ver lucecitas o zumbido de oídos, hinchazón súbita de cara o manos, sangrado o salida de líquido vaginal, fiebre o disminución de movimientos del bebé: acude de INMEDIATO a Urgencias del Hospital General de Tapachula (o Ciudad Salud si cuentas con referencia obstétrica)."
            ),
            ConsejoSalud(
                id = "sismos_tapachula",
                categoria = "Protección Civil",
                titulo = "Protocolo de Sismo en Tapachula y el Soconusco",
                descripcion = "Chiapas y la frontera con Guatemala forman una de las zonas de mayor actividad sísmica del país. Tener un plan familiar y mochila de emergencia reduce lesiones y pánico.",
                recomendaciones = listOf(
                    "Identifica zonas de menor riesgo en casa y trabajo (muros de carga, lejos de vidrios, anaqueles y cables).",
                    "Durante el temblor: conserva la calma, agáchate, cúbrete y sujétate; NO corras ni uses elevadores.",
                    "Al terminar: corta gas y electricidad si hay olor o daño, sal ordenadamente y avisa a tu familia por mensaje (evita saturar llamadas).",
                    "Ten lista tu Mochila de Emergencia con agua, linterna, medicamentos activos y copias de documentos o Cartilla Digital."
                ),
                cuandoAcudirAUrgencias = "Si hay personas lesionadas, atrapadas, fugas de gas, olor a quemado o grietas estructurales graves, evacúa de inmediato y llama al 911 o Protección Civil Tapachula (962 626 1085)."
            ),
            ConsejoSalud(
                id = "lluvias_huracanes_soconusco",
                categoria = "Clima y Temporada",
                titulo = "Temporada de Lluvias, Inundaciones y Huracanes",
                descripcion = "Las lluvias torrenciales en Tapachula elevan el riesgo de encharcamientos, deslaves en zona alta, infecciones gastrointestinales y brotes de dengue.",
                recomendaciones = listOf(
                    "Desazolva coladeras, canaletas y patios antes de tormentas; evita tirar basura en calles y ríos.",
                    "Nunca cruces a pie ni en vehículo corrientes de agua, arroyos crecidos o calles inundadas.",
                    "Hierve o desinfecta el agua de consumo tras lluvias fuertes y lava bien frutas y verduras.",
                    "Revisa patios 24 horas después de la lluvia para vaciar agua estancada y prevenir criaderos de mosquito."
                ),
                cuandoAcudirAUrgencias = "En caso de inundación en vivienda, riesgo de deslave, choque eléctrico o caída de cables, evacúa a zona alta y llama al 911 o Protección Civil (962 626 1085)."
            )
        )
    }

    fun obtenerGuiasPrimerosAuxilios(): List<GuiaPrimerosAuxilios> {
        return listOf(
            GuiaPrimerosAuxilios(
                id = "pa_atragantamiento",
                titulo = "Atragantamiento (Maniobra de Heimlich)",
                nivelUrgencia = "Actuar de inmediato",
                resumen = "Cuando la persona no puede toser, hablar ni respirar y se lleva las manos al cuello.",
                pasos = listOf(
                    "Si tose con fuerza, anímala a seguir tosiendo; NO la golpees si aún respira.",
                    "Si no respira ni emite sonido, colócate detrás de ella y rodea su cintura con tus brazos.",
                    "Cierra una mano en puño con el pulgar hacia adentro justo arriba del ombligo (boca del estómago).",
                    "Sujeta el puño con tu otra mano y presiona rápido hacia adentro y arriba hasta expulsar el objeto.",
                    "Si pierde el conocimiento, recuéstala en el suelo, llama al 911 e inicia RCP."
                ),
                noHacer = listOf(
                    "No metas los dedos a ciegas en la garganta si no ves el objeto.",
                    "No des agua ni pan para 'bajar' el objeto."
                )
            ),
            GuiaPrimerosAuxilios(
                id = "pa_rcp",
                titulo = "RCP Básico (Solo con las manos)",
                nivelUrgencia = "Emergencia vital · Llamar 911",
                resumen = "Si una persona adulta está inconsciente y NO respira o solo jadea.",
                pasos = listOf(
                    "Verifica que la zona sea segura, sacude suavemente sus hombros y pregunta si está bien.",
                    "Llama de inmediato al 911 (en altavoz) y pide un desfibrilador (DEA) si hay uno cerca.",
                    "Acuesta a la persona boca arriba sobre una superficie firme.",
                    "Coloca el talón de una mano en el centro del pecho (entre los pezones) y entrelaza la otra mano encima.",
                    "Presiona fuerte y rápido (5 cm de profundidad, 100 a 120 por minuto) dejando subir el pecho sin parar hasta que llegue auxilio."
                ),
                noHacer = listOf(
                    "No flexiones los codos al comprimir; usa el peso de tus hombros.",
                    "No interrumpas las compresiones por más de 10 segundos."
                )
            ),
            GuiaPrimerosAuxilios(
                id = "pa_alacran",
                titulo = "Picadura de Alacrán o Mordedura (Soconusco)",
                nivelUrgencia = "Valoración médica urgente",
                resumen = "Frecuente en zonas cálidas de Tapachula y ejidos; niños y adultos mayores tienen prioridad.",
                pasos = listOf(
                    "Mantén la calma y evita que la persona camine o haga esfuerzos físicos.",
                    "Lava suavemente la zona con agua limpia y jabón neutro.",
                    "Aplica compresa fría o hielo envuelto en tela durante 10 minutos para aliviar dolor local.",
                    "Traslada de inmediato al Hospital General de Tapachula o Centro de Salud para aplicación de faboterápico si hay síntomas."
                ),
                noHacer = listOf(
                    "NO hagas cortes en la piel ni intentes succionar el veneno con la boca.",
                    "NO apliques torniquetes ni remedios caseros (ajo, café, petróleo o hierbas).",
                    "Si es mordedura de serpiente, no administres alcohol ni aspirina."
                )
            ),
            GuiaPrimerosAuxilios(
                id = "pa_convulsion",
                titulo = "Convulsiones / Crisis Epiléptica",
                nivelUrgencia = "Proteger cabeza y cronometrar",
                resumen = "Movimientos involuntarios bruscos con pérdida de conciencia temporal.",
                pasos = listOf(
                    "Retira objetos duros, muebles o vidrios alrededor para evitar golpes.",
                    "Coloca algo suave y plano (suéter o toalla) debajo de la cabeza.",
                    "Gira a la persona suavemente de lado (posición lateral de seguridad) para evitar que se ahogue con saliva.",
                    "Mide el tiempo: si dura más de 5 minutos, se repite o es su primera crisis, llama al 911."
                ),
                noHacer = listOf(
                    "NUNCA metas objetos, cucharas ni dedos en la boca.",
                    "No sujetes brazos ni piernas con fuerza durante las sacudidas.",
                    "No des agua ni medicinas hasta que esté 100% despierta."
                )
            ),
            GuiaPrimerosAuxilios(
                id = "pa_quemadura",
                titulo = "Quemaduras Térmicas o por Líquidos",
                nivelUrgencia = "Enfriar con agua limpia",
                resumen = "Atención inicial para reducir daño en piel antes de acudir a clínica.",
                pasos = listOf(
                    "Coloca la zona afectada bajo chorro suave de agua fresca (no helada) por 15 a 20 minutos.",
                    "Retira con cuidado anillos, relojes o ropa suelta antes de que se inflame (si NO está pegada).",
                    "Cubre sin apretar con gasa estéril húmeda o plástico limpio tipo film.",
                    "Acude a urgencias si abarca cara, manos, pies, genitales o mide más que la palma de la mano."
                ),
                noHacer = listOf(
                    "NO rompas las ampollas.",
                    "NO untes pasta dental, mantequilla, aceite, huevo ni pomadas caseras.",
                    "No pongas hielo directo sobre la quemadura."
                )
            ),
            GuiaPrimerosAuxilios(
                id = "pa_hemorragia",
                titulo = "Control de Hemorragia / Sangrado Fuerte",
                nivelUrgencia = "Presión directa continua",
                resumen = "Corte profundo o herida con salida abundante de sangre.",
                pasos = listOf(
                    "Si tienes guantes o bolsa limpia, úsalos para protegerte.",
                    "Aplica presión FIRME y constante directamente sobre la herida con gasa o tela limpia.",
                    "Si la tela se empapa de sangre, NO la quites: coloca otra gasa encima y sigue presionando.",
                    "Llama al 911 o traslada de inmediato si el sangrado no cede tras 10 minutos de presión continua."
                ),
                noHacer = listOf(
                    "No retires el primer apósito porque rompes el coágulo que empieza a formarse.",
                    "No apliques café, tierra ni alcohol directo en heridas abiertas profundas."
                )
            ),
            GuiaPrimerosAuxilios(
                id = "pa_serpiente",
                titulo = "Mordedura de Serpiente (Soconusco)",
                nivelUrgencia = "Urgencia hospitalaria · Antiveneno",
                resumen = "En zonas rurales, cafetales o ejidos de Tapachula puede requerir faboterápico antiviperino inmediato.",
                pasos = listOf(
                    "Aleja a la persona de la serpiente y mantenla completamente quieta y acostada para frenar la circulación del veneno.",
                    "Retira anillos, relojes o calzado apretado antes de que la extremidad se inflame.",
                    "Inmoviliza la extremidad afectada al nivel del corazón o ligeramente debajo y lava suavemente con agua y jabón.",
                    "Traslada de inmediato al Hospital General de Tapachula; si es seguro desde lejos, recuerda el color/forma de la serpiente sin intentar atraparla."
                ),
                noHacer = listOf(
                    "NUNCA hagas cortes, ni succiones con la boca, ni pongas torniquetes apretados.",
                    "No apliques hielo directo, electricidad, alcohol ni remedios caseros."
                )
            ),
            GuiaPrimerosAuxilios(
                id = "pa_intoxicacion_alimentaria",
                titulo = "Intoxicación Alimentaria / Deshidratación Aguda",
                nivelUrgencia = "Hidratación oral inmediata",
                resumen = "Vómito repetido, diarrea súbita o cólicos tras comer alimentos en mal estado o por calor.",
                pasos = listOf(
                    "Inicia Vida Suero Oral en cucharaditas o sorbos pequeños cada 3 a 5 minutos (evita beber grandes tragos de golpe).",
                    "Vigila signos de deshidratación: boca muy seca, llanto sin lágrimas, ojos hundidos o poca orina.",
                    "Guarda reposo en lugar fresco y ofrece dieta blanda solo cuando cesen los vómitos.",
                    "Acude a Urgencias si hay fiebre alta, sangre en heces, vómito incoercible o si es niño pequeño o adulto mayor."
                ),
                noHacer = listOf(
                    "No des refrescos, bebidas deportivas azucaradas ni antidiarreicos sin receta.",
                    "No induzcas el vómito ni tomes antibióticos sin valoración médica."
                )
            )
        )
    }
}
