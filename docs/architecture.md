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
├─ auth              // 로그인, JWT
├─ chat              // AI 대화, 이전 이야기 기억
├─ diary             // 일기, 감정 태그, 캘린더
│  ├─ controller
│  ├─ service
│  ├─ repository
│  ├─ domain         // Entity, Enum
│  ├─ dto            // Request, Response
│  └─ code           // DiarySuccessCode, DiaryErrorCode, DiaryErrors
├─ report            // 주간 감정 리포트
├─ character         // 캐릭터 성장, 방 꾸미기, 보상
├─ counseling        // 상담소, 상담 일정, 회기 메모
├─ notification      // 푸시 알림
└─ ai                // 외부 AI 호출
   ├─ port           // LlmClient, TtsClient 같은 인터페이스
   └─ infra          // 회사별 구현체 (openai, elevenlabs)
```

다른 도메인도 `diary`와 같은 하위 구조로 만든다.

## 의존 규칙

- 도메인 안에서는 controller → service → repository 순서로만 호출한다.
- 다른 도메인의 데이터가 필요하면 그 도메인의 service를 호출한다. 예: `counseling`에서 일기 문장이 필요하면 `DiaryService`를 호출한다.
- 도메인끼리 서로 호출하지 않는다. `counseling → diary`는 되고 `diary → counseling`은 안 된다.
- `diary`는 다른 도메인을 모른다. 캐릭터 성장과 기억 갱신은 일기 저장 이벤트를 받아서 처리한다.
- `global`에는 두 도메인 이상이 쓰는 코드만 넣는다.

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
- S3와 FCM도 같은 방식으로 `FileStorage`, `PushSender` 인터페이스를 둔다. DB는 JPA가 이 역할을 하므로 따로 감싸지 않는다.

## AI 응답

- AI API 키는 서버에만 둔다. 앱은 우리 서버만 호출한다.
- AI 답변은 SSE로 만들어지는 대로 보낸다.
- AI를 호출하는 메서드 전체를 `@Transactional`로 묶지 않는다. 답변이 끝날 때까지 DB 연결을 붙잡게 된다. 같은 이유로 `spring.jpa.open-in-view`는 `false`로 유지한다.

## DB

- PostgreSQL을 쓴다.
- 스키마 변경은 Flyway로 관리하기로 했지만 아직 넣지 않았다. 그전까지 로컬은 `ddl-auto: update`로 동작한다.
- Flyway를 넣은 뒤에는 아래 규칙을 따른다.
  - `src/main/resources/db/migration`에 `V1__create_diary.sql` 같은 SQL 파일을 추가한다.
  - 이미 적용된 파일은 고치지 않고 새 버전 파일을 만든다.
  - `ddl-auto`는 `validate`로 둔다.
  - PR을 합치기 전에 버전 번호가 겹치지 않는지 확인한다.

## 상담사와 공유

상담실에서 직접 보여주기와 기기 공유만 지원하며 앱에서 처리한다. 서버는 사용자가 고른 문장과 리포트만 내려준다. 공유 링크나 상담사용 웹 페이지는 만들지 않는다.

## 아직 정하지 않은 것

정해지면 이 목록에서 지우고 위 내용에 반영한다.

- STT 방식: 유료 API 또는 기기 내장. 정해지기 전에는 `SttClient`를 만들지 않는다.
- 로그인 수단: 카카오와 iOS 로그인을 고려 중이다.
- LLM과 TTS 제품: OpenAI와 ElevenLabs가 후보다.
- 주간 리포트와 푸시 알림 스케줄러를 같은 서버에서 돌릴지
- 대화에서 자해 신호가 보일 때의 감지 방법과 안내 문구: 109 상담전화 안내를 계획 중이고, 문구는 기획과 논의해야 한다.
