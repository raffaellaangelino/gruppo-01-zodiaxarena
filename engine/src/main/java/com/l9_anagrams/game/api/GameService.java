package com.l9_anagrams.game.api;

import com.l9_anagrams.game.engine.Game;
import com.l9_anagrams.game.model.GameInput;
import com.l9_anagrams.game.model.GameResult;
import org.springframework.stereotype.Service;

/** Una partita per richiesta: ogni chiamata crea una {@link Game} nuova. */
@Service
public class GameService {

	/**
	 * Con lo stesso seed e gli stessi mazzi la partita è identica: il backend può rigiocarla.
	 *
	 * @return l'esito, con il seed usato anche se non era nella richiesta
	 * @throws com.l9_anagrams.game.exception.IllegalDeckException 400 se uno dei due mazzi non è valido
	 */
	public GameResult playGame(GameInput gameInput) {
		return new Game(gameInput).play();
	}

}
