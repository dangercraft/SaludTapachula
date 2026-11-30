package com.tapachula.salud.presentation.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import com.tapachula.salud.data.alarms.TipoRecordatorio
import com.tapachula.salud.data.local.SemaforoVital
import com.tapachula.salud.data.local.TipoSignoVital
import com.tapachula.salud.data.repository.SaludTapachulaRepository
import com.tapachula.salud.domain.model.TipoCentro
import com.tapachula.salud.util.EstadoHorario
import java.security.MessageDigest
import java.util.Locale

@Immutable
data class AppStrings(
    val languageCode: String = "es",
    val languageNativeName: String = "Español",
    val isRtl: Boolean = false,
    val translations: Map<String, String> = emptyMap()
) {
    val isEnglish: Boolean get() = languageCode.startsWith("en", ignoreCase = true)

    val locale: Locale
        get() = when {
            languageCode == "es" -> Locale("es", "MX")
            languageCode.contains("-") -> {
                val parts = languageCode.split("-")
                Locale(parts[0], parts[1])
            }
            else -> Locale(languageCode)
        }

    operator fun get(key: String): String {
        if (languageCode == "es") return BaseStringsEs[key] ?: key
        return translations[key]?.takeIf { it.isNotBlank() } ?: BaseStringsEs[key] ?: key
    }

    fun fmt(key: String, vararg args: Any): String {
        var result = get(key)
        args.forEachIndexed { idx, arg ->
            result = result.replace("{$idx}", arg.toString())
        }
        return result
    }

    /** Traduce dinámicamente textos del catálogo médico (horarios, servicios, guías, emergencias, etc.). */
    fun tr(spanishText: String): String {
        if (spanishText.isBlank() || languageCode == "es") return spanishText
        val hKey = contentKey(spanishText)
        return translations[hKey]?.takeIf { it.isNotBlank() }
            ?: translations[spanishText]?.takeIf { it.isNotBlank() }
            ?: spanishText
    }

    fun tipoCentro(tipo: TipoCentro): String = when (tipo) {
        TipoCentro.HOSPITAL_URGENCIAS -> get("tipo_hosp_24h")
        TipoCentro.CLINICA_IMSS -> get("tipo_imss")
        TipoCentro.CLINICA_ISSSTE -> get("tipo_issste")
        TipoCentro.CRUZ_ROJA -> get("tipo_cruz_roja")
        TipoCentro.CENTRO_SALUD -> get("tipo_centro_salud")
        TipoCentro.CLINICA_PRIVADA -> get("tipo_privada")
        TipoCentro.FARMACIA_CLINICA -> get("tipo_farmacia")
        TipoCentro.VETERINARIA -> get("tipo_vet")
    }

    fun estadoHorario(estado: EstadoHorario): String = when (estado) {
        EstadoHorario.ABIERTO_24H -> get("horario_24h")
        EstadoHorario.ABIERTO -> get("horario_abierto")
        EstadoHorario.CERRADO -> get("horario_cerrado")
        EstadoHorario.CONSULTAR -> get("horario_consultar")
    }

    fun tipoSignoVital(tipo: TipoSignoVital): String = when (tipo) {
        TipoSignoVital.PRESION -> get("vital_presion")
        TipoSignoVital.GLUCOSA -> get("vital_glucosa")
        TipoSignoVital.TEMPERATURA -> get("vital_temperatura")
    }

    fun semaforoVital(sem: SemaforoVital): String = when (sem) {
        SemaforoVital.NORMAL -> get("sem_normal")
        SemaforoVital.PRECAUCION -> get("sem_precaucion")
        SemaforoVital.URGENCIA -> get("sem_urgencia")
    }

    fun tipoRecordatorio(tipo: TipoRecordatorio): String = when (tipo) {
        TipoRecordatorio.MEDICAMENTO -> get("rec_medicamento")
        TipoRecordatorio.CITA -> get("rec_cita")
        TipoRecordatorio.MASCOTA -> get("rec_mascota")
    }

    fun frecuencia(cadaHoras: Int): String = when (cadaHoras) {
        0 -> get("freq_unico")
        720 -> get("freq_30d")
        4320 -> get("freq_6m")
        else -> fmt("freq_horas", cadaHoras)
    }

    fun especieMascota(especie: String): String = when (especie.trim().lowercase()) {
        "perro" -> get("esp_perro")
        "gato" -> get("esp_gato")
        "otro" -> get("esp_otro")
        else -> especie
    }

    fun perfilNombre(perfil: String): String = when (perfil) {
        "Personal" -> get("perfil_personal")
        "Mamá" -> get("perfil_mama")
        "Papá" -> get("perfil_papa")
        else -> perfil
    }

    fun distancia(distanciaKm: Double): String {
        return if (distanciaKm < 1.0) {
            val metros = (distanciaKm * 1000).toInt().coerceAtLeast(10)
            fmt("distancia_m", metros)
        } else {
            fmt("distancia_km", String.format(locale, "%.1f", distanciaKm))
        }
    }

    companion object {
        const val PACK_SCHEMA_VERSION = 1

        fun contentKey(spanishText: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(spanishText.trim().toByteArray(Charsets.UTF_8))
            val sb = StringBuilder("c_")
            for (i in 0 until 5) {
                sb.append(String.format("%02x", digest[i]))
            }
            return sb.toString()
        }

        /** Recopila el 100% de cadenas traducibles (UI + catálogo médico completo) para generación/descarga de paquetes. */
        fun collectAllTranslatableEntries(repository: SaludTapachulaRepository): LinkedHashMap<String, String> {
            val map = LinkedHashMap<String, String>()
            map.putAll(BaseStringsEs)

            fun addCatalog(text: String) {
                val t = text.trim()
                if (t.isNotBlank()) {
                    map[contentKey(t)] = t
                }
            }

            repository.obtenerCentrosDeSalud().forEach { c ->
                addCatalog(c.localidad)
                addCatalog(c.horario)
                c.servicios.forEach { addCatalog(it) }
            }
            repository.obtenerContactosEmergencia().forEach { e ->
                addCatalog(e.titulo)
                addCatalog(e.entidad)
                addCatalog(e.descripcion)
                addCatalog(e.disponibilidad)
            }
            repository.obtenerPortalesCitas().forEach { p ->
                addCatalog(p.institucion)
                addCatalog(p.titulo)
                addCatalog(p.tipoPoblacion)
                addCatalog(p.instrucciones)
                p.requisitos.forEach { addCatalog(it) }
            }
            repository.obtenerConsejosSalud().forEach { c ->
                addCatalog(c.categoria)
                addCatalog(c.titulo)
                addCatalog(c.descripcion)
                c.recomendaciones.forEach { addCatalog(it) }
                addCatalog(c.cuandoAcudirAUrgencias)
            }
            repository.obtenerGuiasPrimerosAuxilios().forEach { g ->
                addCatalog(g.titulo)
                addCatalog(g.nivelUrgencia)
                addCatalog(g.resumen)
                g.pasos.forEach { addCatalog(it) }
                g.noHacer.forEach { addCatalog(it) }
            }
            return map
        }
    }
}

