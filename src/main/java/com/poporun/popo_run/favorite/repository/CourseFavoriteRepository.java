package com.poporun.popo_run.favorite.repository;

import com.poporun.popo_run.favorite.entity.CourseFavorite;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CourseFavoriteRepository extends JpaRepository<CourseFavorite, Long> {

    boolean existsByUserIdAndSectionId(Long userId, String sectionId);

    void deleteByUserIdAndSectionId(Long userId, String sectionId);

    void deleteByUserId(Long userId);

    List<CourseFavorite> findByUserIdOrderByCreatedAtDesc(Long userId);
}
