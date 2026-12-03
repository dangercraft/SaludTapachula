/**
 * Cloudflare Worker: sismos.sevillalabs.org
 * Proxy HTTPS unificado de sismos para Salud Tapachula.
 *
 * Combina en tiempo real (con caché edge de 60 s):
 *  1. SSN México (UNAM) — RSS oficial (HTTP -> servido por HTTPS limpio)
 *  2. USGS Earthquake Hazards — GeoJSON oficial (radio 450 km desde Tapachula / frontera Guatemala)
 *  3. EMSC FDSNWS — Red Sísmica Centroamericana / Guatemala & Chiapas (INET / MARN / UNM / NEIC)
 *  + Enlace oficial al portal de sismos del INSIVUMEH Guatemala (sin API pública abierta).
 */

const TAPACHULA_LAT = 14.9056;
const TAPACHULA_LON = -92.2636;

const SSN_RSS_URL = "http://www.ssn.unam.mx/rss/ultimos-sismos.xml";
const USGS_URL =
  `https://earthquake.usgs.gov/fdsnws/event/1/query?format=geojson&latitude=${TAPACHULA_LAT}&longitude=${TAPACHULA_LON}&maxradiuskm=450&limit=25&orderby=time`;
const EMSC_URL =
  `https://www.seismicportal.eu/fdsnws/event/1/query?limit=25&lat=${TAPACHULA_LAT}&lon=${TAPACHULA_LON}&maxradius=4.5&format=json`;

const CORS_HEADERS = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Methods": "GET, HEAD, OPTIONS",
  "Access-Control-Allow-Headers": "Content-Type",
};

function haversineKm(lat1, lon1, lat2, lon2) {
  const R = 6371.0;
  const dLat = ((lat2 - lat1) * Math.PI) / 180;
  const dLon = ((lon2 - lon1) * Math.PI) / 180;
  const a =
    Math.sin(dLat / 2) ** 2 +
    Math.cos((lat1 * Math.PI) / 180) *
      Math.cos((lat2 * Math.PI) / 180) *
      Math.sin(dLon / 2) ** 2;
  return Math.round(R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a)) * 10) / 10;
}

