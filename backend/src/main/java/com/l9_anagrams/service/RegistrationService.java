package com.l9_anagrams.service;

import java.time.LocalDate;

import com.l9_anagrams.auth.dto.AdminUserCreateRequestDto;
import com.l9_anagrams.auth.dto.NicknameAvailabilityResponseDto;
import com.l9_anagrams.auth.dto.RegisterRequestDto;
import com.l9_anagrams.auth.dto.RegistrationPreviewResponseDto;
import com.l9_anagrams.dto.PlayerResponseDto;
import com.l9_anagrams.enums.God;

public interface RegistrationService {
	RegistrationResult register(RegisterRequestDto request);

	RegistrationResult registerAdmin(AdminUserCreateRequestDto request);

	RegistrationPreviewResponseDto preview(LocalDate birthDate);

	NicknameAvailabilityResponseDto checkNicknameAvailability(String nickname);

	record RegistrationResult(PlayerResponseDto player, God proposedFaction, String email) {
	}
}