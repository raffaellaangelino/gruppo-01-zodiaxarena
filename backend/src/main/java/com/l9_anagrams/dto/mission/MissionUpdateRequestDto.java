package com.l9_anagrams.dto.mission;

import java.time.LocalDate;

import com.fasterxml.jackson.annotation.JsonIgnore;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * PATCH di una missione: solo active, validFrom, validTo. Un campo assente resta com'è;
 * validFrom/validTo a null tolgono il limite. Obiettivo, ricompensa e tipo non si modificano:
 * si disattiva la missione e se ne crea una nuova.
 */
@Schema(description = "Only active, validFrom and validTo can change. A missing field is left unchanged; "
		+ "validFrom/validTo set to null remove the limit")
public class MissionUpdateRequestDto {
	@Schema(nullable = true)
	private Boolean active;
	@Schema(nullable = true)
	private LocalDate validFrom;
	@Schema(nullable = true, description = "Last valid day (inclusive)")
	private LocalDate validTo;

	@JsonIgnore
	private boolean validFromSet;
	@JsonIgnore
	private boolean validToSet;

	public Boolean getActive() {
		return active;
	}

	public void setActive(Boolean active) {
		this.active = active;
	}

	public LocalDate getValidFrom() {
		return validFrom;
	}

	public void setValidFrom(LocalDate validFrom) {
		this.validFrom = validFrom;
		this.validFromSet = true;
	}

	public LocalDate getValidTo() {
		return validTo;
	}

	public void setValidTo(LocalDate validTo) {
		this.validTo = validTo;
		this.validToSet = true;
	}

	@JsonIgnore
	public boolean isValidFromSet() {
		return validFromSet;
	}

	@JsonIgnore
	public boolean isValidToSet() {
		return validToSet;
	}
}
