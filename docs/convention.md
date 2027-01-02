# 코드 컨벤션

형식은 google-java-format의 AOSP 스타일을 Spotless로 맞춘다. 들여쓰기, 줄바꿈, 공백, import 순서는 `./gradlew spotlessApply`가 고치므로 여기에 적지 않는다. 아래는 Spotless가 고쳐주지 않아 직접 지켜야 하는 규칙이다.

## 네이밍

| 대상 | 규칙 | 예시 |
| --- | --- | --- |
| 패키지 | 소문자만, `_` 금지 | `com.notealone.diary` |
| 클래스 | UpperCamelCase, 명사 | `DiaryService` |
| 인터페이스 | UpperCamelCase, 명사 또는 형용사 | `DiaryRepository`, `Readable` |
| 메서드 | lowerCamelCase, 동사로 시작 | `createDiary()` |
| 변수, 파라미터 | lowerCamelCase | `memberId` |
| 상수 (`static final`) | 대문자 + `_` | `MAX_TITLE_LENGTH` |
| 테스트 클래스 | `Test`로 끝남 | `DiaryServiceTest` |

- 식별자에는 영문, 숫자, `_`만 쓴다. `_`는 상수에서만 쓴다. 테스트 메서드명은 예외다.
- 한글 발음을 영어로 옮기지 않는다. `ilgi`가 아니라 `diary`로 쓴다.
- 약어도 첫 글자만 대문자로 쓴다. `HTTPAPIURL`이 아니라 `HttpApiUrl`로 쓴다.
- 1글자 변수명은 반복문 인덱스와 람다 파라미터에만 쓴다.

## 선언

- 파일 하나에 최상위 클래스는 하나만 둔다.
- 선언문 하나에 변수 하나만 선언한다. `int a, b;`처럼 쓰지 않는다.
- 배열 대괄호는 타입 뒤에 쓴다. 예: `String[] names`
- `long` 리터럴에는 대문자 `L`을 붙인다. 예: `0L`

## 제어문과 import

- `if`, `for`, `while`은 본문이 한 줄이어도 중괄호를 쓴다.
- 와일드카드(`*`) import를 쓰지 않는다.

## 응답

- 컨트롤러는 `BaseResponse.success(DiarySuccessCode.DIARY_CREATED, data)`를 그대로 반환한다. `ResponseEntity`를 직접 만들지 않는다.
- Entity를 반환하지 않고 Response DTO로 바꾼다. 목록은 `PageResponse.from(page)`로 감싼다. 페이지 번호는 요청과 응답 모두 1부터 시작한다.
- 성공 상태는 생성만 `201`, 나머지는 `200`이다.
- 성공 응답의 `code`는 HTTP 상태 숫자, 실패 응답의 `code`는 `ErrorCode` Enum에 문자열로 적은 에러 이름이다. 예: `DIARY_NOT_FOUND("DIARY_NOT_FOUND", HttpStatus.NOT_FOUND, "존재하지 않는 일기입니다.")`
- 앱에 한번 나간 에러 `code` 값은 바꾸거나 다른 뜻으로 다시 쓰지 않는다. 업데이트하지 않은 앱이 그 값으로 에러를 구분한다. Enum 상수 이름은 바꿔도 된다.
- 에러 `code` 값은 도메인이 달라도 겹치면 안 된다. 겹치면 `ErrorCodeTest`가 실패한다.

## 예외

- 비즈니스 예외는 `BusinessException` 하나만 쓴다. 도메인별 예외 클래스를 만들지 않고 `{Domain}ErrorCode`에 상수를 추가한다.
- 다른 예외를 잡아 바꿔 던질 때는 `new BusinessException(errorCode, e)`처럼 원인을 넘긴다.
- 컨트롤러에서 예외를 처리하지 않는다. `GlobalExceptionHandler`가 처리하고 로그도 남긴다.
- 에러 메시지는 사용자가 읽을 수 있는 문장으로 쓰고 마침표로 끝낸다. 내부 정보나 사용자가 쓴 내용은 넣지 않는다.
- 요청 값의 형식은 DTO에서 Bean Validation으로 검사하고, 어노테이션마다 `message`를 적는다. DB 조회가 필요한 규칙은 service에서 검사한다.

## 테스트

- 앱 전체를 띄우는 테스트에는 `@SpringBootTest` 대신 `@IntegrationTest`를 붙인다. `@SpringBootTest`만 쓰면 로컬 DB에 연결한다.
- `@DataJpaTest`에는 `@Import(TestcontainersConfiguration.class)`를 함께 붙인다.
- 모든 테스트가 DB 하나를 같이 쓴다. 저장한 데이터가 다른 테스트에 남지 않게 `@Transactional`로 되돌리거나 직접 지운다. `@DataJpaTest`는 자동으로 되돌린다.

## API 문서

- 실패 응답은 `@ApiResponse`로 적지 않고 `ErrorCode` Enum에서 가져온다. 메시지나 상태 코드는 Enum만 고치면 문서도 바뀐다.
- `400 INVALID_REQUEST`(입력값이 있는 API)와 `500 INTERNAL_ERROR`는 자동으로 붙으므로 적지 않는다.
- 도메인 에러는 API 메서드에 `@{Domain}Errors`로 적는다. 다른 도메인의 에러도 나면 그 도메인의 어노테이션을 함께 붙인다. 예: `@DiaryErrors(DiaryErrorCode.DIARY_NOT_FOUND)`
- API가 새 에러를 던지게 되면 어노테이션에도 추가한다. 빠뜨려도 테스트가 잡지 못하므로 리뷰에서 확인한다.
- 어노테이션은 도메인의 첫 에러를 만들 때 `{Domain}ErrorCode`와 같은 `code` 패키지에 만든다.

```java
@ErrorCodeDocs
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface DiaryErrors {
    DiaryErrorCode[] value();
}
```
