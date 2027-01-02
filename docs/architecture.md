# 아키텍처

모놀리식 서버 하나를 도메인별 패키지로 나누고, 도메인 안은 레이어드로 구성한다.

## 패키지 구조

목표 구조다. 패키지는 필요할 때 만들고, 빈 패키지를 미리 만들지 않는다.

```
com.notealone
├─ global            // 여러 도메인이 같이 쓰는 코드
│  ├─ config         // Security, Swagger, JPA 설정
│  ├─ code           // 공통 성공·에러 코드
│  ├─ exception      // 공통 예외, 전역 예외 처리
│  └─ response       // 공통 응답
├─ auth              // 유저·상담사 로그인, 전화번호 인증, 약관 동의, 프로필, 탈퇴
├─ chat              // AI 대화(채팅·음성), 기억, 위험한 말 대응
├─ diary             // 일기 초안·저장, 감정 태그
│  ├─ controller
│  ├─ service
│  ├─ repository
│  ├─ domain         // Entity, Enum
│  ├─ dto            // Request, Response
│  └─ code           // DiarySuccessCode, DiaryErrorCode, DiaryErrors
├─ report            // 주간 감정 리포트
├─ counselor         // 상담사 소개, 전문 분야, 예약 가능한 시간
├─ counseling        // 비대면 예약, 병원 일정, 상담 기록, 자료 전달, 후기
├─ notification      // 푸시·문자 발송, 알림 설정, 발송 기록
└─ ai                // 외부 AI 호출
   ├─ port           // LlmClient, TtsClient 같은 인터페이스
   └─ infra          // 회사별 구현체 (openai, elevenlabs)
```

다른 도메인도 `diary`와 같은 하위 구조로 만든다.

`share`와 `character` 패키지는 만들지 않는다. 자료 전달은 `counseling`이 맡고, 캐릭터 성장과 방 꾸미기는 지금 기능명세서에 없다.

## 의존 규칙

- 도메인 안에서는 controller → service → repository 순서로만 호출한다.
- `domain`은 controller, service, repository, dto와 Spring 웹 타입(`org.springframework.http`, `org.springframework.web`)을 참조하지 않는다.
- 다른 도메인의 데이터가 필요하면 그 도메인의 service를 호출한다. 예: `counseling`에서 상담사에게 보여 줄 일기가 필요하면 `DiaryService`를 호출한다.
- 다른 도메인의 Entity를 직접 쓰지 않는다. 다른 도메인의 `domain` 패키지에서는 Enum만 쓸 수 있다. service는 다른 도메인에 Entity 대신 DTO나 ID를 넘긴다.
- 도메인끼리 서로 호출하지 않는다. `counseling → diary`는 되고 `diary → counseling`은 안 된다.
- `diary`는 다른 도메인을 모른다. 기억 갱신은 일기 저장·삭제 이벤트를, 상담 자료 정리는 삭제 직전 이벤트를 같은 트랜잭션에서 받아 처리한다. 상담 중이라 지울 수 없으면 `counseling`이 예외를 던져 삭제를 되돌린다.
- `global`에는 두 도메인 이상이 쓰는 코드만 넣는다.
- 호출 순서, `domain`의 참조, 다른 도메인의 repository와 Entity 사용, 도메인 사이의 순환, `diary`의 다른 도메인 사용, `ai/infra` 직접 사용은 `ArchitectureTest`가 검사한다. 규칙을 통과시키려고 테스트를 지우거나 예외를 추가하지 않는다. 규칙을 바꾸기로 했으면 이 문서와 테스트를 함께 고친다.

## 외부 API 분리 (포트-어댑터)

service는 인터페이스(`ai/port`)만 보고, 회사별 호출 코드는 구현체(`ai/infra`)에 둔다. 회사를 바꿀 때 service를 고치지 않기 위해서다.