function decodeXmlEntities(str) {
  return String(str || "")
    .replace(/<!\[CDATA\[([\s\S]*?)\]\]>/g, "$1")
    .replace(/&eacute;/gi, "é")
    .replace(/&aacute;/gi, "á")
    .replace(/&iacute;/gi, "í")
    .replace(/&oacute;/gi, "ó")
    .replace(/&uacute;/gi, "ú")
    .replace(/&ntilde;/gi, "ñ")
    .replace(/&amp;/g, "&")
    .replace(/&lt;/g, "<")
    .replace(/&gt;/g, ">")
    .replace(/&quot;/g, '"')
    .replace(/&#39;/g, "'")
    .trim();
}

function parseSsnRss(xml) {
  const items = [];
  const itemMatches = xml.matchAll(/<item>([\s\S]*?)<\/item>/gi);
  for (const m of itemMatches) {
    const block = m[1];
    const titleRaw = (block.match(/<title>([\s\S]*?)<\/title>/i) || [])[1] || "";
    const descRaw = (block.match(/<description>([\s\S]*?)<\/description>/i) || [])[1] || "";
    const linkRaw = (block.match(/<link>([\s\S]*?)<\/link>/i) || [])[1] || "";
    const latRaw = (block.match(/<geo:lat>([\s\S]*?)<\/geo:lat>/i) || [])[1] || "";
    const lonRaw = (block.match(/<geo:long>([\s\S]*?)<\/geo:long>/i) || [])[1] || "";

    const title = decodeXmlEntities(titleRaw).replace(/\s+/g, " ");
    const desc = decodeXmlEntities(descRaw);
    const link = decodeXmlEntities(linkRaw);

    const magMatch = title.match(/^(\d+(?:\.\d+)?)\s*,\s*(.+)$/);
    if (!magMatch) continue;
    const magnitude = parseFloat(magMatch[1]);
    const place = magMatch[2].trim();

    const dateMatch = desc.match(/Fecha:\s*(\d{4}-\d{2}-\d{2})\s+(\d{2}:\d{2}:\d{2})/i);
    // Hora de México (CST fijo UTC-6)
    const timestampMs = dateMatch
      ? Date.parse(`${dateMatch[1]}T${dateMatch[2]}-06:00`)
      : Date.now();

    const depthMatch = desc.match(/Profundidad:\s*(\d+(?:\.\d+)?)\s*km/i);
    const depthKm = depthMatch ? parseFloat(depthMatch[1]) : 0;

    const lat = parseFloat(latRaw);
    const lon = parseFloat(lonRaw);
    if (Number.isNaN(lat) || Number.isNaN(lon)) continue;

    const distKm = haversineKm(TAPACHULA_LAT, TAPACHULA_LON, lat, lon);
    const id = `ssn_${timestampMs}_${Math.round(lat * 100)}_${Math.round(lon * 100)}`;

    items.push({
      id,
      magnitude,
      place,
      region: place.toUpperCase().includes("CHIS") ? "Chiapas, México" : "México",
      country: "MX",
      timestampMs,
      depthKm,
      lat,
      lon,
      distanceTapachulaKm: distKm,
      source: "SSN México",
      sourceCode: "SSN",
      verifiedBy: ["SSN"],
      url: link || "http://www.ssn.unam.mx/",
    });
  }
  return items;
}

function parseUsgsGeoJson(data) {
  const features = Array.isArray(data?.features) ? data.features : [];
  const items = [];
  for (const f of features) {
    const props = f.properties || {};
    const coords = f.geometry?.coordinates || [];
    const lon = Number(coords[0]);
    const lat = Number(coords[1]);
    const depthKm = Math.round((Number(coords[2]) || 0) * 10) / 10;
    const magnitude = Number(props.mag);
    if (Number.isNaN(lat) || Number.isNaN(lon) || Number.isNaN(magnitude)) continue;

    const place = String(props.place || "Frontera Chiapas / Guatemala").trim();
    const isGt = /guatemala/i.test(place);
    const distKm = haversineKm(TAPACHULA_LAT, TAPACHULA_LON, lat, lon);
    items.push({
      id: `usgs_${f.id || props.time}`,
      magnitude: Math.round(magnitude * 10) / 10,
      place,
      region: isGt ? "Guatemala / Frontera Sur" : "Chiapas / Pacífico",
      country: isGt ? "GT" : "MX",
      timestampMs: Number(props.time) || Date.now(),
      depthKm,
      lat,
      lon,
      distanceTapachulaKm: distKm,
      source: "USGS",
      sourceCode: "USGS",
      verifiedBy: ["USGS"],
      url: String(props.url || "https://earthquake.usgs.gov/"),
    });
  }
  return items;
}

function parseEmscGeoJson(data) {
  const features = Array.isArray(data?.features) ? data.features : [];
  const items = [];
  for (const f of features) {
    const props = f.properties || {};
    const coords = f.geometry?.coordinates || [];
    const lon = Number(coords[0]);
    const lat = Number(coords[1]);
    const depthKm = Math.round(Math.abs(Number(props.depth ?? coords[2] ?? 0)) * 10) / 10;
    const magnitude = Number(props.mag);
    if (Number.isNaN(lat) || Number.isNaN(lon) || Number.isNaN(magnitude)) continue;

    const rawRegion = String(props.flynn_region || "Centroamérica / Chiapas").trim();
    const auth = String(props.auth || "EMSC").toUpperCase();
    const isGt = /guatemala/i.test(rawRegion);
    const isSv = /salvador/i.test(rawRegion);
    const country = isGt ? "GT" : isSv ? "SV" : "MX";
    const sourceLabel =
      auth === "UNM"
        ? "SSN / EMSC"
        : auth === "INET" || auth === "MARN"
        ? `Red Centroamérica (${auth})`
        : `EMSC (${auth})`;

    const timestampMs = Date.parse(props.time) || Date.now();
    const distKm = haversineKm(TAPACHULA_LAT, TAPACHULA_LON, lat, lon);

    items.push({
      id: `emsc_${f.id || props.unid || timestampMs}`,
      magnitude: Math.round(magnitude * 10) / 10,
      place: rawRegion,
      region: isGt ? "Guatemala (Frontera Sur)" : rawRegion,
      country,
      timestampMs,
      depthKm,
      lat,
      lon,
      distanceTapachulaKm: distKm,
      source: sourceLabel,
      sourceCode: isGt ? "GT_NET" : auth,
      verifiedBy: [auth === "UNM" ? "SSN" : sourceLabel],
      url: props.unid
        ? `https://www.emsc-csem.org/Earthquake_information/earthquake.php?id=${encodeURIComponent(props.unid)}`
        : "https://www.emsc-csem.org/",
    });
  }
  return items;
}

function deduplicateEvents(allEvents) {
  // Prioridad: SSN México > USGS > EMSC/Red Centroamérica
  const priority = (ev) => {
    if (ev.sourceCode === "SSN") return 3;
    if (ev.sourceCode === "USGS") return 2;
    return 1;
  };

  const sorted = [...allEvents].sort((a, b) => {
    const pDiff = priority(b) - priority(a);
    if (pDiff !== 0) return pDiff;
    return b.timestampMs - a.timestampMs;
  });

  const merged = [];
  for (const ev of sorted) {
    const existing = merged.find((m) => {
      const timeDiff = Math.abs(m.timestampMs - ev.timestampMs);
      if (timeDiff > 120_000) return false;
      const dist = haversineKm(m.lat, m.lon, ev.lat, ev.lon);
      return dist <= 85;
    });
    if (existing) {
      for (const tag of ev.verifiedBy) {
        if (!existing.verifiedBy.includes(tag)) existing.verifiedBy.push(tag);
      }
      // Si el evento es en Guatemala y el nuevo es USGS/GT_NET, conserva etiqueta de país GT
      if (ev.country === "GT" && existing.country !== "GT") {
        existing.country = "GT";
      }
    } else {
      merged.push({ ...ev, verifiedBy: [...ev.verifiedBy] });
    }
  }

  return merged
    .sort((a, b) => b.timestampMs - a.timestampMs)
    .slice(0, 40);
}

async function fetchWithTimeout(url, headers = {}, timeoutMs = 7000) {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), timeoutMs);
  try {
    const res = await fetch(url, {
      headers: { "User-Agent": "SaludTapachula-SeismicProxy/1.0 (sevillalabs.org)", ...headers },
      signal: controller.signal,
    });
    if (!res.ok) throw new Error(`HTTP ${res.status}`);
    return await res.text();
  } finally {
    clearTimeout(timer);
  }
}

