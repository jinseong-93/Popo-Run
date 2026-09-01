package com.poporun.popo_run.apilog.repository;

import com.poporun.popo_run.apilog.entity.ApiCallLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

public interface ApiCallLogRepository extends JpaRepository<ApiCallLog, String> {

    /**
     * 보관기간이 지난 이력을 지운다.
     *
     * <p>파생 쿼리({@code deleteByRequestTimeBefore})는 대상 엔티티를 전부 조회한 뒤 한 건씩 지워
     * 수만 건에서 메모리·시간을 크게 잡아먹는다. 벌크 삭제로 한 번에 처리한다.
     */
    @Modifying
    @Query("DELETE FROM ApiCallLog l WHERE l.requestTime < :threshold")
    int deleteOlderThan(@Param("threshold") LocalDateTime threshold);
}
