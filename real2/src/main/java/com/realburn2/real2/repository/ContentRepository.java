package com.realburn2.real2.repository;

import com.realburn2.real2.entity.Content;
import com.realburn2.real2.entity.ContentType;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ContentRepository extends JpaRepository<Content, Long> {

    Optional<Content> findByTypeAndTitle(ContentType type, String title);
}
