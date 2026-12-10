import { useEffect } from 'react'
import { useLocation } from 'react-router'
import { PAGE_DESCRIPTIONS, PUBLIC_PAGE_META } from '@/app/pageDescriptions'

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

const initialCanonical = document.head.querySelector<HTMLLinkElement>('link[rel="canonical"]')
const canonicalOrigin = initialCanonical
  ? new URL(initialCanonical.href).origin
  : window.location.origin

/**
 * Indirizzo canonico della pagina: origine e percorso, senza `?…` e `#…` (filtri, capitoli e
 * token non sono pagine diverse). Va montato una volta, sotto il router.
 */
export function CanonicalUrl() {
  const { pathname } = useLocation()
  useEffect(() => {
    const path = (pathname.replace(/\/+$/, '') || '/').toLowerCase()
    const page = PUBLIC_PAGE_META.find((entry) => entry.path === path)
    let link = document.head.querySelector<HTMLLinkElement>('link[rel="canonical"]')
    if (!page) {
      link?.remove()
      document.head.querySelector('meta[property="og:url"]')?.remove()
      return
    }

    const href = canonicalOrigin + page.path
    if (!link) {
      link = document.createElement('link')
      link.rel = 'canonical'
      document.head.append(link)
    }
    link.href = href
    metaTag('property', 'og:url').content = href
    metaTag('property', 'og:title').content = page.title
    metaTag('name', 'twitter:title').content = page.title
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
    const social = metaTag('property', 'og:description')
    const twitter = metaTag('name', 'twitter:description')
    social.content = description
    twitter.content = description
    return () => {
      tag.content = PAGE_DESCRIPTIONS.landing
      social.content = PAGE_DESCRIPTIONS.landing
      twitter.content = PAGE_DESCRIPTIONS.landing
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
