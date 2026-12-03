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
        TipoCentro.LABORATORIO -> get("tipo_lab")
        TipoCentro.DENTAL -> get("tipo_dental")
        TipoCentro.ESPECIALIDADES -> get("tipo_especialidades")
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
        const val PACK_SCHEMA_VERSION = 2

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
            com.tapachula.salud.util.OrientadorSintomasEngine.recopilarTextosTraducibles().forEach {
                addCatalog(it)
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
    "tipo_lab" to "Laboratorios y Estudios",
    "tipo_dental" to "Clínicas Dentales",
    "tipo_especialidades" to "Especialistas",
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
    "widget_btn_taken" to "✓ Tomada",

    // v1.7.0 — Accesos rápidos, Filtro Abierto Ahora y Detección de Idioma
    "filter_abierto_ahora" to "Abierto ahora",
    "lang_detected_phone" to "Idioma de tu teléfono",
    "tile_cartilla" to "Cartilla Digital",
    "metric_cartilla_ocr" to "Fotos + OCR Vacunas",
    "tile_smartwatch" to "Smartwatch",
    "metric_health_connect" to "Health Connect",
    "tile_triaje" to "Triaje Rápido",
    "metric_triaje_offline" to "Guía síntomas",
    "tile_ice_qr" to "Ficha ICE QR",
    "metric_ice_qr" to "Modo emergencia",
    "btn_guardar" to "Guardar",

    // v1.7.0 — Google Health Connect y Smartwatches
    "hc_screen_title" to "Smartwatch y Health Connect",
    "hc_screen_sub" to "Conecta tu reloj o Google Health a tu ficha médica",
    "hc_hero_title" to "Sincronización con Salud Android",
    "hc_hero_sub" to "Lee ritmo cardíaco, oxígeno SpO2, presión, glucosa, temperatura, pasos y peso desde tu smartwatch vía Health Connect.",
    "hc_btn_connect" to "Conectar Health Connect",
    "hc_btn_sync_now" to "Sincronizar ahora",
    "hc_btn_install" to "Instalar / Actualizar Health Connect",
    "hc_not_supported" to "Health Connect requiere Android 9+ o la app oficial de Google Health Connect.",
    "hc_sync_ok" to "✓ Datos sincronizados correctamente desde tu smartwatch / Health Connect.",
    "hc_sync_empty" to "Conectado, pero no se encontraron lecturas recientes en los últimos 7 días.",
    "hc_sync_err" to "No se pudo sincronizar. Revisa los permisos dentro de Health Connect.",
    "hc_metrics_title" to "Últimos datos biométricos",
    "hc_last_sync" to "Fuente: {0} · {1}",
    "hc_no_sync_yet" to "Aún sin sincronizar con smartwatch",
    "hc_hr_label" to "Ritmo cardíaco",
    "hc_hr_short" to "FC",
    "hc_bp_short" to "PA",
    "hc_spo2_label" to "Oxígeno SpO2",
    "hc_steps_today" to "Pasos hoy",
    "hc_weight" to "Peso",
    "hc_height" to "Estatura",
    "hc_btn_import" to "Importar a Vitales",
    "hc_btn_export" to "Subir a Health",
    "hc_imported_ok" to "✓ Se importaron {0} lecturas a tu historial de Signos Vitales.",
    "hc_import_none" to "No hay lecturas de presión, glucosa o temperatura nuevas para importar.",
    "hc_exported_ok" to "✓ Se exportaron {0} lecturas a Google Health Connect.",
    "hc_export_none" to "No hay lecturas manuales nuevas para exportar (o falta permiso de escritura).",
    "hc_btn_view_ice_qr" to "Ver en Ficha Médica ICE + QR",
    "hc_compat_title" to "Relojes y apps compatibles (vía Health Connect)",
    "hc_compat_steps" to "Cómo conectarlo: 1) En la app de tu reloj (Samsung Health, Mi Fitness, Zepp, Fitbit, Garmin o Google Fit), activa la sincronización con Health Connect. 2) Toca 'Conectar Health Connect' arriba y concede lectura.",
    "hc_privacy_note" to "🔒 Tus datos biométricos solo se guardan en tu teléfono y nunca se envían a servidores externos.",

    // v1.7.0 — Cartilla Nacional de Salud Digital + Escáner OCR
    "cartilla_screen_title" to "Cartilla de Salud Digital",
    "cartilla_screen_sub" to "Escanea primera hoja y vacunas con OCR",
    "cartilla_tab_portada" to "Primera Hoja",
    "cartilla_tab_vacunas" to "Vacunas ({0})",
    "cartilla_ocr_scanning" to "Leyendo texto de tu cartilla con OCR sin conexión...",
    "cartilla_ocr_cover_ok" to "✓ Foto guardada y {0} datos detectados automáticamente. Revisa y guarda.",
    "cartilla_ocr_cover_saved_only" to "Foto guardada. Puedes completar o corregir los campos manualmente abajo.",
    "cartilla_ocr_vac_ok" to "✓ Hoja guardada y {0} vacunas digitalizadas automáticamente.",
    "cartilla_ocr_vac_saved_only" to "Foto de hoja de vacunas guardada. Si el texto está escrito a mano, agrega tus vacunas con el botón '+'.",
    "cartilla_scan_cover_title" to "Digitalizar Primera Hoja",
    "cartilla_scan_cover_sub" to "Toma foto a la hoja con tu CURP, NSS, nombre y clínica para llenar tu cartilla automáticamente.",
    "cartilla_scan_vac_title" to "Digitalizar Hoja de Vacunas",
    "cartilla_scan_vac_sub" to "Toma foto a tu esquema de vacunación para detectar vacunas, dosis y fechas automáticamente.",
    "cartilla_btn_camera" to "Tomar foto",
    "cartilla_btn_gallery" to "Galería",
    "cartilla_cover_photo_ready" to "Foto de Primera Hoja adjunta",
    "cartilla_tap_zoom" to "Toca para ver la imagen en pantalla completa",
    "cartilla_tipo_label" to "Tipo de Cartilla",
    "cartilla_tipo_ninos" to "Niños (0-9)",
    "cartilla_tipo_adol" to "Adolesc. (10-19)",
    "cartilla_tipo_mujer" to "Mujer (20-59)",
    "cartilla_tipo_hombre" to "Hombre (20-59)",
    "cartilla_tipo_mayor" to "Adulto Mayor (60+)",
    "cartilla_nss_label" to "NSS / Afiliación",
    "cartilla_unidad_label" to "Unidad Médica / Clínica",
    "cartilla_consultorio_label" to "Consultorio",
    "cartilla_dob_label" to "Fecha de nacimiento",
    "cartilla_address_label" to "Domicilio",
    "cartilla_btn_save" to "Guardar Cartilla Digital",
    "cartilla_saved_ok" to "✓ Cartilla digital guardada en tu teléfono.",
    "cartilla_btn_sync_ice" to "Copiar datos a mi Ficha ICE",
    "cartilla_synced_ice_ok" to "✓ Nombre, sangre y CURP/NSS sincronizados con tu Ficha ICE.",
    "cartilla_vac_photos_title" to "Fotos de hojas de vacunación ({0})",
    "cartilla_btn_add_vac" to "Agregar vacuna manualmente",
    "cartilla_edit_vac_title" to "Editar vacuna",
    "cartilla_vac_empty" to "Aún no tienes vacunas digitalizadas. Toma una foto a tu cartilla o toca 'Agregar vacuna manualmente'.",
    "cartilla_vac_name" to "Nombre de la vacuna",
    "cartilla_vac_dose" to "Dosis (ej. 1ª dosis, Refuerzo, Anual)",
    "cartilla_vac_date" to "Fecha de aplicación (ej. 15/10/2025)",
    "cartilla_vac_lot" to "Lote",
    "cartilla_share_header" to "📘 *CARTILLA NACIONAL DE SALUD DIGITAL ({0})*",
    "cartilla_share_chooser" to "Compartir Cartilla Digital",

    // v1.7.0 — Pantalla ICE de Emergencia + Código QR
    "ice_qr_screen_title" to "Ficha Médica ICE + QR",
    "ice_qr_screen_sub" to "Lectura instantánea para paramédicos y urgencias",
    "ice_qr_emergency_banner" to "🆘 EMERGENCIA MÉDICA · ICE",
    "ice_qr_allergies_label" to "Alergias",
    "ice_qr_conditions_label" to "Padecimientos / Medicación",
    "ice_qr_call_contact" to "Llamar contacto",
    "ice_qr_watch_header" to "Última lectura Smartwatch / Health Connect",
    "ice_qr_scan_title" to "Código QR Médico (Sin Internet)",
    "ice_qr_scan_sub" to "Cualquier paramédico o familiar puede escanear este QR con la cámara para leer tu sangre, alergias, CURP y contacto.",
    "ice_qr_edit_btn" to "Editar Ficha ICE en Perfil",

    // v1.7.0 — Triaje Rápido de Síntomas (Offline)
    "triaje_screen_title" to "Triaje Rápido de Síntomas",
    "triaje_screen_sub" to "Orientador offline para Tapachula y Soconusco",
    "triaje_hero_title" to "¿Qué síntomas presentas?",
    "triaje_disclaimer" to "Guía informativa rápida; no sustituye valoración médica. Ante peligro vital llama de inmediato al 911.",
    "triaje_lvl_red" to "🔴 URGENCIA VITAL · 911 / HOSPITAL 24H",
    "triaje_lvl_amber" to "🟠 VALORACIÓN MÉDICA HOY",
    "triaje_lvl_green" to "🟢 CONSULTA GENERAL / CUIDADO EN CASA",
    "triaje_btn_centers" to "Ver centros cercanos",
    "triaje_c1_title" to "Dolor de pecho, falta de aire o desmayo",
    "triaje_c1_sym" to "Opresión en pecho o brazo izquierdo, dificultad brusca para respirar, labios morados, debilidad en un lado de la cara o habla confusa.",
    "triaje_c1_act" to "Llama inmediatamente al 911 o acude a Urgencias 24h del Hospital General de Tapachula / HGZ 1 IMSS. No conduzcas tú mismo.",
    "triaje_c1_flag" to "Cada minuto cuenta ante posible infarto o evento vascular cerebral.",
    "triaje_c2_title" to "Fiebre alta y sospecha de Dengue",
    "triaje_c2_sym" to "Fiebre >38.5 °C, dolor detrás de los ojos, dolor muscular y articular intenso, salpullido o náuseas.",
    "triaje_c2_act" to "Acude hoy mismo a tu Centro de Salud Urbano o clínica para valoración y biometría hemática. Hidrátate bien y NO tomes aspirina, ibuprofeno ni naproxeno.",
    "triaje_c2_flag" to "Urgencias inmediatas si hay dolor abdominal fuerte, vómito persistente, sangrado de encías/nariz o somnolencia extrema.",
    "triaje_c3_title" to "Signos de alarma en el embarazo",
    "triaje_c3_sym" to "Dolor de cabeza intenso, ver lucecitas o zumbido de oídos, hinchazón súbita de cara/manos, sangrado o salida de líquido.",
    "triaje_c3_act" to "Acude de INMEDIATO a Urgencias Obstétricas del Hospital General de Tapachula (o Ciudad Salud si cuentas con referencia).",
    "triaje_c3_flag" to "La preeclampsia y urgencias obstétricas requieren atención hospitalaria urgente 24/7.",
    "triaje_c4_title" to "Picadura de alacrán, serpiente o herida profunda",
    "triaje_c4_sym" to "Dolor local intenso, hormigueo en lengua/garganta, dificultad para tragar, salivación excesiva o sangrado abundante.",
    "triaje_c4_act" to "Mantén reposo, lava suavemente con agua y jabón, aplica frío local y traslada al Hospital General o Centro de Salud para valoración de faboterápico.",
    "triaje_c4_flag" to "NO hagas cortes, NO succiones el veneno ni uses torniquetes o remedios caseros.",
    "triaje_c5_title" to "Golpe de calor o deshidratación severa",
    "triaje_c5_sym" to "Sed intensa, boca seca, mareos, piel muy caliente y enrojecida, debilidad o diarrea frecuente.",
    "triaje_c5_act" to "Pasa a un lugar fresco con sombra, toma Vida Suero Oral a sorbos pequeños y acude a Centro de Salud si no tolera líquidos.",
    "triaje_c5_flag" to "Llama al 911 si hay confusión, ausencia de sudor con piel ardiente o desmayo.",
    "triaje_c6_title" to "Presión arterial o glucosa muy alteradas",
    "triaje_c6_sym" to "Presión ≥180/120 mmHg, glucosa >300 mg/dL o <70 mg/dL con sudor frío, temblor o confusión.",
    "triaje_c6_act" to "Si hay hipoglucemia (<70 mg/dL) y está consciente, ofrece jugo o agua azucarada y revalora en 15 min. Si la presión o glucosa sigue en nivel rojo, acude a Urgencias.",
    "triaje_c6_flag" to "No suspendas ni dupliques tus dosis habituales sin indicación médica.",
    "triaje_c7_title" to "Malestar leve (resfriado, tos leve o control)",
    "triaje_c7_sym" to "Congestión nasal, dolor de garganta leve sin fiebre alta, revisión general o resurtido de receta.",
    "triaje_c7_act" to "Agenda consulta en tu Centro de Salud Urbano, UMF 11 IMSS, ISSSTE, ISSTECH o consultorio de farmacia cercana.",
    "triaje_c7_flag" to "Acude antes si la fiebre dura más de 48h o empeora la dificultad para respirar.",

    // v1.7.0 — Gráfica de Signos Vitales y Respaldo JSON
    "vitals_chart_title" to "Tendencia de Signos Vitales",
    "vitals_chart_need_more" to "Registra al menos 2 lecturas de este signo vital para ver la gráfica de tendencia.",
    "backup_card_title" to "Respaldo y Restauración Local (JSON)",
    "backup_card_sub" to "Exporta o restaura tu Ficha ICE, Cartilla Digital, vacunas, medicinas, alarmas, vitales y favoritos en un archivo.",
    "backup_btn_export" to "Exportar JSON",
    "backup_btn_import" to "Restaurar JSON",
    "backup_export_ok" to "✓ Respaldo guardado correctamente en tu teléfono.",
    "backup_import_ok" to "✓ Respaldo restaurado con éxito. Todos tus datos fueron recuperados.",
    "backup_err" to "No se pudo leer o guardar el archivo de respaldo. Verifica que sea un JSON válido de Salud Tapachula.",

    // v1.8.0 — Navegación intuitiva (5 pestañas), Mi Salud Hub e Inicio guiado
    "tab_mi_salud" to "Mi Salud",
    "home_greeting_question" to "¿Qué necesitas hoy?",
    "home_quick_search_hint" to "Buscar clínica, farmacia, dengue, pediatra...",
    "home_chip_open_now" to "Abiertos ahora",
    "home_chip_feel_sick" to "Me siento mal",
    "home_chip_vaccines" to "Mis vacunas",
    "home_btn_sos_short" to "Alerta SOS",
    "home_guide_title" to "Guía rápida en 3 pasos",
    "home_guide_dismiss" to "¡Entendido!",
    "home_guide_body" to "1) Usa el buscador o 'Abiertos ahora' para encontrar clínicas cercanas.\n2) Abre 'Mi Salud' abajo para tu Cartilla Digital OCR, medicinas, smartwatch y QR de emergencia.\n3) Toca la bandera arriba para cambiar de idioma cuando quieras.",
    "home_sec_care" to "¿Necesitas atención hoy?",
    "home_card_triage_title" to "¿Me siento mal? Triaje rápido",
    "home_card_triage_sub" to "Te orienta en segundos si ir a Urgencias, Centro de Salud o casa",
    "home_card_centers_title" to "Clínicas, Hospitales y Farmacias",
    "home_card_centers_sub" to "{0} unidades en Tapachula con filtro 'Abierto ahora'",
    "home_sec_personal" to "Tu expediente personal",
    "home_see_all" to "Ver todo",
    "home_cartilla_saved_sub" to "✓ {0} vacunas registradas en tu cartilla digital",
    "misalud_title" to "Mi Salud y Expediente",
    "misalud_sub" to "Todo tu historial médico, vacunas, alarmas y smartwatch en un solo lugar",
    "misalud_ice_card_title" to "Ficha de Emergencia ({0})",
    "misalud_ice_incomplete" to "Guarda tu sangre, alergias y contacto para emergencias",
    "misalud_btn_show_qr" to "Ver QR ICE",
    "misalud_btn_edit" to "Editar",
    "misalud_med_vitals_summary" to "{0} alarmas activas · {1} signos vitales registrados",
    "misalud_citas_sub" to "Portales oficiales IMSS, IMSS-Bienestar, ISSSTE e ISSTECH",
    "misalud_settings_title" to "Ajustes, Idioma y Respaldo",
    "misalud_settings_sub" to "Idiomas, tema oscuro, letra grande, respaldo JSON y actualizaciones",
    "perfil_sec_general" to "Idioma y Actualizaciones",
    "perfil_sec_health" to "Expediente Médico y Dispositivos",
    "perfil_sec_backup" to "Respaldo y Datos Locales",

    // v1.8.1 — Búsqueda en vivo por síntomas
    "search_btn_go" to "Buscar",
    "search_symptom_banner_title" to "Síntoma detectado · Abrir Triaje Rápido",
    "search_symptom_banner_sub" to "Toca aquí para orientación inmediata según la urgencia",
    "search_live_found_count" to "Centros recomendados ({0})",
    "search_live_see_all" to "Ver los {0} resultados en Centros",
    "search_live_empty" to "No hubo coincidencia exacta; intenta con el síntoma (ej. fiebre, tos, dolor de cabeza, farmacia).",

    // v1.9.0 — Orientador Médico Previo (Qué podría ser + Qué hacer antes de ir a clínica/hospital)
    "orient_possible_causes" to "¿Qué podría ser? (Orientativo)",
    "orient_what_to_do" to "Qué hacer ANTES de ir a la clínica u hospital",
    "orient_avoid" to "Qué evitar / NO hacer",
    "orient_red_flags" to "Acude de inmediato a Urgencias / 911 si:",
    "orient_disclaimer" to "Guía informativa rápida; no sustituye diagnóstico ni valoración médica profesional.",
    "orient_see_more_guides" to "Ver más síntomas (Triaje)",
    "orient_search_hint" to "Escribe tu síntoma (ej. fiebre, dolor de cabeza, tos, diarrea, alacrán)...",

    // v2.1.0 — Búsqueda en línea de síntomas (Wi-Fi / Datos) y mejoras de búsqueda
    "orient_online_badge" to "En línea · {0}",
    "orient_online_searching" to "Buscando orientación médica en línea...",
    "orient_online_btn" to "Buscar orientación en línea (Wi-Fi / Datos)",
    "orient_online_offline" to "Sin Wi-Fi ni datos: usando guías médicas offline.",
    "orient_online_not_found" to "No se encontró información médica adicional en línea para esa búsqueda.",
    "orient_read_full_article" to "Leer artículo completo en {0}",

    // v2.2.0 — WhatsApp directo, chips rápidos, historial reciente, nota médica y reporte web
    "btn_whatsapp" to "WhatsApp",
    "whatsapp_prefill" to "Hola, encontré a {0} en la app Salud Tapachula y me gustaría pedir información o agendar consulta.",
    "home_chip_studies" to "Estudios / Rayos X",
    "home_chip_pharmacies" to "Farmacias",
    "search_recent_title" to "Búsquedas recientes",
    "search_recent_clear" to "Limpiar",
    "orient_btn_doctor_note" to "Nota para el médico",
    "orient_btn_view_labs" to "Ver solo Laboratorios y Rayos X",
    "doctor_note_title" to "Nota rápida para consulta",
    "doctor_note_share_header" to "Resumen de Síntomas — Salud Tapachula",
    "doctor_note_symptom_label" to "Motivo / Síntoma",
    "doctor_note_duration" to "¿Desde cuándo?",
    "doctor_note_intensity" to "Intensidad",
    "doctor_note_extra" to "Notas / medicamentos tomados",
    "doctor_note_vitals_header" to "Últimos signos vitales registrados",
    "doctor_note_send" to "Compartir con médico",
    "doctor_note_dur_today" to "Hoy",
    "doctor_note_dur_2d" to "1–2 días",
    "doctor_note_dur_3d" to "3+ días",
    "doctor_note_dur_week" to "1 semana+",
    "doctor_note_int_mild" to "Leve",
    "doctor_note_int_mod" to "Moderado",
    "doctor_note_int_high" to "Fuerte",
    "reportar_web_btn" to "Enviar en sevillalabs.org",
    "reportar_share_btn" to "Compartir texto",

    // v2.3.0 — Sismos SSN/USGS/Guatemala, Clima de Salud, Urgencias 24h, Agenda de Citas, PDF Clínico y Mochila
    "sismos_tile_short" to "Sismos SSN",
    "sismos_screen_title" to "Monitor de Sismos",
    "sismos_screen_sub" to "Reportes oficiales SSN México, USGS y Red Guatemala / Centroamérica",
    "sismos_home_banner_title" to "Monitor de Sismos · SSN / Frontera Sur",
    "sismos_home_banner_sub" to "Consulta magnitud, epicentro en mapa y activa avisos tras un temblor",
    "sismos_btn_refresh" to "Actualizar sismos",
    "sismos_btn_im_ok" to "Estoy bien (WhatsApp)",
    "sismos_im_ok_header" to "✅ *Estoy bien — Aviso tras sismo (Salud Tapachula)*",
    "sismos_im_ok_body" to "Acaba de registrarse un sismo y te confirmo que me encuentro bien.",
    "sismos_btn_insivumeh" to "Mapa INSIVUMEH GT",
    "sismos_disclaimer_post" to "Aviso informativo post-sismo (se publica minutos después del temblor; no es alerta sísmica temprana).",
    "sismos_notif_channel_name" to "Avisos de Sismos Oficiales (SSN)",
    "sismos_notif_channel_desc" to "Notificaciones post-sismo con magnitud, epicentro y distancia a Tapachula",
    "sismos_notif_title" to "🌎 Sismo M {0} · {1}",
    "sismos_notif_body" to "A {0} de Tapachula · Profundidad {1} · {2} · Fuente: {3}",
    "sismos_cfg_title" to "Notificaciones de sismos",
    "sismos_cfg_summary_on" to "Activas · M ≥ {0} · Radio: {1}",
    "sismos_cfg_summary_off" to "Desactivadas (solo consulta manual)",
    "sismos_cfg_enable" to "Activar avisos automáticos",
    "sismos_cfg_min_mag" to "Magnitud mínima para avisar",
    "sismos_cfg_radius" to "Distancia máxima desde Tapachula",
    "sismos_cfg_all_mx" to "Todo México",
    "sismos_cfg_quiet" to "Silencio nocturno (23:00 – 06:00)",
    "sismos_cfg_quiet_sub" to "Sismos fuertes (M ≥ 5.5) siempre avisan",
    "sismos_filter_near" to "Cerca (<250 km)",
    "sismos_filter_gt" to "Guatemala",
    "sismos_card_meta" to "A {0} de Tapachula · Prof. {1} · {2}",
    "sismos_btn_map" to "Ver epicentro",
    "sismos_btn_official" to "Ficha oficial",
    "sismos_share_header" to "Reporte Oficial de Sismo — Salud Tapachula",
    "sismos_empty" to "No hay sismos que coincidan con este filtro por el momento.",
    "sismos_err_conn" to "No se pudo conectar con los servicios sísmicos. Revisa tu conexión e intenta de nuevo.",
    "sismos_guide_title" to "Guía rápida: Qué hacer en un sismo",
    "sismos_guide_during" to "Durante el sismo",
    "sismos_guide_during_body" to "1. Conserva la calma, agáchate, cúbrete y sujétate junto a muros de carga.\n2. Aléjate de ventanas, espejos, anaqueles y cables.\n3. NO corras ni uses elevadores.",
    "sismos_guide_after" to "Después del sismo",
    "sismos_guide_after_body" to "1. Revisa posibles fugas de gas, olor a quemado o grietas graves.\n2. Usa WhatsApp o SMS ('Estoy bien') para no saturar líneas telefónicas.\n3. Mantente atento a réplicas y reportes oficiales.",

    "clima_strip_title" to "Tapachula {0} · Sensación {1} · UV {2} · Humedad {3}%",
    "clima_aviso_calor" to "Alerta de calor: hidrátate con agua o Vida Suero Oral y evita el sol de 11:00 a 16:00.",
    "clima_aviso_uv" to "Radiación UV alta: usa protector solar, gorra o sombrilla si sales.",
    "clima_aviso_lluvia" to "Lluvias en la zona: revisa patios y voltea recipientes para evitar criaderos de dengue.",
    "clima_aviso_normal" to "Condiciones estables hoy en Tapachula. Toca para ver guías de prevención.",

    "nearest_er_title" to "Urgencias 24h más cercanas ahora",
    "nearest_pharmacy_label" to "Farmacia más cercana",

    "mochila_title_short" to "Mochila SOS",
    "mochila_screen_title" to "Mochila de Emergencia",
    "mochila_screen_sub" to "Lista interactiva offline para sismos y huracanes en Tapachula",
    "mochila_progress" to "{0} de {1} artículos listos",
    "mochila_meds_title" to "No olvides empacar tus medicinas activas",
    "mochila_meds_sub" to "Detectadas automáticamente desde tus alarmas familiares:",
    "mochila_item_1" to "Agua embotellada (mínimo 2 litros por persona)",
    "mochila_item_2" to "Alimentos no perecederos y abrelatas",
    "mochila_item_3" to "Botiquín básico (gasas, alcohol, curitas, Vida Suero Oral)",
    "mochila_item_4" to "Linterna con pilas de repuesto",
    "mochila_item_5" to "Radio portátil de pilas",
    "mochila_item_6" to "Silbato para pedir auxilio",
    "mochila_item_7" to "Copias de INE, CURP, Cartilla de Salud y pólizas en bolsa sellada",
    "mochila_item_8" to "Batería externa (power bank) y cable de carga",
    "mochila_item_9" to "Dinero en efectivo en billetes pequeños",
    "mochila_item_10" to "Cambio de ropa ligera, impermeable o manta",
    "mochila_item_11" to "Gel antibacterial, cubrebocas, papel higiénico y toallitas",
    "mochila_item_12" to "Copia de llaves de casa y vehículo",

    "citas_agenda_title" to "Mis Citas Agendadas",
    "citas_agenda_sub" to "Guarda tu cita y recibe recordatorio automático 24 h y 2 h antes",
    "citas_agenda_btn_add" to "Agregar",
    "citas_agenda_empty" to "Aún no guardas ninguna cita médica. Toca 'Agregar' después de agendar en tu clínica.",
    "citas_agenda_badge" to "{0} agendadas",
    "citas_dlg_title" to "Guardar cita médica",
    "citas_dlg_clinic" to "Hospital o clínica",
    "citas_dlg_specialty" to "Especialidad o motivo",
    "citas_dlg_room" to "Consultorio / Piso (opcional)",
    "citas_dlg_notes" to "Notas (ej. llevar ayuno 8h, estudios)",
    "citas_dlg_rem_24h" to "Avisar 24 h antes",
    "citas_dlg_rem_2h" to "Avisar 2 h antes",
    "citas_notif_channel_name" to "Recordatorios de Citas Médicas",
    "citas_notif_channel_desc" to "Avisos 24 horas y 2 horas antes de tu consulta médica",
    "citas_notif_title" to "📅 Cita en {0} h: {1}",

    "pdf_card_title" to "Exportar Resumen Clínico (PDF)",
    "pdf_card_sub" to "Genera un PDF de 1 página con tu ICE, medicinas, vitales y vacunas para llevar a consulta",
    "pdf_header_title" to "Resumen Clínico Personal — Salud Tapachula",
    "pdf_sec_patient" to "Datos del Paciente y Emergencia (ICE)",
    "pdf_sec_meds" to "Medicamentos Activos",
    "pdf_sec_vitals" to "Últimos Signos Vitales",
    "pdf_sec_vaccines" to "Vacunas Registradas (Cartilla Digital)",
    "pdf_sec_citas" to "Próximas Citas Médicas",
    "pdf_none_recorded" to "Sin registros capturados.",
    "pdf_share_chooser" to "Compartir o imprimir Resumen Clínico (PDF)"
)

val StringsEs = AppStrings(
    languageCode = "es",
    languageNativeName = "Español",
    isRtl = false,
    translations = emptyMap()
)

val LocalAppStrings = staticCompositionLocalOf { StringsEs }
