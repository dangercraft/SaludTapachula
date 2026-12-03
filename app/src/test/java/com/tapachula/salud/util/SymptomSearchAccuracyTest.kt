package com.tapachula.salud.util

import com.tapachula.salud.data.repository.SaludTapachulaRepository
import com.tapachula.salud.domain.model.TipoCentro
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas unitarias de precisión para el buscador de síntomas offline y filtros online.
 * Garantiza cero falsos positivos por colisión de subcadenas ("siento"->"sien", "piel"->"pie",
 * "diente"->"ent", "catarata"->"cat", "fractura"->"ct", "flujo"->"flu", "labios"->"lab", etc.).
 */
class SymptomSearchAccuracyTest {

    private val repo = SaludTapachulaRepository()
    private val centros = repo.obtenerCentrosDeSalud()

    @Test
    fun genericPhraseMeSientoMalDoesNotMatchMigraineOrOtorrino() {
        val guias = OrientadorSintomasEngine.buscarGuiasPorTexto("me siento mal")
        assertTrue("Expected empty guides for 'me siento mal', got: ${guias.map { it.id }}", guias.isEmpty())
    }

    @Test
    fun granosEnLaPielMatchesSkinNotBackPain() {
        val guias = OrientadorSintomasEngine.buscarGuiasPorTexto("granos en la piel")
        assertTrue(guias.isNotEmpty())
        assertEquals("alergia_piel", guias.first().id)
        assertFalse(guias.any { it.id == "dolor_espalda_muscular" })
    }

    @Test
    fun flujoVaginalMatchesGynecologyNotFlu() {
        val guias = OrientadorSintomasEngine.buscarGuiasPorTexto("flujo vaginal")
        assertTrue(guias.isNotEmpty())
        assertEquals("salud_femenina_colicos", guias.first().id)
        assertFalse(guias.any { it.id == "tos_gripe_garganta" })
    }

    @Test
    fun dolorDeDienteRanksDentalNotOtorrino() {
        val norm = CentroActionsHelper.normalizarTexto("dolor de diente")
        val top = centros
            .map { it to CentroActionsHelper.puntajeCoincidenciaCentro(it, norm) }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .take(5)
        assertTrue(top.isNotEmpty())
        assertEquals(TipoCentro.DENTAL, top.first().first.tipo)
    }

    @Test
    fun cataratasAndCatarroNeverReturnVeterinarias() {
        for (q in listOf("cataratas", "catarro", "falta de apetito")) {
            val norm = CentroActionsHelper.normalizarTexto(q)
            val top = centros
                .map { it to CentroActionsHelper.puntajeCoincidenciaCentro(it, norm) }
                .filter { it.second > 0 }
                .sortedByDescending { it.second }
                .take(5)
            assertFalse(
                "Query '$q' should NOT match veterinarias, got: ${top.map { it.first.nombre }}",
                top.any { it.first.tipo == TipoCentro.VETERINARIA }
            )
        }
    }

    @Test
    fun fracturaDoesNotMatchLaboratoryViaCtSubstring() {
        val guias = OrientadorSintomasEngine.buscarGuiasPorTexto("fractura de brazo")
        assertTrue(guias.isNotEmpty())
        assertEquals("herida_quemadura_golpe", guias.first().id)
        assertFalse(guias.any { it.id == "estudios_rayos_x" })
    }

    @Test
    fun labiosHinchadosDoesNotMatchLaboratoryViaLabSubstring() {
        val guias = OrientadorSintomasEngine.buscarGuiasPorTexto("labios hinchados")
        assertFalse(guias.any { it.id == "estudios_rayos_x" })
    }

    @Test
    fun piojosDoesNotMatchOphthalmologyViaOjoSubstring() {
        val guias = OrientadorSintomasEngine.buscarGuiasPorTexto("piojos")
        assertFalse(guias.any { it.id == "ojos_conjuntivitis" })
    }

    @Test
    fun bultosEnElCuelloDoesNotMatchTosViaSubstring() {
        val guias = OrientadorSintomasEngine.buscarGuiasPorTexto("bultos en el cuello")
        assertFalse(guias.any { it.id == "tos_gripe_garganta" })
    }

    @Test
    fun rayosXStillMatchesStudiesAndRanksLaboratoriosFirst() {
        for (q in listOf("rayos x", "rx", "ultrasonido")) {
            val guias = OrientadorSintomasEngine.buscarGuiasPorTexto(q)
            assertTrue("Expected guide for '$q'", guias.isNotEmpty())
            assertEquals("estudios_rayos_x", guias.first().id)

            val norm = CentroActionsHelper.normalizarTexto(q)
            val top = centros
                .map { it to CentroActionsHelper.puntajeCoincidenciaCentro(it, norm) }
                .filter { it.second > 0 }
                .sortedByDescending { it.second }
            assertEquals(TipoCentro.LABORATORIO, top.first().first.tipo)
        }
    }

    @Test
    fun exactShortWordsStillMatchProperly() {
        assertEquals("tos_gripe_garganta", OrientadorSintomasEngine.buscarGuiasPorTexto("tengo tos").first().id)
        assertEquals("dolor_espalda_muscular", OrientadorSintomasEngine.buscarGuiasPorTexto("me duele el pie").first().id)
        assertEquals("alacran_picadura", OrientadorSintomasEngine.buscarGuiasPorTexto("picadura de alacran").first().id)
        assertEquals("fiebre_dengue", OrientadorSintomasEngine.buscarGuiasPorTexto("sospecha de dengue").first().id)
    }

    @Test
    fun onlineSearcherFiltersOutClinicNamesAndNonMedicalWikipediaArticles() {
        assertFalse(OnlineSintomasSearcher.esConsultaValidaParaBusquedaOnline("IMSS"))
        assertFalse(OnlineSintomasSearcher.esConsultaValidaParaBusquedaOnline("hospital"))
        assertFalse(OnlineSintomasSearcher.esConsultaValidaParaBusquedaOnline("hola"))
        assertTrue(OnlineSintomasSearcher.esConsultaValidaParaBusquedaOnline("diverticulitis"))
        assertTrue(OnlineSintomasSearcher.esConsultaValidaParaBusquedaOnline("me duele la vesicula"))

        // Un artículo genérico "Medicina" o una película debe rechazarse
        val (_, tokens) = OnlineSintomasSearcher.extraerNucleoClinico("tengo diverticulitis")
        assertFalse(
            OnlineSintomasSearcher.esArticuloMedicoValido(
                coreTokens = tokens,
                titulo = "Medicina",
                descripcion = "ciencia de la salud",
                extracto = "La medicina es la ciencia de la salud dedicada al estudio de la vida y las enfermedades.",
                pageType = "standard",
                esIngles = false
            )
        )
        assertTrue(
            OnlineSintomasSearcher.esArticuloMedicoValido(
                coreTokens = tokens,
                titulo = "Diverticulitis",
                descripcion = "inflamación de los divertículos en el intestino",
                extracto = "La diverticulitis es una enfermedad digestiva caracterizada por la inflamación e infección de divertículos en el colon con dolor abdominal.",
                pageType = "standard",
                esIngles = false
            )
        )
    }
}
