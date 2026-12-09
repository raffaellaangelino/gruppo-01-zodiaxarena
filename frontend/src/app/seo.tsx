import { useEffect } from 'react'
import { useLocation } from 'react-router'

/**
 * Meta per i motori di ricerca. I valori di partenza stanno in `index.html`, letti anche da chi
 * non esegue JavaScript (anteprime dei social); qui si aggiornano pagina per pagina.
 */

/** Il tag `<meta name|property=…>` nella testata, creato se manca. */
function metaTag(key: 'name' | 'property', value: string): HTMLMetaElement {
  let tag = document.head.querySelector<HTMLMetaElement>(`meta[${key}="${value}"]`)
  if (!tag) {
    tag = document.createElement('meta')
    tag.setAttribute(key, value)
    document.head.append(tag)
  }
  return tag
}

/** La descrizione di `index.html`: torna lei quando si lascia una pagina che ne ha una sua. */
const DEFAULT_DESCRIPTION =
  document.head.querySelector<HTMLMetaElement>('meta[name="description"]')?.content ?? ''

/**
 * Indirizzo canonico della pagina: origine e percorso, senza `?…` e `#…` (filtri, capitoli e
 * token non sono pagine diverse). Va montato una volta, sotto il router.
 */
export function CanonicalUrl() {
  const { pathname } = useLocation()
  useEffect(() => {
    const href = window.location.origin + pathname
    let link = document.head.querySelector<HTMLLinkElement>('link[rel="canonical"]')
    if (!link) {
      link = document.createElement('link')
      link.rel = 'canonical'
      document.head.append(link)
    }
    link.href = href
    metaTag('property', 'og:url').content = href
  }, [pathname])
  return null
}

/** Proprietà di {@link PageMeta}. */
interface PageMetaProps {
  /** Il riassunto della pagina nei risultati di ricerca (circa 120–160 caratteri). */
  description?: string
  /** Pagine riservate, di servizio o d'errore: fuori dai risultati di ricerca. */
  noindex?: boolean
}

/** Descrizione e indicizzazione della pagina in cui è messo; all'uscita torna tutto com'era. */
export function PageMeta({ description, noindex = false }: PageMetaProps) {
  useEffect(() => {
    if (!description) return
    const tag = metaTag('name', 'description')
    tag.content = description
    return () => {
      tag.content = DEFAULT_DESCRIPTION
    }
  }, [description])

  useEffect(() => {
    if (!noindex) return
    const tag = metaTag('name', 'robots')
    tag.content = 'noindex, nofollow'
    return () => tag.remove()
  }, [noindex])

  return null
}
