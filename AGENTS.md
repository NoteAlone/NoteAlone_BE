# Note Alone 서버

AI 캐릭터와 나눈 대화를 일기로 남기고, 고른 일기와 주간 감정 리포트를 상담사에게 전달하는 마음 기록 앱의 백엔드.
Java 21, Spring Boot 4.1, Gradle, Spring Data JPA, PostgreSQL을 쓴다. 서버 하나로 배포하는 모놀리식 구조다.

## 명령어

```bash
docker compose up -d      # 로컬 DB 실행. 앱을 실행하기 전에 먼저 띄운다
./gradlew bootRun         # 앱 실행 (기본 프로필: local)
./gradlew spotlessApply   # 코드 형식 자동 수정
./gradlew build           # 형식 검사 + 컴파일 + 테스트. Docker가 켜져 있어야 한다
./gradlew test --tests '*DiaryServiceTest'   # 테스트 하나만 실행
```

Java 코드를 고쳤으면 `spotlessApply`를 실행하고 `build`가 통과하는지 확인한 뒤 작업을 마친다.

## 항상 지킬 규칙

- 일기와 대화 본문은 로그나 예외 메시지에 남기지 않는다. 정신건강과 관련된 민감 정보다. 로그에는 ID만 남긴다.
- API 키와 비밀번호를 커밋하지 않는다. 예외는 `application-local.yaml`과 `docker-compose.yml`에 있는 로컬 DB 비밀번호뿐이다.
- 다른 도메인의 repository와 Entity를 직접 쓰지 않는다. 그 도메인의 service를 호출한다. Enum은 쓸 수 있다.
- LLM, TTS 같은 외부 API는 인터페이스로만 호출한다. 도메인 코드에서 회사 SDK나 API를 직접 부르지 않는다.
- 외부 AI 호출은 DB 트랜잭션 밖에서 한다.
- `docs/architecture.md`의 "아직 정하지 않은 것"에 걸리는 작업은 임의로 정하지 말고 먼저 물어본다.

## 작업 전에 읽을 문서

- 새 도메인, 패키지, 클래스를 만들거나 외부 API, DB 테이블을 다룰 때: `docs/architecture.md`
- Java 코드를 작성하거나 고칠 때: `docs/convention.md`
- 이슈, 브랜치, 커밋, PR을 만들 때: `docs/git.md`

## 문서 갱신

- 작업이 `docs`나 이 파일의 내용과 달라지게 하면, 같은 PR에서 해당 문서도 고친다.
    - 패키지 구조, 의존 규칙, 기술 스택, 외부 API: `docs/architecture.md`
    - 코드 작성 규칙: `docs/convention.md`
    - 브랜치, 커밋, PR 규칙: `docs/git.md`
    - 실행 명령어, 항상 지킬 규칙: `AGENTS.md`
- `CLAUDE.md`는 이 파일을 불러오기만 한다. 공통 지침은 `CLAUDE.md`에 쓰지 않고 이 파일에 쓴다.
- 스킬은 `.agents/skills`에서 고친다. `.claude/skills`에는 그곳을 가리키는 심볼릭 링크만 둔다. 스킬에는 순서만 쓰고 규칙은 `docs`에 쓴다.
- 새 규칙은 임의로 만들지 않는다. 필요해 보이면 먼저 제안하고 확인을 받는다.
- 코드를 보면 알 수 있는 내용(클래스 목록, API 목록 등)은 적지 않는다.
- 작업을 마칠 때 고친 문서를 알린다. 없으면 없다고 말한다.
