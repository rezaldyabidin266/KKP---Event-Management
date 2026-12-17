package com.skyline.skatecross.modules.rundown.repository;

import com.skyline.skatecross.modules.rundown.entity.Rundown;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RundownRepository extends JpaRepository<Rundown, Long> {
    Optional<Rundown> findFirstByEventIdOrderByIdDesc(Long eventId);
}