# Proxy HTTPS de Sismos — `sismos.sevillalabs.org`

Cloudflare Worker gratuito (plan Free: 100,000 peticiones/día) que entrega en HTTPS unificado (`/api/sismos`) los reportes sísmicos oficiales para **Salud Tapachula**:

1. **SSN México (UNAM):** `http://www.ssn.unam.mx/rss/ultimos-sismos.xml` (convierte el RSS HTTP oficial a JSON limpio sobre HTTPS).
2. **USGS Earthquake API:** sismos en un radio de 450 km desde Tapachula (cubre Chiapas, Oaxaca y frontera con Guatemala).
3. **EMSC FDSNWS (Red Centroamericana):** sismos en Guatemala, Chiapas y El Salvador (`INET`, `MARN`, `UNM`, `NEIC`).
4. **Enlace oficial INSIVUMEH Guatemala:** `https://insivumeh.gob.gt/mapa-sismos/` (INSIVUMEH no expone API JSON/RSS pública abierta).

## Despliegue rápido (2 minutos)

### Opción A — Por CLI (`wrangler`)
```bash
cd cloudflare-worker
npx wrangler login
npx wrangler deploy
```
Cloudflare crea automáticamente el registro DNS y certificado SSL para **`https://sismos.sevillalabs.org/api/sismos`**.

### Opción B — Desde Cloudflare Dashboard (sin instalar nada)
1. Entra a **Cloudflare Dashboard → Workers & Pages → Create Worker** (`salud-tapachula-sismos`).
2. Pega el contenido de `sismos-worker.js` y pulsa **Deploy**.
3. En **Settings → Domains & Routes → Add Custom Domain**, agrega `sismos.sevillalabs.org`.
4. Prueba `https://sismos.sevillalabs.org/api/sismos`.

> **Respaldo automático en la app:** Mientras el Worker no esté desplegado (o si llegara a fallar), Salud Tapachula consulta automáticamente de forma directa al SSN, USGS y EMSC con la misma deduplicación local.
