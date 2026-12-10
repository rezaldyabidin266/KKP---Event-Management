package com.skyline.skatecross.modules.rundown.repository;

import com.skyline.skatecross.modules.rundown.entity.RundownReview;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RundownReviewRepository extends JpaRepository<RundownReview, Long> {
}