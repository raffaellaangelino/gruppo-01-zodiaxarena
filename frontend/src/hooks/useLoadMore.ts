import { useEffect, useRef } from 'react'

/**
 * Quanto prima del fondo si comincia a caricare, di base: circa una pagina di righe. Così la
 * pagina successiva di solito è già arrivata quando ci si arriva, e non si vede aspettare.
 */
const AHEAD_PX = 800

/**
 * Caricamento continuo: restituisce il riferimento per l'ultimo elemento di una lista che scorre
 * (un segnaposto invisibile). Quando si avvicina al bordo visibile del suo contenitore,
 * chiama `load`. Non chiama di nuovo finché `active` non torna vero (pagina in arrivo, niente
 * altre pagine, errore).
 *
 * @param active Vero se si può caricare adesso.
 * @param load Carica la pagina successiva.
 * @param aheadPx Quanti pixel prima del fondo cominciare.
 * @returns Il riferimento da mettere sul segnaposto.
 */
export function useLoadMore<T extends Element>(
  active: boolean,
  load: () => void,
  aheadPx: number = AHEAD_PX,
) {
  const ref = useRef<T>(null)
  const loadRef = useRef(load)
  useEffect(() => {
    loadRef.current = load
  })

  useEffect(() => {
    const target = ref.current
    if (!active || !target) return
    // Si misura la vicinanza al fondo dove si scorre: nella lista se scorre lei (pannello su
    // desktop), altrimenti sullo schermo (su telefono scorre la pagina)
    const list = target.closest('ul, ol')
    const root = list && /(auto|scroll)/.test(getComputedStyle(list).overflowY) ? list : null
    const observer = new IntersectionObserver(
      (entries) => {
        if (entries.some((e) => e.isIntersecting)) loadRef.current()
      },
      { root, rootMargin: `0px 0px ${aheadPx}px 0px` },
    )
    observer.observe(target)
    return () => observer.disconnect()
  }, [active, aheadPx])

  return ref
}