val BaseStringsEs: LinkedHashMap<String, String> = linkedMapOf(
    // App & Navegación
    "app_title" to "Salud Tapachula",
    "app_subtitle" to "Tapachula, Chiapas",
    "tab_inicio" to "Inicio",
    "tab_centros" to "Centros",
    "tab_auxilio" to "Auxilio",
    "tab_mapa" to "Mapa",
    "tab_citas" to "Citas",
    "tab_prevencion" to "Prevención",
    "cd_perfil" to "Perfil y actualizaciones",
    "cd_theme_light" to "Cambiar a modo claro",
    "cd_theme_dark" to "Cambiar a modo oscuro",
    "cd_back" to "Volver",
    "cd_close" to "Cerrar",
    "cd_clear" to "Limpiar",
    "cd_delete" to "Eliminar",
    "cd_favorite" to "Favorito",
    "cd_share" to "Compartir",

    // Selector de Idioma (Primer inicio y Perfil)
    "lang_welcome_title" to "Elige tu idioma",
    "lang_welcome_sub" to "Para mantener la app muy ligera, solo se descarga el idioma que elijas (~35 KB) y después funciona sin internet.",
    "lang_search_placeholder" to "Buscar cualquier idioma del mundo...",
    "lang_popular_section" to "Idiomas populares",
    "lang_all_section" to "Todos los idiomas del mundo ({0})",
    "lang_downloaded_section" to "Idiomas descargados en este teléfono",
    "lang_included_offline" to "Incluido · 0 KB",
    "lang_offline_kb" to "Descargado · {0} KB",
    "lang_download_approx" to "Descargar · ~35 KB",
    "lang_active_badge" to "Activo",
    "lang_confirm_title" to "Descargar e instalar idioma",
    "lang_confirm_body" to "¿Confirmas que deseas descargar el paquete de {0} (~35 KB) y cambiar toda la aplicación a este idioma? Una vez descargado funcionará sin internet.",
    "lang_confirm_btn" to "Descargar y aplicar",
    "lang_cancel_btn" to "Cancelar",
    "lang_downloading" to "Descargando paquete de {0}...",
    "lang_downloading_step" to "Traduciendo e instalando idioma ({0}%)",
    "lang_error_no_net" to "No se pudo descargar el idioma. Verifica tu conexión a internet e intenta de nuevo.",
    "lang_retry_btn" to "Reintentar",
    "lang_continue_es" to "Continuar en Español",
    "lang_change_btn" to "Cambiar",
    "lang_card_title" to "Idioma: {0}",
    "lang_card_sub" to "Elige cualquier idioma del mundo (descarga ligera bajo demanda)",
    "lang_delete_pack" to "Eliminar idioma descargado",
    "lang_redownload_pack" to "Actualizar paquete",
    "lang_no_results" to "No se encontró ningún idioma con ese nombre.",
    "lang_storage_used" to "Espacio usado por idiomas: {0} KB",
    "lang_confirm_switch_title" to "Cambiar idioma",
    "lang_confirm_switch_body" to "¿Deseas cambiar toda la aplicación a {0}? Este paquete ya está descargado en tu teléfono (sin uso de datos).",
    "lang_apply_btn" to "Cambiar idioma",

    // InicioScreen
    "auxilio_rapido_titulo" to "Auxilio Rápido 24h",
    "auxilio_rapido_sub" to "Marcación inmediata y alerta SOS",
    "btn_cruz_roja" to "Cruz Roja",
    "btn_prot_civil" to "Prot. Civil",
    "boton_sos_gps_ice" to "Enviar SOS (GPS + ICE) y llamar 911",
    "servicios_principales" to "Servicios Principales",
    "tile_centros" to "Centros",
    "metric_unidades" to "{0} unidades",
    "tile_citas" to "Citas Médicas",
    "metric_portales" to "{0} portales",
    "tile_mapa" to "Mapa",
    "metric_gps_vivo" to "GPS en vivo",
    "tile_prevencion" to "Prevención",
    "metric_guias" to "{0} guías",
    "medicinas_y_alarmas" to "Medicinas, Signos y Recetas",
    "proxima_alarma" to "Próxima: {0} · {1}",
    "programar_tomas_hint" to "Programa tomas cada 6, 8, 12 o 24 h",
    "alarmas_activas_count" to "{0} activas",
    "btn_configurar" to "Configurar",
    "avisos_campanas_titulo" to "Avisos y Campañas en Tapachula",
    "mis_favoritas" to "Mis Unidades Favoritas",
    "btn_llamar" to "Llamar",
    "btn_mapa" to "Mapa",
    "ficha_ice_titulo" to "Ficha Médica de Emergencia (ICE)",
    "ice_sangre" to "Sangre: {0}",
    "ice_tel" to "Tel ICE: {0}",
    "ice_lista_perfil" to "Ficha lista en tu Perfil",
    "ice_guarda_hint" to "Guarda tu tipo de sangre, alergias y contacto de emergencia",
    "btn_abrir" to "Abrir",
    "salud_animal_titulo" to "Salud Animal · Mis Mascotas",
    "mascotas_registra_hint" to "Registra vacunas y desparasitación en tu Perfil",
    "btn_ver" to "Ver",
    "red_hospitalaria_titulo" to "Red Hospitalaria de Tapachula",
    "red_hosp_general" to "• Hospital General de Tapachula (2º Nivel · 24h): Urgencias abiertas, cirugía, obstetricia y hospitalización en Carr. Antiguo Aeropuerto.",
    "red_hosp_ciudad_salud" to "• HRAE \"Ciudad Salud\" (3er Nivel · Alta Especialidad): Atención de alta complejidad (oncología, cardiología, neurocirugía) en Carr. Puerto Madero Km 15+200 mediante hoja de referencia.",

    // CentrosSaludScreen
    "search_centros_placeholder" to "Buscar clínica, farmacia, síntoma o servicio...",
    "filter_todos_count" to "Todos ({0})",
    "filter_todos" to "Todos",
    "filter_mas_cercanos" to "Más cercanos",
    "filter_solo_24h" to "Solo 24h",
    "filter_favoritos_count" to "Favoritos ({0})",
    "filter_favoritos" to "Favoritos",
    "searching_centros" to "Buscando unidades médicas en Tapachula...",
    "resultados_unidades" to "{0} unidades médicas encontradas",
    "resultados_cercania" to " · ordenadas por cercanía",
    "empty_centros" to "No se encontraron unidades médicas con ese filtro.",
    "servicios_principales_card" to "Servicios principales",
    "linea_alternativa" to "Línea alternativa: {0}",
    "btn_en_mapa" to "En Mapa",
    "btn_como_llegar" to "Cómo llegar",
    "btn_compartir" to "Compartir",
    "cd_abrir_web" to "Abrir portal web",
    "cd_quitar_fav" to "Quitar favorito",
    "cd_guardar_fav" to "Guardar favorito",
    "cd_reportar_cambio" to "Reportar cambio de datos",
    "reportar_titulo" to "Reportar cambio de datos",
    "reportar_motivo_1" to "Teléfono cambió",
    "reportar_motivo_2" to "Horario desactualizado",
    "reportar_motivo_3" to "Cerrado o se mudó",
    "reportar_motivo_4" to "Otro dato",
    "reportar_detalle_label" to "¿Cuál es el dato correcto? (opcional)",
    "reportar_enviar_btn" to "Enviar reporte",
    "btn_cancelar" to "Cancelar",
    "distancia_m" to "A {0} m",
    "distancia_km" to "A {0} km",

    // EmergenciasScreen
    "emerg_banner_titulo" to "Auxilio y Emergencias",
    "emerg_banner_sub" to "Ambulancias, Cruz Roja, Bomberos y rescate en Tapachula",
    "emerg_marcar_911" to "Marcar 911 ahora",
    "emerg_directorio_titulo" to "Directorio Verificado de Tapachula ({0})",
    "emerg_tel_alt" to "Teléfono alternativo: {0}",
    "primeros_auxilios_titulo" to "Primeros Auxilios sin internet",
    "pa_que_hacer" to "Qué hacer paso a paso:",
    "pa_no_hacer" to "Qué NO hacer:",
    "protocolo_titulo" to "Protocolo de Auxilio en Tapachula",
    "protocolo_paso_1" to "1. Conserva la calma y asegura el área antes de mover al paciente.",
    "protocolo_paso_2" to "2. Indica tu ubicación exacta: calle, avenida, colonia o ejido y una referencia cercana.",
    "protocolo_paso_3" to "3. Informa si la persona está consciente, respira con normalidad o presenta sangrado.",
    "protocolo_paso_4" to "4. Ante urgencias graves sin seguro social, la ambulancia trasladará al Hospital General de Tapachula; si es derechohabiente, al HGZ 1 IMSS, ISSSTE o ISSTECH.",
    "protocolo_paso_5" to "5. Mantén despejado el acceso para la ambulancia y ten a la mano identificación oficial.",

    // MapaSaludScreen
    "cd_mi_ubicacion" to "Mi Ubicación",
    "cd_centrar_tapachula" to "Centrar en Tapachula",
    "cd_compartir_unidad" to "Compartir unidad",

    // CitasMedicasScreen
    "citas_titulo" to "Solicitud de Citas Médicas",
    "citas_btn_recordatorio" to "Programar recordatorio de cita o medicina",
    "citas_intro" to "Portales oficiales verificados para agendar consultas en IMSS, IMSS-Bienestar, ISSSTE, ISSTECH y Jurisdicción Sanitaria VII en Tapachula.",
    "citas_dirigido_a" to "Dirigido a: {0}",
    "citas_requisitos" to "Requisitos",
    "citas_abrir_portal" to "Abrir portal oficial de citas",
    "citas_portal_alt" to "Portal institucional alternativo",
    "citas_agendar_tel" to "Agendar por teléfono ({0})",
    "citas_info_titulo" to "Atención en Primer Nivel y Alta Especialidad",
    "citas_info_body" to "En el Centro de Salud Urbano Tapachula la consulta general se solicita con Cartilla Nacional de Salud y CURP. Para citas de 3er nivel en HRAE \"Ciudad Salud\" se requiere hoja de referencia médica de un centro de salud u hospital de segundo nivel.",

    // PrevencionScreen
    "prev_titulo" to "Prevención y Cuidado",
    "prev_intro" to "Guías prácticas diseñadas para el clima tropical y las necesidades de salud de Tapachula y la región del Soconusco.",
    "prev_medidas" to "Medidas recomendadas",
    "prev_urgencias_titulo" to "¿Cuándo acudir a urgencias?",

    // MedicinasAlarmasScreen
    "med_subtitulo" to "Control familiar diario y resurtido",
    "btn_registrar" to "Registrar",
    "btn_guardar" to "Guardar",
    "btn_alarma" to "Alarma",
    "subtab_alarmas" to "Alarmas ({0})",
    "subtab_bitacora" to "Bitácora ({0})",
    "subtab_signos" to "Signos ({0})",
    "subtab_recetas" to "Recetas ({0})",
    "proxima_perfil" to "Próxima ({0}): {1}",
    "sin_alarmas_activas" to "Sin alarmas activas",
    "sin_alarmas_desc" to "Programa medicinas, contador de pastillas, citas o vacunas.",
    "permiso_alarmas_titulo" to "Activa avisos exactos para que tus alarmas suenen a tiempo",
    "btn_permitir_notif" to "Permitir notificaciones",
    "btn_alarmas_exactas" to "Alarmas exactas",
    "empty_alarmas_titulo" to "Programa tu primer recordatorio",
    "empty_alarmas_desc" to "Elige integrante familiar, medicina, dosis, existencias en caja y horario en segundos.",
    "btn_crear_alarma" to "Crear alarma de medicina",
    "bitacora_titulo" to "Bitácora de tomas (últimos 30 días)",
    "bitacora_desc" to "Cada vez que marcas \"Ya la tomé\" desde la app, notificación o widget, se guarda aquí la fecha y hora exacta para tu médico.",
    "btn_enviar_medico" to "Enviar al médico",
    "btn_limpiar" to "Limpiar",
    "bitacora_empty" to "Aún no hay tomas registradas en la bitácora.",
    "signos_vitales_titulo" to "Presión, Glucosa y Temp.",
    "signos_desc" to "Lleva un control diario con semáforo visual (Normal, Precaución o Urgencias) para compartir con tu médico.",
    "btn_nueva_lectura" to "Nueva lectura",
    "btn_enviar" to "Enviar",
    "recetas_titulo" to "Recetas Médicas y Carnet",
    "recetas_desc" to "Guarda fotos de tus recetas o carnet de citas de forma privada dentro del teléfono para mostrarlas en la farmacia o clínica sin internet.",
    "btn_agregar_receta" to "Agregar foto de receta o carnet",
    "btn_cerrar" to "Cerrar",
    "stock_bajo" to "¡Resurtir pronto! Quedan {0} dosis en caja",
    "stock_normal" to "Quedan {0} dosis en caja",
    "alarma_proxima" to "Próxima: {0}",
    "alarma_pausada" to "Pausada",
    "btn_asisti" to "Asistí",
    "btn_ya_tome" to "Ya la tomé",
    "dlg_prog_nuevo" to "Programar recordatorio",
    "dlg_prog_editar" to "Editar recordatorio",
    "dlg_para_quien" to "¿Para quién es?",
    "dlg_nombre_cita" to "Lugar o especialidad",
    "dlg_nombre_mascota" to "Cuidado o vacuna de tu mascota",
    "dlg_nombre_med" to "Nombre del medicamento",
    "dlg_detalle_cita" to "Detalle / Consultorio",
    "dlg_dosis" to "Dosis",
    "dlg_stock_label" to "Pastillas/dosis en caja (aviso resurtido)",
    "dlg_stock_placeholder" to "Opcional, ej. 20",
    "dlg_frecuencia" to "Frecuencia",
    "dlg_hora_inicio" to "Hora de inicio",
    "dlg_nota_opcional" to "Nota opcional (ej. Después de comer)",
    "btn_guardar_alarma" to "Guardar alarma",
    "dlg_vital_titulo" to "Registrar signo vital",
    "dlg_sistolica" to "Sistólica (120)",
    "dlg_diastolica" to "Diastólica (80)",
    "dlg_glucosa" to "Glucosa mg/dL (ej. 98)",
    "dlg_temperatura" to "Temperatura °C (ej. 36.6)",
    "dlg_momento" to "Momento (ej. En ayunas / Con malestar)",
    "dlg_receta_titulo" to "Guardar receta o carnet",
    "dlg_receta_nombre" to "Título (ej. Receta IMSS Noviembre)",
    "dlg_receta_notas" to "Notas opcionales (ej. Clínica UMF 11)",
    "btn_camara" to "Cámara",
    "btn_galeria" to "Galería",
    "freq_unico" to "Recordatorio único",
    "freq_30d" to "Cada 30 días",
    "freq_6m" to "Cada 6 meses",
    "freq_horas" to "Cada {0} h",
    "freq_diario" to "Diario (24 h)",
    "freq_una_vez" to "Una sola vez",
    "dosis_default_tableta" to "1 tableta",
    "dosis_default_cita" to "Consulta médica",
    "dosis_default_mascota" to "Vacuna / Dosis",
    "dosis_1_dosis" to "1 dosis",
    "med_chip_1" to "Paracetamol",
    "med_chip_2" to "Losartán",
    "med_chip_3" to "Metformina",
    "med_chip_4" to "Omeprazol",
    "med_chip_5" to "Ibuprofeno",
    "med_chip_6" to "Antibiótico",
    "med_chip_7" to "Insulina",
    "pet_chip_1" to "Antirrábica",
    "pet_chip_2" to "Desparasitación",
    "pet_chip_3" to "Quíntuple",
    "pet_chip_4" to "Revisión Vet",
    "dose_chip_1" to "1 tableta",
    "dose_chip_2" to "½ tableta",
    "dose_chip_3" to "1 cápsula",
    "dose_chip_4" to "5 ml",
    "dose_chip_5" to "10 ml",
    "dose_chip_6" to "10 UI",
    "hoy_hora" to "Hoy {0}",

    // PerfilScreen
    "perfil_titulo" to "Perfil de la aplicación",
    "perfil_subtitulo" to "Familia, idioma, actualizaciones OTA y preferencias",
    "version_instalada" to "Versión instalada: v{0} (build {1})",
    "catalogo_activo" to "Catálogo activo: Rev. {0} · {1} unidades médicas",
    "centro_actualizaciones" to "Centro de Actualizaciones",
    "descargando_paquete" to "Descargando paquete: {0}%",
    "comprobando_linea" to "Comprobando en línea...",
    "buscar_actualizaciones" to "Buscar actualizaciones en línea",
    "ultima_version_pub" to "Última versión publicada: v{0} (build {1}) · Catálogo Rev. {2}",
    "fecha_label" to "Fecha: {0}",
    "instalar_descargada" to "Instalar v{0} descargada",
    "descargar_instalar" to "Descargar e instalar v{0}",
    "ota_nota" to "Nota: Las nuevas clínicas, farmacias y teléfonos se actualizan al instante en línea sin reinstalar la app. Si hay una nueva función de código, puedes descargar e instalar el paquete desde aquí.",
    "ota_detalle" to "Detalle: {0}",
    "ficha_ice_perfil" to "Ficha Médica ICE ({0})",
    "ice_guardada_tipo" to "Guardada localmente · Tipo {0}",
    "ice_sin_definir" to "sin definir",
    "ice_toca_guardar" to "Toca para guardar sangre, alergias y contacto ICE",
    "integrante_familia" to "Integrante de la familia",
    "agregar_familiar_label" to "Agregar familiar (ej. Hijo)",
    "btn_agregar" to "Agregar",
    "ice_nombre" to "Nombre completo",
    "ice_tipo_sangre" to "Tipo de sangre",
    "ice_alergias" to "Alergias (ej. Penicilina, ninguna)",
    "ice_padecimientos" to "Padecimientos / Medicación habitual",
    "ice_nss" to "NSS / CURP / Póliza",
    "ice_contacto_nombre" to "Nombre de contacto de emergencia",
    "ice_contacto_tel" to "Teléfono de emergencia",
    "btn_guardar_ficha" to "Guardar ficha",
    "ice_guardada_ok" to "✓ Ficha guardada en tu dispositivo sin conexión",
    "medicinas_card_titulo" to "Medicinas y Alarmas",
    "medicinas_card_sub" to "Gestiona horarios y recordatorios de tus medicinas",
    "mapa_offline_on" to "Mapa en modo sin conexión",
    "mapa_offline_off" to "Mapa en línea con caché local",
    "mapa_cache_mb" to "Calles guardadas en memoria: {0} MB",
    "mascotas_pregunta" to "¿Tienes animales o mascotas?",
    "mascotas_si_sub" to "Sí · Cartilla y recordatorios veterinarios activos",
    "mascotas_no_sub" to "No · Ocultar tarjetas de mascotas en Inicio",
    "cartilla_mascotas" to "Cartilla rápida de mascotas ({0})",
    "mascota_antirrabica" to "Antirrábica: {0}",
    "mascota_desparasit" to "Desparasit.: {0}",
    "mascota_sin_fechas" to "Sin fechas registradas aún",
    "btn_alarma_vet" to "Alarma Vet",
    "mascota_nombre_label" to "Nombre de tu mascota (ej. Max)",
    "mascota_vacuna_label" to "Última antirrábica",
    "mascota_desp_label" to "Desparasitación",
    "btn_agregar_mascota" to "Agregar mascota a cartilla",
    "esp_perro" to "Perro",
    "esp_gato" to "Gato",
    "esp_otro" to "Otro",
    "letra_grande_label" to "Modo lectura fácil (Letra grande)",
    "letra_grande_on" to "Activado · Textos ampliados en toda la app",
    "letra_grande_off" to "Aumenta el tamaño de letra para mejor lectura",
    "modo_oscuro_label" to "Modo oscuro activado",
    "modo_claro_label" to "Modo claro activado",
    "tema_sub" to "Cambia la apariencia visual de toda la app",
    "fuente_ota_titulo" to "Fuente de actualizaciones en línea",
    "fuente_ota_label" to "URL JSON de actualizaciones",
    "btn_url_oficial" to "URL oficial",
    "btn_guardar_url" to "Guardar URL",
    "perfil_personal" to "Personal",
    "perfil_mama" to "Mamá",
    "perfil_papa" to "Papá",

    // Enums
    "tipo_hosp_24h" to "Hospitales 24h",
    "tipo_imss" to "IMSS",
    "tipo_issste" to "ISSSTE / ISSTECH",
    "tipo_cruz_roja" to "Cruz Roja",
    "tipo_centro_salud" to "Centros Públicos",
    "tipo_privada" to "Clínicas Privadas",
    "tipo_farmacia" to "Farmacias y Consultorios",
    "tipo_vet" to "Salud Animal",
    "horario_24h" to "Abierto 24h",
    "horario_abierto" to "Abierto ahora",
    "horario_cerrado" to "Cerrado ahora",
    "horario_consultar" to "Ver horario",
    "vital_presion" to "Presión arterial",
    "vital_glucosa" to "Glucosa",
    "vital_temperatura" to "Temperatura",
    "sem_normal" to "Normal",
    "sem_precaucion" to "Precaución",
    "sem_urgencia" to "Acudir a urgencias",
    "rec_medicamento" to "Medicamento",
    "rec_cita" to "Cita médica",
    "rec_mascota" to "Mascota / Vet",

    // OTA, Notificaciones, Compartir y Widget
    "ota_idle" to "Toca \"Buscar actualizaciones\" para comprobar mejoras y nuevos centros en línea.",
    "ota_url_saved" to "Fuente en línea guardada.",
    "ota_checking" to "Conectando al servidor de actualizaciones...",
    "ota_empty_resp" to "El servidor respondió vacío; aún no hay un manifiesto publicado.",
    "ota_upd_both" to "Catálogo actualizado en línea (Rev. {0}) y nueva versión APK {1} lista para descargar.",
    "ota_upd_cat" to "¡Catálogo actualizado en línea a Rev. {0} sin reinstalar el APK!",
    "ota_upd_apk" to "Nueva versión {0} disponible para descarga directa.",
    "ota_up_to_date" to "Tu aplicación y tu catálogo (v{0} · Rev. {1}) están al día.",
    "ota_err_conn" to "Sin conexión o respuesta inválida al buscar actualizaciones.",
    "ota_downloading" to "Descargando Salud Tapachula v{0}...",
    "ota_download_done" to "Descarga completa. Abriendo instalador de Android...",
    "ota_download_fail" to "La descarga del paquete falló.",
    "ota_perm_install" to "Habilita \"Permitir desde esta fuente\" y vuelve a tocar Instalar.",
    "notif_channel_name" to "Alarmas de Medicamentos y Citas",
    "notif_channel_desc" to "Recordatorios programados de toma de medicinas y consultas médicas",
    "notif_title_cita" to "Cita ({0}): {1}",
    "notif_title_mascota" to "Mascota: {0}",
    "notif_title_med" to "Hora de medicina ({0}): {1}",
    "notif_restock" to "⚠️ Resurtir pronto (quedan {0})",
    "notif_action_taken" to "✓ Ya la tomé",
    "notif_action_snooze" to "Posponer 10 min",
    "share_sos_header" to "🆘 *ALERTA SOS DE EMERGENCIA — Salud Tapachula*",
    "share_sos_need_help" to "Necesito ayuda médica urgente.",
    "share_sos_gps" to "📍 Mi ubicación GPS actual: {0}",
    "share_sos_no_gps" to "📍 Ubicación GPS no disponible en este instante (permiso/señal).",
    "share_sos_ice_header" to "🪪 *Datos Médicos (ICE):*",
    "share_sos_chooser" to "Enviar Alerta SOS (y después llamar al 911)",
    "share_ice_header" to "🆘 *FICHA MÉDICA DE EMERGENCIA (ICE — {0})*",
    "share_ice_chooser" to "Compartir Ficha Médica ICE",
    "share_patient" to "Paciente: {0}",
    "share_blood" to "Tipo de sangre: {0}",
    "share_allergies" to "Alergias: {0}",
    "share_conditions" to "Padecimientos / Medicación: {0}",
    "share_nss" to "NSS / CURP: {0}",
    "share_contact" to "Contacto de emergencia: {0}",
    "share_center_cat" to "Categoría: {0}",
    "share_center_addr" to "Dirección: {0}",
    "share_center_phone" to "Teléfono: {0}",
    "share_center_sched" to "Horario: {0}",
    "share_center_gps" to "Ubicación GPS: {0}",
    "share_center_chooser" to "Compartir unidad médica",
    "share_report_header" to "📋 Reporte de actualización — Salud Tapachula",
    "share_report_unit" to "Unidad: {0} (ID: {1})",
    "share_report_reason" to "Motivo: {0}",
    "share_report_detail" to "Detalle sugerido: {0}",
    "share_report_phone" to "Teléfono registrado actual: {0}",
    "share_report_no_phone" to "Sin teléfono",
    "share_report_chooser" to "Enviar reporte de cambio",
    "share_log_header" to "📋 *Bitácora de Tomas y Recordatorios — Salud Tapachula*",
    "share_log_empty" to "Sin registros de tomas aún.",
    "share_log_chooser" to "Compartir bitácora médica",
    "share_vitals_header" to "📊 *Registro de Signos Vitales — Salud Tapachula*",
    "share_vitals_empty" to "Sin lecturas registradas.",
    "share_vitals_chooser" to "Compartir signos vitales",
    "widget_next" to "Próxima: {0}",
    "widget_no_alarms" to "Sin alarmas activas",
    "widget_tap_config" to "Toca para programar tus medicinas o citas",
    "widget_btn_taken" to "✓ Tomada"
)

val StringsEs = AppStrings(
    languageCode = "es",
    languageNativeName = "Español",
    isRtl = false,
    translations = emptyMap()
)

val LocalAppStrings = staticCompositionLocalOf { StringsEs }