```java
public interface TtsClient {
    // 음성이 만들어지는 대로 조각을 넘긴다
    void synthesize(String text, VoiceType voice, Consumer<byte[]> onChunk);
}

@Component
@ConditionalOnProperty(name = "ai.tts.provider", havingValue = "elevenlabs")
public class ElevenLabsTtsClient implements TtsClient {
    // ElevenLabs 스트리밍 호출
}
```

- 구현체는 `ai.tts.provider` 같은 설정값으로 고른다.
- 회사 용어를 인터페이스에 넣지 않는다. ElevenLabs의 `voiceId` 대신 우리 `VoiceType`을 받고, 변환은 구현체가 한다.
- 외부 에러는 구현체 안에서 우리 예외로 바꾼다. 타임아웃, 재시도, API 키 설정도 구현체에 둔다.
- 테스트에는 가짜 구현체를 쓴다. 테스트에서 실제 유료 API를 호출하지 않는다.
- S3, FCM, 문자도 같은 방식으로 `FileStorage`, `PushSender`, `SmsSender` 인터페이스를 둔다. DB는 JPA가 이 역할을 하므로 따로 감싸지 않는다.

## AI 응답

- AI API 키는 서버에만 둔다. 앱은 우리 서버만 호출한다.
- AI 답변은 SSE로 만들어지는 대로 보낸다.
- AI를 호출하는 메서드 전체를 `@Transactional`로 묶지 않는다. 답변이 끝날 때까지 DB 연결을 붙잡게 된다. 같은 이유로 `spring.jpa.open-in-view`는 `false`로 유지한다.

## DB

- PostgreSQL을 쓴다.
- 스키마 변경은 Flyway로만 한다. 앱이 시작할 때 아직 적용하지 않은 SQL을 실행하고, 그다음 Hibernate가 Entity와 테이블이 맞는지 검사한다(`ddl-auto: validate`).
- Entity를 추가하거나 바꾸면 같은 PR에 `src/main/resources/db/migration/V1__create_diary.sql` 같은 SQL 파일을 추가한다.
- 이미 적용된 파일은 고치지 않고 새 버전 파일을 만든다.
- 머지하기 직전에 내 SQL 파일의 버전이 `develop`에 있는 가장 큰 버전보다 큰지 확인한다. 아니면 번호를 맨 뒤로 바꾼다. 더 큰 버전이 이미 적용된 DB에 작은 버전이 나중에 들어오면 앱이 시작되지 않는다.
- DB를 바꾸는 핫픽스를 배포했으면 `develop`에 합칠 때 아직 배포하지 않은 SQL 파일의 번호를 기존 순서대로 핫픽스보다 뒤로 바꾼다. 바꾸기 전 번호를 이미 적용한 로컬 DB는 초기화한다.

## 배포

- `main`에 push되면 `.github/workflows/cd.yml`이 테스트, Docker 이미지 생성(GHCR), EC2 배포를 한다.
- EC2 한 대에서 Nginx와 앱을 Docker로 띄우고 DB는 RDS를 쓴다. 설정은 `deploy/`에 있고, EC2에서 직접 고치면 다음 배포 때 덮어쓴다.
- 비밀번호 같은 값은 EC2의 `~/notealone/.env`에만 둔다. 새 환경 변수가 필요한 코드는 `.env`에 값을 넣은 뒤 배포한다.
- 헬스체크에 실패하면 이전 이미지로 되돌린다. DB는 되돌리지 않으므로 컬럼 삭제나 이름 변경은 그 컬럼을 쓰지 않는 버전을 배포한 다음에 한다.
- 저장소가 공개라 Actions 로그도 공개된다. 배포 중에 앱 로그를 출력하지 않는다.

## 도메인 규칙

기능명세서와 정책에서 정한 규칙 중 여러 곳에 영향을 주는 것만 적는다. 명세와 다르면 명세를 따르고 이 문서를 고친다.

