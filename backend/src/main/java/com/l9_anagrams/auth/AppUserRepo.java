package com.l9_anagrams.auth;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.l9_anagrams.entity.AppUser;
import com.l9_anagrams.enums.Role;

public interface AppUserRepo extends JpaRepository<AppUser, Long> {

	public Optional<AppUser> findByEmail(String email);

	public boolean existsByEmail(String email);

	public boolean existsByEmailIgnoreCase(String email);

	/** Vero se esiste almeno un account con il ruolo indicato (bootstrap del primo admin). */
	public boolean existsByRole(Role role);
}