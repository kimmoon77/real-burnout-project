package com.realburn2.real2.repository;

import com.realburn2.real2.entity.DailyLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface DailyLogRepository extends JpaRepository<DailyLog, Long> {

    /** 로그인한 사람의 기록만 최신순으로, 추천 작품까지 한 번의 조회로 가져온다. */
    @Query("""
            select l from DailyLog l
            left join fetch l.recommendations r
            left join fetch r.content
            where l.member.username = :username
            order by l.id desc""")
    List<DailyLog> findAllOf(String username);

    /** 그래프에 쓸 최근 기록 */
    List<DailyLog> findByMemberUsernameAndCreatedAtGreaterThanEqualOrderById(String username, LocalDateTime from);

    /** 주인까지 함께 확인하므로 번호를 바꿔 넣어도 남의 기록은 찾을 수 없다. */
    @Query("""
            select l from DailyLog l
            left join fetch l.recommendations r
            left join fetch r.content
            where l.id = :id and l.member.username = :username""")
    Optional<DailyLog> findOneOf(Long id, String username);
}
