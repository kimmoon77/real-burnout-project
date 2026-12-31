package com.realburn2.real2.repository;

import com.realburn2.real2.entity.DailyLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DailyLogRepository extends JpaRepository<DailyLog, Long> {

    /** 로그인한 사람의 기록만 최신순으로 가져온다. */
    List<DailyLog> findByMemberUsernameOrderByIdDesc(String username);
}