export default {
  async fetch(request, env, ctx) {
    if (request.method === "OPTIONS") {
      return new Response(null, { status: 204, headers: CORS_HEADERS });
    }

    const url = new URL(request.url);
    if (url.pathname === "/health") {
      return new Response(
        JSON.stringify({ ok: true, service: "sismos.sevillalabs.org", timestamp: Date.now() }),
        { headers: { "Content-Type": "application/json; charset=utf-8", ...CORS_HEADERS } }
      );
    }

    if (url.pathname !== "/" && url.pathname !== "/api/sismos" && url.pathname !== "/api/sismos.json") {
      return new Response(JSON.stringify({ error: "Not found" }), {
        status: 404,
        headers: { "Content-Type": "application/json; charset=utf-8", ...CORS_HEADERS },
      });
    }

    // Caché Edge de Cloudflare (60 segundos) para proteger a los servidores oficiales
    const cache = caches.default;
    const cacheKey = new Request("https://sismos.sevillalabs.org/api/sismos", { method: "GET" });
    const forceRefresh = url.searchParams.get("refresh") === "1";
    if (!forceRefresh) {
      const cached = await cache.match(cacheKey);
      if (cached) return cached;
    }

    const [ssnRes, usgsRes, emscRes] = await Promise.allSettled([
      fetchWithTimeout(SSN_RSS_URL, { Accept: "application/xml,text/xml" }),
      fetchWithTimeout(USGS_URL, { Accept: "application/json" }),
      fetchWithTimeout(EMSC_URL, { Accept: "application/json" }),
    ]);

    const ssnEvents = ssnRes.status === "fulfilled" ? parseSsnRss(ssnRes.value) : [];
    const usgsEvents =
      usgsRes.status === "fulfilled" ? parseUsgsGeoJson(JSON.parse(usgsRes.value)) : [];
    const emscEvents =
      emscRes.status === "fulfilled" ? parseEmscGeoJson(JSON.parse(emscRes.value)) : [];

    const events = deduplicateEvents([...ssnEvents, ...usgsEvents, ...emscEvents]);

    const payload = {
      ok: true,
      service: "sismos.sevillalabs.org",
      updatedAtMs: Date.now(),
      referencePoint: { name: "Tapachula, Chiapas", lat: TAPACHULA_LAT, lon: TAPACHULA_LON },
      sources: {
        ssn: { ok: ssnRes.status === "fulfilled", count: ssnEvents.length },
        usgs: { ok: usgsRes.status === "fulfilled", count: usgsEvents.length },
        emscCentroamerica: { ok: emscRes.status === "fulfilled", count: emscEvents.length },
        insivumeh: {
          note: "INSIVUMEH Guatemala no expone API REST pública abierta; se enlaza su mapa oficial y se cubren sismos de Guatemala vía USGS + Red Centroamericana (EMSC).",
          portalUrl: "https://insivumeh.gob.gt/mapa-sismos/",
        },
      },
      events,
    };

    const response = new Response(JSON.stringify(payload), {
      status: 200,
      headers: {
        "Content-Type": "application/json; charset=utf-8",
        "Cache-Control": "public, max-age=60",
        ...CORS_HEADERS,
      },
    });

    ctx.waitUntil(cache.put(cacheKey, response.clone()));
    return response;
  },
};
