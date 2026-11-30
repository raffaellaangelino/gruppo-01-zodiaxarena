package com.l9_anagrams.entity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.l9_anagrams.enums.TradeInvalidReason;
import com.l9_anagrams.enums.TradeSide;
import com.l9_anagrams.enums.TradeStatus;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/**
 * Proposta di scambio tra due giocatori (contratto §9).
 * Salva solo carte del catalogo e quantità (TradeItem), mai le singole copie:
 * quali PlayerCard passano di mano lo decide il service al momento dell'accettazione.
 */
@Entity
@Table(name = "trade", indexes = {
		@Index(name = "idx_trade_proposer", columnList = "proposer_id"),
		@Index(name = "idx_trade_recipient", columnList = "recipient_id") })
@Getter
@Setter
public class Trade {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "proposer_id", nullable = false)
	private Player proposer;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "recipient_id", nullable = false)
	private Player recipient;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private TradeStatus status;

	@Column(nullable = false)
	private LocalDateTime createdAt;

	// TODO Q-12: scadenza degli scambi (proposta 7 giorni); per ora sempre null
	private LocalDateTime expiresAt;

	private LocalDateTime respondedAt;

	/** Valorizzato solo quando status = INVALID. */
	@Enumerated(EnumType.STRING)
	private TradeInvalidReason invalidReason;

	@Version
	private Long version;

	// Le righe nascono e muoiono con lo scambio
	@OneToMany(mappedBy = "trade", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("id")
	private List<TradeItem> items = new ArrayList<>();

	public void addItem(TradeSide side, CardDefinition cardDefinition, int quantity) {
		TradeItem item = new TradeItem();
		item.setTrade(this);
		item.setSide(side);
		item.setCardDefinition(cardDefinition);
		item.setQuantity(quantity);
		items.add(item);
	}

	public List<TradeItem> itemsOf(TradeSide side) {
		return items.stream().filter(item -> item.getSide() == side).toList();
	}
}
