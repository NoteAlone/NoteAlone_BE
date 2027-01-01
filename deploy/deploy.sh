#!/usr/bin/env bash
# 사용법: ./deploy.sh <이미지 주소>
# 새 이미지를 띄우고, 헬스체크에 실패하면 직전에 성공한 이미지로 되돌린다
set -euo pipefail
cd "$(dirname "$0")"

WAIT_SECONDS="${WAIT_SECONDS:-180}"
NEW_IMAGE="$1"
OLD_IMAGE=""
if [ -f release.env ]; then
  OLD_IMAGE="$(sed -n 's/^APP_IMAGE=//p' release.env)"
fi

compose() { APP_IMAGE="$IMAGE" docker compose -f compose.yaml "$@"; }

start() {
  compose up -d --wait --wait-timeout "$WAIT_SECONDS" &&
    compose exec -T nginx nginx -t &&
    compose exec -T nginx nginx -s reload # 새로 뜬 app 컨테이너의 주소를 다시 읽는다
}

# 이미지를 못 받으면 여기서 멈추고, 실행 중인 서버는 그대로 둔다
IMAGE="$NEW_IMAGE"
compose pull --quiet

if start; then
  echo "APP_IMAGE=$NEW_IMAGE" > release.env
  # 이 저장소의 이미지 중 쓰지 않는 것만 지운다
  docker image prune -af --filter "label=org.opencontainers.image.source=https://github.com/NoteAlone/NoteAlone_BE" > /dev/null
  echo "배포 성공"
  exit 0
fi

# 저장소가 공개라 Actions 로그도 공개된다. 앱 로그는 서버에만 남긴다
(umask 077 && compose logs --no-color --tail 500 > last-failure.log 2>&1) || true
echo "배포 실패. 서버의 last-failure.log를 확인하세요."

if [ -n "$OLD_IMAGE" ]; then
  IMAGE="$OLD_IMAGE"
  if start; then
    echo "이전 버전으로 되돌렸습니다."
  else
    echo "이전 버전으로 되돌리지 못했습니다. 서버를 직접 확인하세요."
  fi
fi
exit 1
