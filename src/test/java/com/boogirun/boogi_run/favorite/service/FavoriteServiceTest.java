package com.boogirun.boogi_run.favorite.service;

import com.boogirun.boogi_run.common.exception.BusinessException;
import com.boogirun.boogi_run.common.exception.ErrorCode;
import com.boogirun.boogi_run.course.entity.Course;
import com.boogirun.boogi_run.course.repository.CourseRepository;
import com.boogirun.boogi_run.favorite.dto.FavoriteResponse;
import com.boogirun.boogi_run.favorite.entity.CourseFavorite;
import com.boogirun.boogi_run.favorite.repository.CourseFavoriteRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FavoriteServiceTest {

    @Mock
    private CourseFavoriteRepository courseFavoriteRepository;

    @Mock
    private CourseRepository courseRepository;

    @InjectMocks
    private FavoriteService favoriteService;

    private Course course(String sectionId) {
        Course course = Course.builder()
                .sectionId(sectionId)
                .courseName("1코스")
                .sectionName(sectionId + " 구간")
                .routeDetail("임랑 - (2.5km/50분) - 칠암")
                .difficulty("하")
                .imageUrl("https://example.com/img.jpg")
                .build();
        return course;
    }

    private CourseFavorite favorite(Long userId, String sectionId) {
        return CourseFavorite.builder().userId(userId).sectionId(sectionId).build();
    }

    @Test
    void 즐겨찾기를_등록한다() {
        when(courseRepository.existsById("1-1")).thenReturn(true);
        when(courseFavoriteRepository.existsByUserIdAndSectionId(1L, "1-1")).thenReturn(false);

        favoriteService.addFavorite(1L, "1-1");

        verify(courseFavoriteRepository).save(any(CourseFavorite.class));
    }

    @Test
    void 이미_등록된_구간이면_저장하지_않고_성공한다() {
        when(courseRepository.existsById("1-1")).thenReturn(true);
        when(courseFavoriteRepository.existsByUserIdAndSectionId(1L, "1-1")).thenReturn(true);

        favoriteService.addFavorite(1L, "1-1");

        verify(courseFavoriteRepository, never()).save(any(CourseFavorite.class));
    }

    @Test
    void 없는_구간이면_NOT_FOUND_예외가_발생한다() {
        when(courseRepository.existsById("9-9")).thenReturn(false);

        BusinessException e = assertThrows(BusinessException.class,
                () -> favoriteService.addFavorite(1L, "9-9"));

        assertEquals(ErrorCode.NOT_FOUND, e.getErrorCode());
    }

    @Test
    void 즐겨찾기를_해제한다() {
        favoriteService.removeFavorite(1L, "1-1");

        verify(courseFavoriteRepository).deleteByUserIdAndSectionId(1L, "1-1");
    }

    @Test
    void 내_즐겨찾기_목록을_코스_정보와_함께_반환한다() {
        CourseFavorite favorite = favorite(1L, "1-1");
        ReflectionTestUtils.setField(favorite, "createdAt", java.time.LocalDateTime.of(2026, 7, 13, 14, 0));
        when(courseFavoriteRepository.findByUserIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(favorite));
        when(courseRepository.findAllById(List.of("1-1"))).thenReturn(List.of(course("1-1")));

        List<FavoriteResponse> responses = favoriteService.getFavorites(1L);

        assertEquals(1, responses.size());
        assertEquals("1-1", responses.get(0).sectionId());
        assertEquals("1코스", responses.get(0).courseName());
        assertEquals("1-1 구간", responses.get(0).sectionName());
        assertEquals(java.time.LocalDateTime.of(2026, 7, 13, 14, 0), responses.get(0).createdAt());
    }

    @Test
    void 즐겨찾기가_없으면_빈_배열을_반환한다() {
        when(courseFavoriteRepository.findByUserIdOrderByCreatedAtDesc(1L)).thenReturn(List.of());
        when(courseRepository.findAllById(List.of())).thenReturn(List.of());

        List<FavoriteResponse> responses = favoriteService.getFavorites(1L);

        assertEquals(0, responses.size());
    }
}
