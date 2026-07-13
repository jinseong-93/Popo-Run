package com.boogirun.boogi_run.favorite.service;

import com.boogirun.boogi_run.common.exception.BusinessException;
import com.boogirun.boogi_run.common.exception.ErrorCode;
import com.boogirun.boogi_run.course.entity.Course;
import com.boogirun.boogi_run.course.repository.CourseRepository;
import com.boogirun.boogi_run.favorite.dto.FavoriteResponse;
import com.boogirun.boogi_run.favorite.entity.CourseFavorite;
import com.boogirun.boogi_run.favorite.repository.CourseFavoriteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FavoriteService {

    private final CourseFavoriteRepository courseFavoriteRepository;
    private final CourseRepository courseRepository;

    // 등록 — 이미 즐겨찾기한 구간이면 에러 없이 그대로 성공 (멱등)
    @Transactional
    public void addFavorite(Long userId, String sectionId) {
        if (!courseRepository.existsById(sectionId)) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        if (courseFavoriteRepository.existsByUserIdAndSectionId(userId, sectionId)) {
            return;
        }
        try {
            courseFavoriteRepository.save(CourseFavorite.builder()
                    .userId(userId)
                    .sectionId(sectionId)
                    .build());
        } catch (DataIntegrityViolationException e) {
            // 동시 요청으로 유니크 제약에 걸린 경우 — 이미 등록된 상태이므로 성공 처리
        }
    }

    // 해제 — 즐겨찾기가 없어도 에러 없이 성공 (멱등)
    @Transactional
    public void removeFavorite(Long userId, String sectionId) {
        courseFavoriteRepository.deleteByUserIdAndSectionId(userId, sectionId);
    }

    @Transactional(readOnly = true)
    public List<FavoriteResponse> getFavorites(Long userId) {
        List<CourseFavorite> favorites = courseFavoriteRepository.findByUserIdOrderByCreatedAtDesc(userId);
        List<String> sectionIds = favorites.stream().map(CourseFavorite::getSectionId).toList();
        Map<String, Course> courses = courseRepository.findAllById(sectionIds).stream()
                .collect(Collectors.toMap(Course::getSectionId, Function.identity()));
        return favorites.stream()
                .filter(favorite -> courses.containsKey(favorite.getSectionId()))
                .map(favorite -> FavoriteResponse.of(favorite, courses.get(favorite.getSectionId())))
                .toList();
    }
}
