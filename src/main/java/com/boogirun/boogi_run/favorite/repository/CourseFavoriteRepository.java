package com.boogirun.boogi_run.favorite.repository;

import com.boogirun.boogi_run.favorite.entity.CourseFavorite;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CourseFavoriteRepository extends JpaRepository<CourseFavorite, Long> {

    boolean existsByUserIdAndSectionId(Long userId, String sectionId);

    void deleteByUserIdAndSectionId(Long userId, String sectionId);

    List<CourseFavorite> findByUserIdOrderByCreatedAtDesc(Long userId);
}
