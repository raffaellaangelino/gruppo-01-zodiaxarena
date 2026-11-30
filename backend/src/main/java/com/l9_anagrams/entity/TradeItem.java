package com.l9_anagrams.entity;

import com.l9_anagrams.enums.TradeSide;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/** Una carta del catalogo con la sua quantità, su un lato dello scambio. */
@Entity
@Table(name = "trade_item")
@Getter
@Setter
public class TradeItem {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "trade_id", nullable = false)
	private Trade trade;

	/** Dal punto di vista del proposer. */
	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private TradeSide side;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "card_definition_id", nullable = false)
	private CardDefinition cardDefinition;

	@Column(nullable = false)
	private int quantity;
}
