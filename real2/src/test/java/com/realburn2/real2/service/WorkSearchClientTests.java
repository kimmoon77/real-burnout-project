package com.realburn2.real2.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.realburn2.real2.dto.AnalysisResponse.NewWork;
import com.realburn2.real2.entity.ContentType;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

/** 진짜 검색 서비스 대신 이 컴퓨터에 띄운 가짜 서버가 답한다. */
class WorkSearchClientTests {

    private HttpServer server;
    private WorkSearchClient client;
    private String body;
    private int status = 200;
    private String query;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/", exchange -> {
            query = exchange.getRequestURI().getQuery();
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
        String url = "http://localhost:" + server.getAddress().getPort() + "/";
        client = new WorkSearchClient(JsonMapper.builder().build(), url, url, url);
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    private static NewWork work(String title, String creator, String englishTitle, String englishCreator) {
        return new NewWork(title, creator, englishTitle, englishCreator, "상황", "이유");
    }

    @Test
    void 노래는_제목과_가수가_모두_맞아야_한다() {
        body = """
                {"results":[{"trackName":"Through the Night (밤편지)","artistName":"IU"}]}""";

        assertThat(client.exists(ContentType.SONG, work("밤편지", "아이유", "Through the Night", "IU"))).isTrue();
        assertThat(client.exists(ContentType.SONG, work("밤편지", "다른 가수", "Through the Night", null))).isFalse();
        assertThat(client.exists(ContentType.SONG, work("밤", "아이유", null, "IU"))).isFalse();
        assertThat(query).contains("term=아이유 밤");
    }

    @Test
    void 만화는_여러_나라_제목과_별명에서_찾는다() {
        body = """
                {"data":{"Page":{"media":[{"title":{"romaji":"Yotsuba to!","english":"Yotsuba&!","native":null},
                "synonyms":["요츠바랑!"]}]}}}""";

        assertThat(client.exists(ContentType.MANGA, work("요츠바랑", "아즈마 키요히코", null, null))).isTrue();
        assertThat(client.exists(ContentType.MANGA, work("없는 만화", "아무개", "No Such Manga", null))).isFalse();
    }

    @Test
    void 게임은_Steam의_이름과_비교한다() {
        body = """
                {"total":1,"items":[{"type":"app","name":"A Short Hike","id":1055540}]}""";

        assertThat(client.exists(ContentType.GAME, work("어 쇼트 하이크", "adamgryu", "A Short Hike", null))).isTrue();
        assertThat(client.exists(ContentType.GAME, work("쇼트", "adamgryu", "Short", null))).isFalse();
    }

    @Test
    void 검색_서비스가_고장_나면_없는_작품으로_본다() {
        body = "오류";
        status = 500;
        assertThat(client.exists(ContentType.GAME, work("게임", "회사", null, null))).isFalse();
        status = 200;
        assertThat(client.exists(ContentType.GAME, work("게임", "회사", null, null))).isFalse();
    }
}
