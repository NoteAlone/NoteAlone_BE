---
name: create-pr
description: Note Alone 서버 저장소의 현재 작업 브랜치를 점검하고 GitHub PR을 올린다. PR을 만들거나 올려 달라고 할 때 쓴다. 이슈 작성, 코드 리뷰, 머지에는 쓰지 않는다.
---

# PR 올리기

규칙은 `docs/git.md`, 본문 형식은 `.github/pull_request_template.md`에 있다. 이 파일은 순서만 정한다. 서로 다르면 그 문서들을 따른다.

## 1. 브랜치 확인

1. `docs/git.md`를 읽고 현재 브랜치의 이름으로 이슈 번호와 base 브랜치를 정한다. `main`이나 `develop`에 있거나 이름에 이슈 번호가 없으면 멈추고 물어본다.
2. `gh issue view <번호>`로 이슈가 열려 있고 이 작업의 이슈가 맞는지, 라벨이 무엇인지 확인한다.
3. `gh pr list --head "<브랜치>"`로 이미 열린 PR이 있는지 본다. 있으면 새로 만들지 말고 알린다.
4. `git status --short`에 커밋하지 않은 변경이 있으면 보여 주고 어떻게 할지 물어본다. 마음대로 커밋하거나 버리지 않는다.
5. `git fetch origin` 후 `git log HEAD..origin/<base>`에 커밋이 있으면 base를 현재 브랜치에 merge할지 물어본다.

## 2. 변경 확인

`git diff origin/<base>...HEAD`를 처음부터 끝까지 읽고 아래를 확인한다. 걸리는 것이 있으면 고치기 전에 먼저 알린다.

- **DB:** Entity의 테이블 구조가 바뀌었으면 `docs/architecture.md`의 Flyway 규칙대로 새 SQL 파일이 있는지 본다. 새 SQL의 버전이 base에 있는 가장 큰 버전보다 큰지, base에 이미 있는 SQL을 고치지 않았는지도 본다.

  ```bash
  git ls-tree -r --name-only origin/<base> -- src/main/resources/db/migration
  git diff --name-status origin/<base>...HEAD -- src/main/resources/db/migration
  ```

- **API:** 주소, 요청, 응답, 에러 코드가 바뀌었으면 팀 노션의 API 명세서도 고쳐야 한다고 알리고, 바뀐 API를 나열한다.
- **문서:** `AGENTS.md`의 "문서 갱신"에 해당하면 그 문서도 함께 고쳤는지 본다.
- **민감 정보:** 비밀번호와 키가 들어갔는지, 일기·대화 본문을 로그나 예외 메시지에 남기는지 본다.
- **범위:** 이슈와 관계없는 변경이나 디버깅 코드가 섞였는지 본다.

## 3. 빌드

`./gradlew build`를 실행한다. 실패하면 PR을 올리지 않고 원인을 알린다. Docker가 꺼져 있어서 실패했으면 켜 달라고 한다. 이 뒤에 코드가 바뀌면 다시 실행한다.

커밋하지 않은 변경을 남겨 두기로 했으면 PR에 올라갈 커밋만 따로 빌드한다. 저장소 밖 임시 경로에 worktree를 만들어 그 안에서 실행하고, 끝나면 지운다. 지운 뒤에도 빌드의 성공 여부가 결과로 남게 한다.

```bash
git worktree add --detach <임시 경로> HEAD && {
  result=0
  (cd <임시 경로> && ./gradlew build) || result=$?
  git worktree remove <임시 경로>
  (exit $result)
}
```

## 4. 작성하고 확인받기

1. 제목과 본문을 쓴다. 제목은 `docs/git.md`의 커밋 메시지 형식을 따르고, 본문은 템플릿의 제목과 순서를 그대로 쓴다.
   - `Closes #` 뒤에 이슈 번호를 넣는다.
   - 결과 확인에는 실제로 실행한 명령과 결과만 쓴다. 스크린샷이 필요하면 사용자에게 부탁한다.
   - 체크리스트는 실제로 한 것만 체크한다. 셀프 리뷰는 사용자가 했다고 할 때만 체크한다.
2. 라벨과 담당자는 `docs/git.md`의 "PR" 절을 따른다. 리뷰어를 모르면 물어본다.
3. 제목, base, 라벨, 담당자, 리뷰어, 본문 전체와 2단계에서 걸린 것을 보여 주고 올려도 되는지 확인받는다. 확인받기 전에는 push하지 않고 PR도 만들지 않는다.

## 5. 올리기

본문을 저장소 밖의 임시 파일에 쓰고 올린다. 브랜치 이름에 `#`이 들어가므로 따옴표로 감싼다.

```bash
git push -u origin "<브랜치>" &&
gh pr create --base <base> --head "<브랜치>" --title "<제목>" --label "<라벨>" \
  --assignee "@me" --reviewer "<리뷰어>" --body-file <임시 파일>
```

PR 링크와 남은 일(API 명세서 수정, 스크린샷 첨부 등)을 알려 준다. 머지는 하지 않는다.
