package com.realburn2.real2.service;

import com.realburn2.real2.dto.AnalysisResponse.NewWork;
import com.realburn2.real2.entity.Content;
import com.realburn2.real2.entity.ContentType;
import com.realburn2.real2.repository.ContentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import java.util.Optional;

/** AI가 목록 밖에서 떠올린 작품을 확인하고, 정말 있는 작품만 DB에 남긴다. */
@Service
@RequiredArgsConstructor
public class WorkFinder {

    private final WorkSearchClient searchClient;
    private final ContentRepository contentRepository;

    /** 모양이 틀렸거나 검색에서 찾지 못한 작품은 비어 있는 값으로 돌려준다. */
    public Optional<Content> find(ContentType type, NewWork work) {
        if (work == null || !work.isValid()) return Optional.empty();

        Optional<Content> saved = contentRepository.findByTypeAndTitle(type, work.title());
        if (saved.isPresent()) return saved.filter(content -> sameCreator(content, work));
        if (!searchClient.exists(type, work)) return Optional.empty();
        try {
            return Optional.of(contentRepository.save(
                    Content.discovered(type, work.title(), work.creator(), work.situation())));
        } catch (DataIntegrityViolationException e) {
            // 그사이 다른 요청이 같은 작품을 먼저 넣었다.
            return contentRepository.findByTypeAndTitle(type, work.title())
                    .filter(content -> sameCreator(content, work));
        }
    }

    /** 제목만 같은 다른 작품에 엉뚱한 이유를 붙이지 않는다. */
    private static boolean sameCreator(Content content, NewWork work) {
        return WorkSearchClient.normalize(content.getCreator()).equals(WorkSearchClient.normalize(work.creator()));
    }
}
