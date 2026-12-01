import { useLayoutEffect } from 'react'
import { useLocation, useNavigationType } from 'react-router'

/**
 * Una pagina nuova si apre dall'alto: senza, la Privacy aperta dal piede della landing ereditava lo
 * scorrimento e compariva a metà. Con "indietro" (POP) il browser rimette la posizione di prima;
 * con un'ancora (#sezione) ci pensa la pagina.
 */
export function ScrollToTop() {
  const { pathname, hash } = useLocation()
  const type = useNavigationType()
  useLayoutEffect(() => {
    if (type !== 'POP' && !hash) window.scrollTo({ top: 0, behavior: 'instant' })
  }, [pathname, hash, type])
  return null
}
