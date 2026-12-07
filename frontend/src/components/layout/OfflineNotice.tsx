import { Logo } from '@/components/brand/Logo'
import { GoldButton } from '@/components/ui/GoldButton'
import { useOnline } from '@/hooks/useOnline'

/**
 * Senza rete (rev. 07/12, PWA): il gioco vive sul server, quindi sopra tutta l'app compare questa
 * schermata, fatta con i componenti del gioco (fondo, logo, titolo, pulsante d'oro). Sparisce da
 * sola quando la rete torna; «Riprova» ricarica la pagina. Sta alla radice, fuori da sessione e
 * navigazione: si vede anche se l'avvio non è riuscito. Il service worker, senza rete, apre l'app
 * dalla sua cache così questa schermata può comparire; `public/offline.html` resta solo per chi
 * non ha mai aperto il gioco su quel dispositivo.
 */
export function OfflineNotice() {
  const online = useOnline()
  if (online) return null
  return (
    <div
      role="alert"
      className="fixed inset-0 isolate z-[90] flex flex-col items-center justify-center gap-5 px-8 pt-safe pb-safe text-center"
    >
      {/* Fondo del gioco senza illustrazioni: senza rete un'immagine mai vista non c'è */}
      <div
        aria-hidden="true"
        className="absolute inset-0 -z-10 bg-scene-base bg-[radial-gradient(ellipse_at_50%_35%,rgba(217,185,124,0.10),transparent_60%)]"
      />
      <Logo height={52} />
      <h1 className="mt-4 text-text type-h1-m xl:type-h1">Sei offline</h1>
      <p className="max-w-sm text-text-soft type-body">
        Zodiax Arena ha bisogno della connessione: partite, carte e sfide stanno sul server. Appena
        torni in linea riprendi da dove eri.
      </p>
      <GoldButton hero size="l" onClick={() => window.location.reload()} className="mt-2 w-64">
        Riprova
      </GoldButton>
    </div>
  )
}
