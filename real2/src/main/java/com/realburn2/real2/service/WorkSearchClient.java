package com.realburn2.real2.service;

import com.realburn2.real2.dto.AnalysisResponse.NewWork;
import com.realburn2.real2.entity.ContentType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import java.net.http.HttpClient;
import java.text.Normalizer;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

/**
 * 작품이 정말 있는지 공개 검색 서비스에서 확인한다. 노래는 iTunes, 만화는 AniList, 게임은 Steam을 쓴다.
 * 작품 제목과 가수 이름만 보내고 일기는 보내지 않는다.
 */
@Component
public class WorkSearchClient {

    private static final Logger log = LoggerFactory.getLogger(WorkSearchClient.class);
    private static final String MANGA_QUERY = """
            query ($search: String) { Page(perPage: 5) { media(search: $search, type: MANGA) {
            title { romaji english native } synonyms } } }""";

    private final RestClient restClient;
    private final JsonMapper jsonMapper;
    private final String itunesUrl;
    private final String anilistUrl;
    private final String steamUrl;

    public WorkSearchClient(JsonMapper jsonMapper,
            @Value("${search.itunes-url}") String itunesUrl,
            @Value("${search.anilist-url}") String anilistUrl,
            @Value("${search.steam-url}") String steamUrl) {
        // 검색이 느려도 추천 전체가 오래 멈추지 않게 짧게 기다린다.
        var requestFactory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build());
        requestFactory.setReadTimeout(Duration.ofSeconds(3));
        this.restClient = RestClient.builder().requestFactory(requestFactory).build();
        this.jsonMapper = jsonMapper;
        this.itunesUrl = itunesUrl;
        this.anilistUrl = anilistUrl;
        this.steamUrl = steamUrl;
    }

    /** 확인하지 못했으면(검색 서비스가 멈춘 경우도) 없는 작품으로 본다. */
    public boolean exists(ContentType type, NewWork work) {
        try {
            return names(work.title(), work.englishTitle()).stream().anyMatch(title -> switch (type) {
                case SONG -> songExists(title, work);
                case MANGA -> mangaExists(title, work);
                case GAME -> gameExists(title, work);
            });
        } catch (RestClientException | JacksonException e) {
            log.warn("작품 검색 실패: {} {}", type, e.toString());
            return false;
        }
    }

    private boolean songExists(String title, NewWork work) {
        List<String> artists = names(work.creator(), work.englishCreator());
        String artist = title.equals(work.title()) ? artists.get(0) : artists.get(artists.size() - 1);
        byte[] body = restClient.get()
                // 한국 스토어는 노래를 찾아 주지 않아서 미국 스토어에서 찾는다. 한국 노래도 영어 이름으로 나온다.
                .uri(itunesUrl + "?term={term}&country=US&media=music&entity=song&limit=10", artist + " " + title)
                .retrieve().body(byte[].class);
        return read(body).path("results").valueStream()
                .anyMatch(song -> sameTitle(song.path("trackName"), work)
                        && artists.stream().anyMatch(name -> sameArtist(song.path("artistName"), name)));
    }

    private boolean mangaExists(String title, NewWork work) {
        byte[] body = restClient.post().uri(anilistUrl)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("query", MANGA_QUERY, "variables", Map.of("search", title)))
                .retrieve().body(byte[].class);
        return read(body).at("/data/Page/media").valueStream()
                .flatMap(manga -> Stream.concat(manga.path("title").valueStream(), manga.path("synonyms").valueStream()))
                .anyMatch(name -> sameTitle(name, work));
    }

    private boolean gameExists(String title, NewWork work) {
        byte[] body = restClient.get().uri(steamUrl + "?term={term}&l=english&cc=KR", title)
                .retrieve().body(byte[].class);
        return read(body).path("items").valueStream().anyMatch(game -> sameTitle(game.path("name"), work));
    }

    /** 글자 방식이 적혀 있지 않은 응답도 한글이 깨지지 않게 바이트 그대로 읽는다. */
    private JsonNode read(byte[] body) {
        return jsonMapper.readTree(body == null ? "{}".getBytes() : body);
    }

    private static List<String> names(String name, String englishName) {
        return Stream.of(name, englishName).filter(n -> n != null && !normalize(n).isEmpty()).distinct().toList();
    }

    private static boolean sameTitle(JsonNode found, NewWork work) {
        String title = normalize(found.asString("").replaceAll("[(\\[].*?[)\\]]", ""));
        return !title.isEmpty() && names(work.title(), work.englishTitle()).stream()
                .anyMatch(name -> normalize(name).equals(title));
    }

    /** "아이유(IU)"처럼 이름이 함께 적히거나 여러 가수가 적힌 경우도 같은 가수로 본다. */
    private static boolean sameArtist(JsonNode found, String artist) {
        return Stream.of(found.asString("").split("[,&()]|feat\\.")).map(WorkSearchClient::normalize)
                .anyMatch(normalize(artist)::equals);
    }

    /** 띄어쓰기, 기호, 대소문자가 달라도 같은 이름으로 본다. */
    static String normalize(String name) {
        return Normalizer.normalize(name, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}]", "");
    }
}
