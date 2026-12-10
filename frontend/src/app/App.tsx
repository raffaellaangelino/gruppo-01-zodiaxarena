import { QueryClientProvider } from '@tanstack/react-query'
import { BrowserRouter } from 'react-router'
import { AppRoutes } from '@/app/AppRoutes'
import { queryClient } from '@/app/queryClient'
import { ScrollToTop } from '@/app/ScrollToTop'
import { CanonicalUrl } from '@/app/seo'
import { OfflineNotice } from '@/components/layout/OfflineNotice'
import { RotateNotice } from '@/components/layout/RotateNotice'
import { ToastProvider } from '@/components/overlay/Toaster'
import { AuthProvider } from '@/features/auth/AuthProvider'
import { HomeBackdrop } from '@/features/home/components/HomeBackdrop'
import { readToken } from '@/features/auth/tokenStorage'
import { setTokenProvider } from '@/lib/http'

// Ogni chiamata alle API legge il token della sessione da qui, già prima del primo disegno.
setTokenProvider(readToken)

/**
 * Radice dell'applicazione: i provider condivisi (dati del server, sessione, navigazione,
 * avvisi a comparsa) e le pagine.
 */
export function App() {
  return (
    <>
      <QueryClientProvider client={queryClient}>
        <AuthProvider>
          <BrowserRouter>
            <ScrollToTop />
            <CanonicalUrl />
            <ToastProvider>
              <HomeBackdrop />
              <AppRoutes />
            </ToastProvider>
            <RotateNotice />
          </BrowserRouter>
        </AuthProvider>
      </QueryClientProvider>
      <OfflineNotice />
    </>
  )
}
