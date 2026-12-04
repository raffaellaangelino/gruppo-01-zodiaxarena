/** I testi delle Impostazioni e delle finestre dell'account. */
export const SETTINGS_COPY = {
  change: 'Cambia',
  cancel: 'Annulla',
  save: 'Salva',
  currentPassword: 'Password attuale',
  wrongPassword: 'La password non è corretta.',
  othersSignedOut: 'Per sicurezza sei uscito dagli altri dispositivi.',
  network: 'Non riusciamo a raggiungere il server. Controlla la connessione e riprova.',
  server: 'Qualcosa non ha funzionato da parte nostra. Riprova tra poco.',
  emailTitle: "Cambia l'email",
  emailText:
    'Ti serve per accedere e per recuperare la password. Conferma con la password attuale.',
  newEmail: 'Email nuova',
  sameEmail: "È già l'email del tuo account.",
  emailChanged: 'Email cambiata',
  passwordTitle: 'Cambia la password',
  passwordText: 'Scegli una password che non usi altrove.',
  newPassword: 'Password nuova',
  passwordChanged: 'Password cambiata',
  nicknameTitle: 'Cambia il nickname',
  nicknameText:
    'È il nome che vedono gli altri giocatori, nelle sfide, negli scambi e tra gli amici.',
  newNickname: 'Nickname',
  nicknameChanged: (nickname: string) => `Ora sei ${nickname}`,
}
