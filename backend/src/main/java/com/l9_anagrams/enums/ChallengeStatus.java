package com.l9_anagrams.enums;

/** Ciclo di vita di una sfida: PENDING, poi PLAYED o uno degli stati chiusi. */
public enum ChallengeStatus {
	PENDING,
	PLAYED,
	DECLINED,
	WITHDRAWN,
	EXPIRED,
	/** Previsto dal contratto, non ancora usato. */
	CANCELLED
}
