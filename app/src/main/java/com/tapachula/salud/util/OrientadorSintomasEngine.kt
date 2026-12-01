package com.tapachula.salud.util

import androidx.compose.ui.graphics.Color

enum class UrgenciaSintoma(val color: Color, val badgeKey: String) {
    ROJO(Color(0xFFDC2626), "triaje_lvl_red"),
    NARANJA(Color(0xFFD97706), "triaje_lvl_amber"),
    VERDE(Color(0xFF0D9488), "triaje_lvl_green")
}

data class GuiaSintomaOrientacion(
    val id: String,
    val emoji: String,
    val urgencia: UrgenciaSintoma,
    val titulo: String,
    val quePuedeSer: String,
    val queHacerAntes: List<String>,
    val queEvitar: String,
    val senalesAlarma: String,
    val llamar911Recomendado: Boolean,
    val triggers: List<String>
)

/**
 * Motor offline de orientación clínica previa a la consulta/urgencias para Tapachula y Soconusco.
 * Explica posibles causas, pasos seguros antes de llegar a la clínica u hospital, qué evitar
 * y señales de alarma para llamar al 911.
 */
object OrientadorSintomasEngine {

    val todasLasGuias: List<GuiaSintomaOrientacion> = listOf(
        GuiaSintomaOrientacion(
            id = "pecho_respiracion",
            emoji = "🫀",
            urgencia = UrgenciaSintoma.ROJO,
            titulo = "Dolor de pecho, falta de aire o desmayo",
            quePuedeSer = "Posible evento cardíaco (angina o infarto), crisis asmática grave, tromboembolia pulmonar, evento vascular cerebral o baja súbita de presión.",
            queHacerAntes = listOf(
                "Detén cualquier esfuerzo físico y sienta o recuesta a la persona en posición semi-sentada para facilitar la respiración.",
                "Afloja ropa apretada (cinturón, cuello, sostén) y mantén ventilado el espacio.",
                "Llama de inmediato al 911 o traslada acompañado a Urgencias 24h (Hospital General / HGZ 1 IMSS). Ten a la mano tu Ficha ICE.",
                "Si la persona usa inhalador de rescate para asma recetado, ayúdala a aplicarlo."
            ),
            queEvitar = "NO manejes tú mismo al hospital, NO camines largas distancias ni le des agua o comida si está mareada o con falta de aire.",
            senalesAlarma = "Dolor opresivo que corre al brazo izquierdo, mandíbula o espalda, sudor frío, labios morados, habla trabada o pérdida de conciencia: llama al 911 YA.",
            llamar911Recomendado = true,
            triggers = listOf(
                "pecho", "infarto", "corazon", "taquicardia", "palpitacion", "falta de aire", "ahogo",
                "no puedo respirar", "respirar", "asma", "desmayo", "inconsciente", "paralisis",
                "chest", "heart", "breath", "asthma", "faint", "stroke", "shortness"
            )
        ),
        GuiaSintomaOrientacion(
            id = "fiebre_dengue",
            emoji = "🦟",
            urgencia = UrgenciaSintoma.NARANJA,
            titulo = "Fiebre alta o sospecha de Dengue",
            quePuedeSer = "En Tapachula y el Soconusco es muy frecuente Dengue, Zika, Chikungunya, infección viral (influenza/COVID) o infección bacteriana.",
            queHacerAntes = listOf(
                "Mide y anota la temperatura y la hora en que empezó la fiebre para informarlo al médico.",
                "Bebe abundante agua limpia o Vida Suero Oral a sorbos frecuentes para evitar deshidratación.",
                "Coloca paños tibios (no helados) en frente, cuello y axilas, y mantén reposo bajo mosquitero.",
                "Acude hoy a tu Centro de Salud o clínica para valoración médica y biometría hemática si sospechas dengue."
            ),
            queEvitar = "NO te automediques con aspirina, ibuprofeno, naproxeno ni diclofenaco (aumentan el riesgo de sangrado si es dengue) ni apliques alcohol en la piel.",
            senalesAlarma = "Dolor abdominal fuerte y continuo, vómitos repetidos, sangrado de encías o nariz, moretones, manos frías o somnolencia extrema: acude de INMEDIATO a Urgencias.",
            llamar911Recomendado = true,
            triggers = listOf(
                "dengue", "fiebre", "calentura", "temperatura", "escalofrio", "cuerpo cortado",
                "detras de los ojos", "zika", "chikungunya", "paludismo", "malaria", "mosquito",
                "fever", "chills", "temperature"
            )
        ),
        GuiaSintomaOrientacion(
            id = "dolor_cabeza",
            emoji = "🤕",
            urgencia = UrgenciaSintoma.VERDE,
            titulo = "Dolor de cabeza o migraña",
            quePuedeSer = "Cefalea tensional por estrés o cansancio, migraña, deshidratación por calor, sinusitis, vista cansada o presión arterial elevada.",
            queHacerAntes = listOf(
                "Descansa en un lugar fresco, silencioso y con poca luz durante 20 a 30 minutos.",
                "Toma 1 o 2 vasos de agua natural (la deshidratación en clima cálido dispara el dolor de cabeza).",
                "Coloca una compresa fría en la frente o nuca y, si tienes baumanómetro, mídete la presión arterial.",
                "Anota desde cuándo duele, si hubo náuseas o destellos visuales, para comentarlo en consulta."
            ),
            queEvitar = "Evita pantallas brillantes, cafeína en exceso, exponerte al sol y automedicarte analgésicos fuertes sin saber tu presión o si tienes fiebre.",
            senalesAlarma = "Dolor súbito e insoportable ('el peor de tu vida'), fiebre con rigidez de cuello, visión doble, confusión, debilidad en un lado del cuerpo o embarazo con dolor de cabeza: ve a Urgencias.",
            llamar911Recomendado = false,
            triggers = listOf(
                "cabeza", "migrana", "jaqueca", "cefalea", "sien", "nuca",
                "headache", "migraine"
            )
        ),
        GuiaSintomaOrientacion(
            id = "tos_gripe_garganta",
            emoji = "🤒",
            urgencia = UrgenciaSintoma.VERDE,
            titulo = "Tos, gripe o dolor de garganta",
            quePuedeSer = "Infección respiratoria viral (resfriado, influenza, COVID-19), faringitis/amigdalitis, sinusitis o alergia respiratoria.",
            queHacerAntes = listOf(
                "Mantente bien hidratado con agua natural o bebidas tibias (té con miel solo en mayores de 1 año).",
                "Haz gárgaras suaves con agua tibia y media cucharadita de sal para aliviar el ardor de garganta.",
                "Usa cubrebocas si acudes a consulta para proteger a otros pacientes y descansa bien.",
                "Ventila la habitación y realiza lavados nasales con solución salina si hay congestión."
            ),
            queEvitar = "NO tomes antibióticos sobrantes sin receta (no curan virus y generan resistencia) ni expongas a niños a humo o cambios bruscos de temperatura.",
            senalesAlarma = "Dificultad para respirar, hundimiento de costillas, silbido fuerte en el pecho, fiebre alta por más de 3 días o incapacidad para tragar saliva: acude a Urgencias.",
            llamar911Recomendado = false,
            triggers = listOf(
                "tos", "gripe", "gripa", "resfriado", "catarro", "mocos", "congestion", "flujo nasal",
                "garganta", "anginas", "amigdal", "ronquera", "sinusitis", "bronquitis", "neumonia",
                "covid", "influenza", "coronavirus", "cough", "cold", "flu", "sore throat", "throat", "sinus"
            )
        ),
        GuiaSintomaOrientacion(
            id = "estomago_diarrea_vomito",
            emoji = "🤢",
            urgencia = UrgenciaSintoma.NARANJA,
            titulo = "Dolor de estómago, diarrea o vómito",
            quePuedeSer = "Gastroenteritis viral o bacteriana (infección estomacal por alimentos/agua), gastritis, reflujo, intoxicación alimentaria o cólico abdominal.",
            queHacerAntes = listOf(
                "Prioridad #1: hidrátate con Vida Suero Oral a sorbos muy pequeños cada 5 minutos (después de cada evacuación o vómito).",
                "Si toleras líquidos, ofrece dieta blanda (arroz hervido, manzana cocida, pan tostado, pollo sin grasa).",
                "Lávate las manos con agua y jabón frecuentemente y anota cuántas veces ha evacuado o vomitado.",
                "Acude a valoración médica en Centro de Salud o consultorio si no mejora en 24 horas (o antes en niños y adultos mayores)."
            ),
            queEvitar = "NO tomes refrescos, jugos muy azucarados, lácteos grasosos ni antidiarreicos sin indicación médica (pueden empeorar infecciones). NO pongas calor fuerte si sospechas apendicitis.",
            senalesAlarma = "Dolor intenso en la parte baja derecha del abdomen, sangre en heces o vómito, boca muy seca sin orinar por 6+ horas, ojos hundidos o fiebre alta: ve a Urgencias.",
            llamar911Recomendado = false,
            triggers = listOf(
                "estomago", "panza", "abdomen", "abdominal", "vientre", "diarrea", "vomito", "nausea",
                "gastritis", "colitis", "agruras", "acidez", "reflujo", "estrenimiento", "intoxicacion",
                "empacho", "colico", "apendic", "stomach", "diarrhea", "vomit", "nausea", "belly", "food poisoning"
            )
        ),
        GuiaSintomaOrientacion(
            id = "alacran_picadura",
            emoji = "🦂",
            urgencia = UrgenciaSintoma.NARANJA,
            titulo = "Picadura de alacrán, serpiente o insecto",
            quePuedeSer = "Envenenamiento por picadura de alacrán (común en el Soconusco), mordedura de serpiente/araña o reacción alérgica local o sistémica.",
            queHacerAntes = listOf(
                "Mantén la calma y evita que la persona camine o haga esfuerzos (el movimiento acelera la circulación del veneno).",
                "Lava suavemente la zona con agua limpia y jabón neutro; retira anillos o relojes antes de que se inflame.",
                "Aplica una compresa fría envuelta en tela por 10 minutos para disminuir el dolor local.",
                "Traslada de inmediato al Hospital General de Tapachula o Centro de Salud para valorar aplicación de faboterápico (antiveneno)."
            ),
            queEvitar = "NUNCA hagas cortes en la piel, NO succiones con la boca, NO pongas torniquetes ni untes ajo, café, petróleo o hierbas.",
            senalesAlarma = "Hormigueo en lengua o garganta, salivación excesiva, dificultad para tragar o respirar, hinchazón de labios/ojos o en niños menores de 5 años: Urgencias inmediatas / 911.",
            llamar911Recomendado = true,
            triggers = listOf(
                "alacran", "escorpion", "serpiente", "vibora", "arana", "picadura", "mordedura",
                "abeja", "avispa", "veneno", "faboterapico", "scorpion", "snake", "bite", "sting"
            )
        ),
        GuiaSintomaOrientacion(
            id = "embarazo_alarma",
            emoji = "🤰",
            urgencia = UrgenciaSintoma.ROJO,
            titulo = "Síntomas o alarma en el embarazo",
            quePuedeSer = "Preeclampsia (presión alta del embarazo), amenaza de parto prematuro, infección urinaria o complicación obstétrica que requiere valoración inmediata.",
            queHacerAntes = listOf(
                "Recuéstate sobre tu lado izquierdo mientras te preparas para acudir al hospital (mejora el flujo sanguíneo al bebé).",
                "Lleva tu Cartilla de Salud, ultrasonidos, análisis recientes y tu Ficha ICE.",
                "Acude de inmediato a Urgencias Obstétricas del Hospital General de Tapachula (o tu hospital de adscripción / Ciudad Salud con referencia)."
            ),
            queEvitar = "NO tomes medicamentos por tu cuenta ni esperes 'a ver si se pasa' si tienes sangrado, salida de líquido o presión alta.",
            senalesAlarma = "Dolor de cabeza intenso, ver lucecitas o zumbido de oídos, hinchazón súbita de cara/manos, sangrado o salida de líquido vaginal, fiebre o menos movimientos del bebé: Urgencias YA.",
            llamar911Recomendado = true,
            triggers = listOf(
                "embarazo", "embarazada", "parto", "contracciones", "prenatal", "preeclampsia",
                "gineco", "obstetric", "pregnant", "pregnancy", "labor", "maternity"
            )
        ),
        GuiaSintomaOrientacion(
            id = "presion_glucosa",
            emoji = "🩺",
            urgencia = UrgenciaSintoma.NARANJA,
            titulo = "Presión arterial o glucosa alterada",
            quePuedeSer = "Crisis hipertensiva, descontrol de diabetes (hiperglucemia >250–300 mg/dL) o baja de azúcar peligrosa (hipoglucemia <70 mg/dL).",
            queHacerAntes = listOf(
                "Si la glucosa es MENOR a 70 mg/dL y la persona está despierta: dale medio vaso de jugo o agua con 1 cucharada de azúcar y vuelve a medir en 15 minutos.",
                "Si la presión está alta: siéntate tranquilo con la espalda apoyada, respira lento 5 minutos y repite la toma.",
                "Anota las mediciones en la sección de Signos Vitales de esta app y lleva la lista de tus medicamentos a consulta."
            ),
            queEvitar = "NO dupliques ni suspendas tus pastillas habituales sin indicación médica, y NO des líquidos a alguien que esté inconsciente o semi-desmayado.",
            senalesAlarma = "Presión ≥180/120 mmHg, dolor de pecho o cabeza muy intenso, falta de aire, confusión, desmayo o glucosa >300 mg/dL con vómito: acude a Urgencias / 911.",
            llamar911Recomendado = true,
            triggers = listOf(
                "presion", "hipertension", "tension", "diabetes", "diabetico", "glucosa", "azucar",
                "insulina", "hipoglucemia", "hiperglucemia", "blood pressure", "sugar", "glucose"
            )
        ),
        GuiaSintomaOrientacion(
            id = "calor_deshidratacion",
            emoji = "☀️",
            urgencia = UrgenciaSintoma.NARANJA,
            titulo = "Golpe de calor o deshidratación",
            quePuedeSer = "Agotamiento por calor, deshidratación por humedad/temperaturas altas de la costa de Chiapas o golpe de calor (urgencia térmica).",
            queHacerAntes = listOf(
                "Traslada de inmediato a la persona a un lugar fresco con sombra o ventilación y afloja su ropa.",
                "Si está consciente, ofrece Vida Suero Oral o agua fresca a sorbos pequeños.",
                "Refresca cuello, axilas, ingles y frente con paños húmedos frescos y abanica suavemente."
            ),
            queEvitar = "NO sumerjas bruscamente en agua con hielo extremo ni des bebidas alcohólicas, café o bebidas energéticas.",
            senalesAlarma = "Piel muy caliente y roja sin sudor, mareo intenso, confusión, pulso muy rápido o desmayo: llama al 911 de inmediato.",
            llamar911Recomendado = true,
            triggers = listOf(
                "calor", "golpe de calor", "insolacion", "deshidratacion", "suero", "bochorno",
                "heatstroke", "dehydration", "sunstroke"
            )
        ),
        GuiaSintomaOrientacion(
            id = "herida_quemadura_golpe",
            emoji = "🩹",
            urgencia = UrgenciaSintoma.NARANJA,
            titulo = "Herida, sangrado, quemadura o fractura",
            quePuedeSer = "Cortadura profunda que requiere curación o sutura, quemadura térmica/solar, esguince, luxación o posible fractura ósea.",
            queHacerAntes = listOf(
                "Si hay sangrado: presiona FIRME y continuo con gasa o tela limpia por 10 minutos; si se empapa, pon otra encima sin quitar la primera.",
                "Si es quemadura: coloca bajo chorro suave de agua fresca (no helada) por 15 a 20 minutos y cubre sin apretar con gasa húmeda.",
                "Si es golpe o posible fractura: inmoviliza la extremidad sin forzarla y aplica frío envuelto en tela."
            ),
            queEvitar = "NO pongas café, tierra, pasta dental, mantequilla, huevo ni alcohol directo en heridas o quemaduras; NO rompas ampollas ni intentes 'acomodar' un hueso.",
            senalesAlarma = "Sangrado que no para tras 10 min de presión, deformidad evidente en hueso, golpe fuerte en la cabeza con vómito/somnolencia o quemadura en cara/manos: Urgencias / 911.",
            llamar911Recomendado = true,
            triggers = listOf(
                "herida", "cortada", "sangrado", "hemorragia", "sutura", "quemadura", "ampolla",
                "golpe", "caida", "fractura", "hueso", "roto", "esguince", "torcedura", "luxacion",
                "rodilla", "tobillo", "espalda", "lumbar", "cuello", "muscular", "calambre", "articulacion",
                "burn", "wound", "bleeding", "fracture", "sprain", "back pain", "cut", "injury"
            )
        ),
        GuiaSintomaOrientacion(
            id = "alergia_piel",
            emoji = "🤧",
            urgencia = UrgenciaSintoma.VERDE,
            titulo = "Alergia, ronchas o salpullido en la piel",
            quePuedeSer = "Urticaria por alimento o medicamento, dermatitis de contacto, alergia por picaduras, infección por hongos o salpullido por calor/dengue.",
            queHacerAntes = listOf(
                "Retira o suspende el contacto con el posible desencadenante (crema, jabón, alimento o planta) y lava suavemente con agua fresca.",
                "Aplica compresa fresca para calmar la comezón y toma una foto de las ronchas (útil si bajan antes de llegar al médico).",
                "Anota qué comiste o qué medicamento tomaste en las últimas 6 horas."
            ),
            queEvitar = "NO te rasques fuerte (puedes infectar la piel) ni untes pomadas con esteroides o remedios caseros sin valoración médica.",
            senalesAlarma = "Hinchazón de labios, lengua o párpados, ronquera súbita, mareo o dificultad para respirar (posible anafilaxia): llama al 911 de INMEDIATO.",
            llamar911Recomendado = true,
            triggers = listOf(
                "alergia", "alergico", "roncha", "salpullido", "sarpullido", "comezon", "picazon",
                "piel", "dermatolog", "hongo", "urticaria", "eczema", "granos",
                "allergy", "rash", "itch", "hives", "skin"
            )
        ),
        GuiaSintomaOrientacion(
            id = "orina_rinon",
            emoji = "💧",
            urgencia = UrgenciaSintoma.VERDE,
            titulo = "Ardor al orinar o dolor lumbar/riñón",
            quePuedeSer = "Infección de vías urinarias (cistitis), deshidratación concentrada o cálculos renales (piedras en el riñón).",
            queHacerAntes = listOf(
                "Bebe abundante agua natural limpia (2 a 3 litros al día si no tienes restricción médica).",
                "No aguantes las ganas de orinar y acude a consulta médica para diagnóstico y, si lo indican, examen general de orina (EGO).",
                "Anota si hay fiebre, dolor en la espalda baja o cambios en el color de la orina."
            ),
            queEvitar = "NO te automediques antibióticos ni fenazopiridina antes de tu examen de orina (alteran los resultados y pueden ocultar una infección renal).",
            senalesAlarma = "Fiebre con escalofríos, dolor muy intenso en espalda baja/costado, vómito persistente o sangre abundante en la orina: acude a Urgencias.",
            llamar911Recomendado = false,
            triggers = listOf(
                "orina", "orinar", "ardor al orinar", "rinon", "urinaria", "cistitis", "vejiga",
                "prostata", "urolog", "piedras", "calculo", "urine", "urinary", "uti", "kidney"
            )
        ),
        GuiaSintomaOrientacion(
            id = "ojos_oido",
            emoji = "👁️",
            urgencia = UrgenciaSintoma.VERDE,
            titulo = "Ojos irritados (conjuntivitis) o dolor de oído",
            quePuedeSer = "Conjuntivitis viral, bacteriana o alérgica, cuerpo extraño en el ojo, o infección de oído (otitis externa/media).",
            queHacerAntes = listOf(
                "Para ojos: lávate muy bien las manos, limpia suavemente las secreciones con gasa limpia y agua hervida tibia (una gasa por ojo).",
                "Si entró polvo o químico al ojo: enjuaga abundantemente con agua limpia o solución salina por 10–15 minutos.",
                "Para oído: mantén el oído seco y aplica tibio seco por fuera (paño tibio) mientras acudes a revisión médica."
            ),
            queEvitar = "NO frotes el ojo, NO pongas gotas con cortisona ni remedios caseros (limón, leche materna, aceite caliente en el oído) y NO metas cotonetes.",
            senalesAlarma = "Pérdida súbita de visión, dolor ocular intenso, herida en el ojo, líquido con sangre/pus del oído o fiebre alta: acude a Urgencias.",
            llamar911Recomendado = false,
            triggers = listOf(
                "ojo", "ojos", "conjuntivitis", "lagana", "vista", "oftalmolog", "oido", "oreja", "otitis",
                "eye", "eyes", "pink eye", "ear", "earache"
            )
        ),
        GuiaSintomaOrientacion(
            id = "dolor_muela",
            emoji = "🦷",
            urgencia = UrgenciaSintoma.VERDE,
            titulo = "Dolor de muela, diente o encías",
            quePuedeSer = "Caries profunda, infección o absceso dental, inflamación de encías (gingivitis) o muela del juicio retenida.",
            queHacerAntes = listOf(
                "Enjuaga suavemente la boca con agua tibia y media cucharadita de sal para mantener limpia la zona.",
                "Aplica una compresa fría por fuera de la mejilla durante 10–15 minutos si hay inflamación.",
                "Agenda revisión odontológica en tu Centro de Salud, clínica o consultorio dental lo antes posible."
            ),
            queEvitar = "NO coloques aspirina molida, clavo directo quemante ni alcohol sobre la encía (queman el tejido) y NO mastiques del lado adolorido.",
            senalesAlarma = "Hinchazón rápida de cara, ojo o cuello, fiebre alta o dificultad para abrir la boca o tragar: acude de INMEDIATO a Urgencias hospitalarias.",
            llamar911Recomendado = false,
            triggers = listOf(
                "muela", "diente", "dientes", "encia", "encias", "dental", "dentista", "odontolog", "caries",
                "tooth", "toothache", "dental", "dentist"
            )
        ),
        GuiaSintomaOrientacion(
            id = "ansiedad_mareo",
            emoji = "🧠",
            urgencia = UrgenciaSintoma.VERDE,
            titulo = "Ansiedad, crisis de pánico o mareo",
            quePuedeSer = "Crisis de ansiedad o estrés agudo, mareo por baja de presión/azúcar, vértigo del oído interno o agotamiento.",
            queHacerAntes = listOf(
                "Siéntate o recuéstate en un lugar seguro y tranquilo (si hay mareo, evita levantarte de golpe).",
                "Practica respiración guiada 4-4-6: inhala suave 4 segundos, sostén 4 segundos y exhala lento en 6 segundos durante 3 minutos.",
                "Toma un vaso de agua natural. Si necesitas apoyo emocional gratuito 24h, llama a la Línea de la Vida: 800 911 2000."
            ),
            queEvitar = "Evita café, bebidas energéticas, alcohol o conducir mientras persista el mareo o la crisis.",
            senalesAlarma = "Pensamientos de hacerte daño (llama de inmediato al 800 911 2000 o 911), dolor opresivo de pecho, desmayo o debilidad en un lado del cuerpo: Urgencias.",
            llamar911Recomendado = false,
            triggers = listOf(
                "ansiedad", "depresion", "estres", "panico", "nervios", "psicolog", "psiquiatr",
                "mental", "insomnio", "tristeza", "mareo", "vertigo", "zumbido", "suicidio",
                "anxiety", "depression", "stress", "panic", "dizzy", "dizziness", "vertigo"
            )
        ),
        GuiaSintomaOrientacion(
            id = "convulsion",
            emoji = "⚡",
            urgencia = UrgenciaSintoma.ROJO,
            titulo = "Convulsiones o crisis epiléptica",
            quePuedeSer = "Crisis epiléptica, convulsión febril (en niños con fiebre alta), hipoglucemia severa o alteración neurológica aguda.",
            queHacerAntes = listOf(
                "Retira muebles, vidrios u objetos duros cercanos y coloca algo suave (suéter o toalla) bajo la cabeza.",
                "Gira a la persona suavemente de costado (posición lateral de seguridad) para que respire bien.",
                "Mide con reloj cuánto dura la crisis y permanece a su lado hasta que recupere la conciencia por completo."
            ),
            queEvitar = "NUNCA metas cucharas, dedos ni objetos en la boca; NO sujetes con fuerza sus brazos o piernas ni le des agua hasta que esté 100% despierta.",
            senalesAlarma = "Si dura más de 5 minutos, se repite, es su primera convulsión, está embarazada o se golpeó la cabeza: llama al 911 de inmediato.",
            llamar911Recomendado = true,
            triggers = listOf(
                "convulsion", "epilepsia", "ataque", "temblor brusco", "seizure", "epilepsy"
            )
        ),
        GuiaSintomaOrientacion(
            id = "varices_circulacion",
            emoji = "🦵",
            urgencia = UrgenciaSintoma.VERDE,
            titulo = "Várices, piernas hinchadas o pesadez circulatoria",
            quePuedeSer = "Insuficiencia venosa crónica (várices), retención de líquidos por calor o estar mucho tiempo de pie, o trombosis venosa si es súbita en una sola pierna.",
            queHacerAntes = listOf(
                "Eleva las piernas por encima del nivel del corazón durante 15 a 20 minutos para reducir la hinchazón.",
                "Evita permanecer sentado o de pie inmóvil por horas; realiza caminatas suaves y movimientos de tobillos.",
                "Agenda valoración con un Angiólogo / Cirujano Vascular en Tapachula (pueden indicar ultrasonido Doppler venoso o calcetas de compresión)."
            ),
            queEvitar = "NO apliques agua muy caliente ni masajes bruscos sobre venas inflamadas o endurecidas, y NO uses ropa muy ajustada en cintura o piernas.",
            senalesAlarma = "Hinchazón repentina en UNA sola pierna con enrojecimiento, calor y dolor fuerte, o falta de aire súbita (posible trombosis): acude de INMEDIATO a Urgencias.",
            llamar911Recomendado = false,
            triggers = listOf(
                "varices", "varice", "barices", "barice", "venas", "circulacion", "piernas hinchadas",
                "pesadez piernas", "angiolog", "flebolog", "trombosis", "pie diabetico",
                "varicose", "swollen legs", "circulation", "vascular"
            )
        )
    )

