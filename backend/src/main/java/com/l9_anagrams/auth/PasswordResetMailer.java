package com.l9_anagrams.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import com.l9_anagrams.auth.config.PasswordResetProperties;

/**
 * Invia l'email di recupero password via SMTP ({@code spring.mail.*}: in sviluppo Mailpit).
 *
 * <p>
 * Asincrono: la risposta di {@code POST /password-reset} non deve durare di più quando l'email esiste.
 */
@Component
public class PasswordResetMailer {
	private static final Logger log = LoggerFactory.getLogger(PasswordResetMailer.class);

	private final JavaMailSender mailSender;
	private final PasswordResetProperties props;

	public PasswordResetMailer(JavaMailSender mailSender, PasswordResetProperties props) {
		this.mailSender = mailSender;
		this.props = props;
	}

	/**
	 * Un errore di invio finisce solo nel log: la risposta non deve rivelare se l'email esiste.
	 *
	 * @param token il token in chiaro, che finisce nel link; nel DB c'è solo il suo hash
	 */
	@Async
	public void send(String to, String token) {
		SimpleMailMessage message = new SimpleMailMessage();
		message.setFrom(props.from());
		message.setTo(to);
		message.setSubject("Zodiax Arena · Recupero della password");
		message.setText("""
				Ciao,

				abbiamo ricevuto una richiesta di recupero della password per il tuo account Zodiax Arena.
				Per sceglierne una nuova apri questo link (vale %d minuti e si può usare una sola volta):

				%s

				Se non hai chiesto tu il recupero, ignora questa email: la password resta quella di prima.
				""".formatted(props.ttl().toMinutes(), props.resetLink(token)));
		try {
			mailSender.send(message);
		} catch (MailException e) {
			// non si propaga: la risposta non deve rivelare se l'email esiste
			log.error("Invio dell'email di recupero password non riuscito", e);
		}
	}
}
