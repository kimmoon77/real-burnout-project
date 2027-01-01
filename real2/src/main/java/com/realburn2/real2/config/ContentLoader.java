package com.realburn2.real2.config;

import com.realburn2.real2.entity.Content;
import com.realburn2.real2.repository.ContentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;
import java.io.IOException;

/**
 * 서버를 켤 때 contents.json의 추천 작품을 DB에 넣는다. 이미 있는 작품은 설명만 새것으로 바꾼다.
 * DB마다 문법이 다른 SQL을 쓰지 않으므로 MySQL과 PostgreSQL에서 똑같이 동작한다.
 */
@Component
@RequiredArgsConstructor
public class ContentLoader implements ApplicationRunner {

    private final ContentRepository contentRepository;
    private final JsonMapper jsonMapper;

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws IOException {
        try (var file = new ClassPathResource("contents.json").getInputStream()) {
            for (Content content : jsonMapper.readValue(file, Content[].class)) {
                contentRepository.findByTypeAndTitle(content.getType(), content.getTitle())
                        .ifPresentOrElse(saved -> saved.update(content), () -> contentRepository.save(content));
            }
        }
    }
}
