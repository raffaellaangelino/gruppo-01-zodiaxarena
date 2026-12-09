package com.l9_anagrams.repo;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.l9_anagrams.entity.PackStarOdds;

public interface PackStarOddsRepo extends JpaRepository<PackStarOdds, Long> {
    List<PackStarOdds> findByPackId(Long packId);
}
