import type { LoginFailure } from '@/features/auth/types'

/**
 * Testi degli errori dell'accesso: dicono cosa è successo e cosa fare.
 * L'errore delle credenziali è volutamente generico (non dice quale dei due è sbagliato).
 */
export const LOGIN_FAILURE_MESSAGES: Record<LoginFailure, string> = {
  credentials: 'Email o password non corretti. Riprova.',
  network: 'Non riusciamo a raggiungere il server. Controlla la connessione e riprova.',
  server: 'Qualcosa non ha funzionato da parte nostra. Riprova tra poco.',
}

/** Testi del recupero della password (tavole del recupero, riga dell'accesso). */
export const RESET_COPY = {
  forgotLink: 'Password dimenticata?',
  forgotTitle: 'Password dimenticata?',
  forgotText: "Scrivi l'email del tuo account: ti mandiamo un link per sceglierne una nuova.",
  send: 'Mandami il link',
  sending: 'Invio…',
  remembered: 'Te la ricordi?',
  login: 'Accedi',
  sentTitle: 'Controlla la posta',
  sentText: (email: string) =>
    `Se ${email} è l'email di un account, ti abbiamo mandato un link per scegliere una password nuova. Il link scade presto e si può usare una volta sola.`,
  sentHint: 'Non lo trovi? Guarda anche nella posta indesiderata.',
  resend: 'Rimanda il link',
  resendIn: (seconds: number) => `Rimanda tra ${seconds} s`,
  resent: 'Link mandato di nuovo.',
  backToLogin: "Torna all'accesso",
  newTitle: 'Scegli una password nuova',
  newText: 'Dopo il cambio esci da tutti i dispositivi: accedi di nuovo con la password nuova.',
  newLabel: 'Password nuova',
  save: 'Salva la password',
  saving: 'Salvataggio…',
  doneTitle: 'Password cambiata',
  doneText: 'Per sicurezza sei uscito da tutti i dispositivi. Accedi con la password nuova.',
  invalidTitle: 'Link scaduto',
  invalidText:
    'Il link per cambiare la password scade presto e si può usare una volta sola. Chiedine un altro: arriva in un attimo.',
  askAgain: 'Chiedi un altro link',
  /** 429 di POST /api/auth/password-reset: più di 5 richieste in 15 minuti dallo stesso indirizzo. */
  tooMany: 'Hai chiesto il link troppe volte. Aspetta qualche minuto e riprova.',
  network: 'Non riusciamo a raggiungere il server. Controlla la connessione e riprova.',
  server: 'Qualcosa non ha funzionato da parte nostra. Riprova tra poco.',
}
