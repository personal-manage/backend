#!/bin/sh
# DB를 backups/에 백업하고 파일 경로를 출력한다. 복원 방법은 README.md에 있다.
set -eu
umask 077
cd "$(dirname "$0")/.."

mkdir -p backups
file="backups/daybook-$(date +%Y%m%d-%H%M%S).dump"
# 중간에 실패한 파일이 정상 백업처럼 남지 않게, 모두 성공한 뒤에만 이름을 바꾼다.
# pg_restore --list는 목차만 읽는다. 데이터까지 확인하려면 복원해 봐야 한다.
trap 'rm -f "$file.part"' EXIT

docker compose exec -T db pg_dump -U daybook -Fc daybook > "$file.part"
docker compose exec -T db pg_restore --list < "$file.part" > /dev/null
mv "$file.part" "$file"
echo "$file"
