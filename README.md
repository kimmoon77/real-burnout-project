# REAL BURNOUT

하루를 적으면 AI가 일기와 닮은 상황의 노래, 만화, 게임을 골라 주는 웹 서비스입니다.
"오늘의 당신에게 필요한 노래"를 바로 들려주고, 꾸준히 쓰면 잠, 일과 공부, 스트레스의 흐름을 보여 줍니다.

## 주요 기능
- 가입과 로그인. 기록은 쓴 사람만 볼 수 있습니다.
- 글이나 말로 하루를 적기 (말로 적기는 음성 인식을 지원하는 브라우저에서만 나타납니다)
- 일기와 비슷한 상황을 다루는 작품 추천과 이유, 노래 바로 재생
- 최근 2주 그래프와 한 줄 평가

## 만든 방법
Java 17, Spring Boot 4 (Web MVC, Data JPA, Security, Validation), PostgreSQL 또는 MySQL, HTML/CSS/JavaScript, OpenAI API

| 표 | 담는 것 |
|---|---|
| `members` | 아이디와 비밀번호 해시(BCrypt) |
| `daily_logs` | 하루 기록과 분석 결과 |
| `contents` | AI에게 참고로 보여 주는 작품 36개(`contents.json`)와, AI가 찾고 서버가 확인한 작품 |
| `daily_log_recommendations` | 기록마다 추천한 작품과 이유 |

- 작품 36개는 참고 목록입니다. AI는 이 목록 밖의 작품도 추천할 수 있습니다.
- **AI가 지어낸 작품을 막으려고** 목록 밖의 작품은 공개 검색 서비스(노래 iTunes, 만화 AniList, 게임 Steam)에서 이름을 확인합니다. 찾지 못하거나 검색이 안 되면 목록에서 함께 고른 작품을 보여 줍니다.
- 한 줄 평가는 최근 7일과 그 앞 7일을 비교해 서버가 직접 계산합니다. AI를 부르지 않습니다.
- 비밀번호와 API 키는 환경 변수로만 받습니다.
- DB마다 문법이 다른 SQL을 쓰지 않아 `DB_URL`만 바꾸면 PostgreSQL과 MySQL 어느 쪽에서도 돌아갑니다.

## 실행
Docker가 있으면 `real2` 폴더에서 다음을 실행합니다.

```bash
cp .env.example .env      # 비밀 값을 적을 파일을 만든다. 만든 뒤 값을 채운다
docker compose up -d --build   # PostgreSQL과 앱을 함께 켠다
```

브라우저에서 <http://localhost:8080>을 엽니다.

테스트는 `./mvnw test`로 돌립니다. 메모리 DB를 쓰므로 PostgreSQL과 API 키가 필요 없습니다.

## 참고
전문 상담이나 진단을 대신하지 않습니다. 일기 내용은 분석을 위해 OpenAI로 전송되고, 검색 서비스에는 작품 제목과 만든 사람만 보냅니다. 말로 적기를 쓰면 음성이 브라우저 회사의 서버에서 글자로 바뀔 수 있습니다.
