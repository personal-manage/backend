# backend

## 실행

Docker Desktop을 켜고 이 폴더에서 실행한다.

1. 처음 한 번: `.env.example`을 `.env`로 복사하고 `POSTGRES_PASSWORD`를 적는다. 영문과 숫자만 쓴다. 이미 있으면 건너뛴다.
2. DB: `docker compose up -d`
3. 서버: `./gradlew bootRun`. IDE로 실행할 때는 작업 폴더를 이 폴더로 둔다.
   8081 포트가 비어 있어야 한다. 쓰이는 중이면 `./gradlew bootRun --args='--server.port=8082'`로 켠다.

DB는 `127.0.0.1:5433`이고 DB와 사용자 이름은 `daybook`이다.

## DB 주의점

- `docker compose down`은 데이터를 남기지만 **`docker compose down -v`는 데이터를 지운다.**
- DB가 만들어진 뒤에는 `.env`의 비밀번호를 바꿔도 DB의 비밀번호는 바뀌지 않는다.
- 볼륨은 백업이 아니다. 아래 방법으로 따로 백업한다.
- 서버를 켜면 새 마이그레이션이 이 DB에 바로 적용되고, 적용된 파일은 고칠 수 없다. 병합 전 작업 브랜치에서는 켜지 않는다.

## 백업

DB가 켜진 상태에서 실행한다. `backups/`에 파일이 하나 생기고 그 경로가 출력된다.

```bash
./scripts/backup-db.sh
```

- 일지를 쓴 날 한 번, 그리고 새 마이그레이션 적용이나 PostgreSQL·Docker 업데이트 전에 실행한다.
- 최근 30일은 전부, 그 전은 달마다 하나를 남기고 손으로 지운다.
- `backups/`는 git에 올라가지 않는다. `git clean -fdx`를 실행하면 지워진다.
- 같은 디스크에 있으므로 디스크 고장이나 분실은 막지 못한다. 파일은 암호화되지 않는다.

## 복원

쓰던 DB에 덮어쓰지 않고 새 DB에 복원한 뒤 이름을 바꾼다. 달마다 한 번 1~2번과 정리만 해서 백업이 쓸 수 있는지 확인한다.

백업 스크립트는 파일의 목차만 확인하므로, 데이터까지 온전한지는 복원해 봐야 안다.

볼륨이 사라졌으면 `docker compose up -d`로 빈 DB를 먼저 만든다.

1. 새 DB에 복원한다. 파일 이름은 실제 백업으로 바꾼다.

   ```bash
   docker compose exec -T db createdb -U daybook daybook_restore
   docker compose exec -T db pg_restore -U daybook -d daybook_restore --exit-on-error --single-transaction < backups/daybook-YYYYMMDD-HHMMSS.dump
   ```

   실패하면 원인을 고친 뒤 `docker compose exec -T db dropdb -U daybook daybook_restore`로 지우고 이 단계를 다시 한다.

2. 줄 수와 최근 일지를 확인한다. 테이블을 만들기 전의 백업이면 `relation "trade_journal" does not exist` 오류가 정상이다.

   ```bash
   docker compose exec -T db psql -U daybook -d daybook_restore -c "SELECT count(*), max(created_at) FROM trade_journal"
   ```

   확인만 하는 것이면 `docker compose exec -T db dropdb -U daybook daybook_restore`로 지우고 끝낸다.

3. 서버와 DB 도구의 연결을 모두 끊고 이름을 바꾼다.

   ```bash
   docker compose exec -T db psql -U daybook -d postgres -v ON_ERROR_STOP=1 --single-transaction -c "ALTER DATABASE daybook RENAME TO daybook_old" -c "ALTER DATABASE daybook_restore RENAME TO daybook"
   ```

4. **마이그레이션 때문에 되돌렸으면 그 파일을 먼저 고치거나 뺀다.** 되돌린 DB에는 적용 기록이 없어 서버를 켜면 다시 적용된다.

5. 서버를 켜서 확인한다. 며칠 뒤 `docker compose exec -T db dropdb -U daybook daybook_old`로 예전 DB를 지운다.

## 시험

`./gradlew clean build`. 시험은 임시 DB를 따로 띄우므로 Docker가 켜져 있어야 하고, 위 DB의 데이터는 건드리지 않는다.