    /** Devuelve las guías de orientación que mejor coinciden con el síntoma escrito por el usuario. */
    fun buscarGuiasPorTexto(query: String): List<GuiaSintomaOrientacion> {
        val norm = CentroActionsHelper.normalizarTexto(query.trim())
        if (norm.length < 2) return emptyList()
        val tokens = norm.split(Regex("[\\s,.;:!?¿¡/\\-]+"))
            .map { it.trim() }
            .filter { it.length >= 3 && it !in setOf("dolor", "duele", "tengo", "siento", "mucho", "mucha", "como", "para", "con", "por", "del", "que", "pain", "have", "feel") }

        val scored = todasLasGuias.mapNotNull { guia ->
            var score = 0
            val titleNorm = CentroActionsHelper.normalizarTexto(guia.titulo)
            val causesNorm = CentroActionsHelper.normalizarTexto(guia.quePuedeSer)
            if (titleNorm.contains(norm)) score += 10
            if (causesNorm.contains(norm)) score += 5

            guia.triggers.forEach { trig ->
                if (norm.contains(trig)) {
                    score += if (trig.length >= 5) 8 else 5
                } else if (tokens.any { tok -> tok.contains(trig) || (trig.length >= 4 && trig.startsWith(tok)) }) {
                    score += 4
                }
            }
            if (score > 0) guia to score else null
        }

        return scored
            .sortedByDescending { it.second }
            .map { it.first }
    }

    /** Recopila todos los textos en español del orientador para inclusión automática en los paquetes de idioma. */
    fun recopilarTextosTraducibles(): List<String> {
        val out = mutableListOf<String>()
        todasLasGuias.forEach { g ->
            out.add(g.titulo)
            out.add(g.quePuedeSer)
            out.addAll(g.queHacerAntes)
            out.add(g.queEvitar)
            out.add(g.senalesAlarma)
        }
        return out
    }
}
