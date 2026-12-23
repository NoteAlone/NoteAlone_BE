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
