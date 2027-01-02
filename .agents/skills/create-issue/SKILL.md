---
name: create-issue
description: Note Alone 서버 저장소의 GitHub 이슈를 작성해 올린다. 이슈를 만들거나 등록해 달라고 할 때, 새 작업을 이슈부터 시작할 때 쓴다. PR 작성에는 쓰지 않는다.
---

# 이슈 만들기

규칙은 `docs/git.md`, 본문 형식은 `.github/ISSUE_TEMPLATE/`에 있다. 이 파일은 순서만 정한다. 서로 다르면 그 문서들을 따른다.

1. `docs/git.md`의 "브랜치"와 "이슈" 절을 읽는다.
2. 작업 종류에 맞는 템플릿 하나를 골라 읽는다. 제목 머리말과 라벨은 템플릿의 `title`, `labels` 값을 쓴다.
3. `gh issue list --state open --limit 100`으로 같은 작업의 이슈가 이미 있는지 본다. 있으면 새로 만들지 말고 알린다.
4. 본문을 쓴다.
   - 템플릿의 각 `label`을 `### ` 제목으로 쓰고, 순서를 지킨다.
   - 필수 항목(`required: true`)을 채울 정보가 없으면 지어내지 말고 물어본다. 선택 항목은 내용이 없으면 뺀다.
   - 선택지(`dropdown`)는 `options`에 있는 값만 쓴다.
   - 이슈 하나가 PR 하나가 된다. 작업이 여러 개면 나누자고 제안한다.
   - 일기·대화 본문, 비밀번호, 토큰은 넣지 않는다.
5. 제목, 라벨, 담당자, 본문 전체, 작업 브랜치의 type과 작업 요약을 보여 주고 올려도 되는지 확인받는다. 확인받기 전에는 올리지 않는다.
6. 본문을 저장소 밖의 임시 파일에 쓰고 올린다. 담당자는 따로 말이 없으면 본인(`@me`)이다.

   ```bash
   gh issue create --title "<제목>" --label "<라벨>" --assignee "@me" --body-file <임시 파일>
   ```

7. 이슈 링크와, 나온 번호를 넣은 브랜치 이름을 알려 준다. 브랜치는 만들어 달라고 할 때만 만든다. 이름에 `#`이 들어가므로 따옴표로 감싼다. 아래는 `develop`에서 시작할 때이고, `hotfix`는 `origin/main`에서 시작한다.

   ```bash
   git fetch origin
   git switch --no-track -c "<브랜치 이름>" origin/develop
   ```
