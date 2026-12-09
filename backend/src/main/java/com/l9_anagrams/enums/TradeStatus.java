package com.l9_anagrams.enums;

/** Ciclo di vita di uno scambio (contratto §9): PENDING, poi uno degli stati chiusi. */
public enum TradeStatus {
	PENDING,
	COMPLETED,
	DECLINED,
	WITHDRAWN,
	EXPIRED,
	INVALID
}
