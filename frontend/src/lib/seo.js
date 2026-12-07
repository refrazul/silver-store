/** SEO del lado del cliente: título, descripción, canonical y JSON-LD por vista. */

const DEFAULT_DESCRIPTION = 'Joyería y accesorios de plata. Consulta disponibilidad y pide por WhatsApp.'

function upsertMeta(attr, key, content) {
  let el = document.head.querySelector(`meta[${attr}="${key}"]`)
  if (!el) {
    el = document.createElement('meta')
    el.setAttribute(attr, key)
    document.head.appendChild(el)
  }
  el.setAttribute('content', content)
}

export function setPageMeta({ title, description, image, siteName = 'Silver Store', noindex = false }) {
  const fullTitle = title ? `${title} · ${siteName}` : `${siteName} · Joyería de plata`
  document.title = fullTitle
  const desc = (description || DEFAULT_DESCRIPTION).slice(0, 300)
  upsertMeta('name', 'description', desc)
  upsertMeta('property', 'og:title', fullTitle)
  upsertMeta('property', 'og:description', desc)
  upsertMeta('property', 'og:type', 'website')
  if (image) upsertMeta('property', 'og:image', new URL(image, location.origin).href)
  upsertMeta('name', 'robots', noindex ? 'noindex, nofollow' : 'index, follow')

  let canonical = document.head.querySelector('link[rel="canonical"]')
  if (!canonical) {
    canonical = document.createElement('link')
    canonical.rel = 'canonical'
    document.head.appendChild(canonical)
  }
  canonical.href = location.origin + location.pathname
}

export function setJsonLd(data) {
  let el = document.getElementById('jsonld')
  if (!data) {
    el?.remove()
    return
  }
  if (!el) {
    el = document.createElement('script')
    el.type = 'application/ld+json'
    el.id = 'jsonld'
    document.head.appendChild(el)
  }
  el.textContent = JSON.stringify(data)
}
