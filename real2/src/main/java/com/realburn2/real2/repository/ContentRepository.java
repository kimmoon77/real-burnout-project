package com.realburn2.real2.repository;

import com.realburn2.real2.entity.Content;
import com.realburn2.real2.entity.ContentType;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ContentRepository extends JpaRepository<Content, Long> {

    /** AI에게 참고로 보여 줄, 직접 고른 작품 */
    List<Content> findByDiscoveredFalseOrderById();

    Optional<Content> findByTypeAndTitle(ContentType type, String title);
}
