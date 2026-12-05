package com.l9_anagrams.repo;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.l9_anagrams.entity.PackSlot;

public interface PackSlotRepo extends JpaRepository<PackSlot, Long> {
    List<PackSlot> findByPackIdOrderBySlotNumberAsc(Long packId);
}