### 날짜
- 하루는 새벽 4시에 바뀐다. 날짜 계산은 `global`의 코드 하나만 쓰고, 대화와 일기에는 계산한 날짜(`service_date`)를 저장한다.
- 대화 도중에 새벽 4시가 지나면 대화를 시작한 날로 저장한다.
- 일기는 하루 한 편이다. (user_id, service_date) 유니크 키로 막는다.

### 회원
- 유저에게 이름과 전화번호만 받는다. 닉네임은 없고 캐릭터는 이름으로 부른다.
- 유저와 상담사는 같은 앱을 쓴다. 토큰의 역할(`USER`, `COUNSELOR`)로 API를 나눈다.
- 상담사 가입 API는 만들지 않는다. 팀이 등록한 번호만 문자 인증으로 로그인한다.

### 위험한 말
- 채팅, 음성, 직접 쓴 일기에서 위험한 말이 나오면 응답에 109 안내 신호를 담는다. 대화나 저장을 막지 않는다.
- LLM 답변에만 맡기지 않고 서버가 따로 판단한다. 답변이 실패해도 안내할 수 있어야 한다.

### 상담 예약과 전화
- 한 칸에 유효한 예약은 하나다. DB 제약으로 막고, 조건은 확정 직전에 다시 확인한다.
- 취소하거나 바꾼 예약의 원래 칸은 다시 열지 않는다. 상담사가 직접 연다.
- 전화는 상담사가 유저에게 건다. 유저 API 응답에 상담사 번호를 넣지 않는다.
- 유저 이름과 전화번호는 상담이 끝나고 24시간 뒤부터 상담사 응답에서 뺀다. 유저가 탈퇴하면 바로 뺀다.

### 상담사에게 자료 전달
- 일기 전체와 주간 리포트를 앱 안에서 보낸다. 공유 링크나 상담사용 웹 페이지는 만들지 않는다. 병원 일정은 화면으로 보여 주기만 하고 전달 기록을 남기지 않는다.
- 보내기는 상담 시작 전까지, 취소와 교체는 상담 시작 전이면서 읽기 전만 가능하다.
- 상담사 API는 역할만 보지 않고 자기 예약인지, 예약 상태, 볼 수 있는 기간(상담 종료 24시간 뒤까지)을 조회할 때마다 확인한다.
- 상담사가 읽은 일기를 유저가 지우면 상담사 쪽에는 복사본을 남기고, 볼 수 있는 기간이 끝나면 완전히 지운다.

### 알림
- 잠금 화면에 보이는 문구에 대화, 일기, 감정, 상담 내용을 넣지 않는다. "상담"이라는 말과 상담사 이름도 넣지 않는다.
- 같은 알림을 두 번 보내지 않도록 발송 기록에 유니크 키를 둔다.

## 아직 정하지 않은 것

정해지면 이 목록에서 지우고 위 내용에 반영한다.

- STT 방식: 유료 API 또는 기기 내장. 정해지기 전에는 `SttClient`를 만들지 않는다.
- 기종을 바꾼 유저의 로그인: 안드로이드는 구글, iOS는 Apple로만 로그인한다. 가입한 뒤 다른 기종으로 바꿨을 때는 기획이 정하지 않았다.
- 음성 대화 연결 방식: 전화처럼 이어지는 대화로 간다. STT·LLM·TTS를 이어 붙일지 실시간 음성 모델을 쓸지는 지연과 비용을 재 보고 정한다.
- 문자 업체
- 상담사 자격 확인 방법과, 팀이 상담사 등록·취소 처리·후기 검토에 쓸 도구
- 유저에게 보이는 상담사 발신 번호를 숨길지
- LLM과 TTS 제품: OpenAI와 ElevenLabs가 후보다.
- 주간 리포트와 푸시 알림 스케줄러를 같은 서버에서 돌릴지
- 어떤 말을 위험한 말로 볼지: 기획이 12월 28일 주 상담사 인터뷰 뒤에 정한다. 감지 방법도 그 뒤에 정한다.
- 약관과 동의 항목의 실제 문구
