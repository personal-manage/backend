# backend

## 실행

Docker Desktop을 켜고 이 폴더에서 실행한다.

1. 처음 한 번: 이 폴더에 `.env` 파일을 만들고 `POSTGRES_PASSWORD=비밀번호` 한 줄을 적는다. 비밀번호는 영문과 숫자만 쓴다. 이미 있으면 건너뛴다. 로컬 DB만 켤 때도 이 파일이 있어야 한다.
2. 로컬 DB: `docker compose up -d local-db`. 컴퓨터나 Docker를 다시 켜면 이 명령도 다시 실행한다.
3. 서버: `./gradlew bootRun`. IDE로 실행할 때는 작업 폴더를 이 폴더로 둔다.
   8081 포트가 비어 있어야 한다. 쓰이는 중이면 `./gradlew bootRun --args='--server.port=8082'`로 켠다.

로컬 DB는 `docker compose stop local-db`로 끈다. 데이터는 남는다.

## 프로필과 DB

서버가 연결할 DB는 프로필로 정한다. 프로필을 적지 않으면 `local`이다.

| | `local` (기본) | `dev` | `prod` |
|---|---|---|---|
| DB | 로컬 DB | 개발용 DB | 운영 DB. 아직 없다 |
| 용도 | 마이그레이션과 서버를 마음껏 시험 | 실제 일지를 남길 곳 | 운영 서버 |
| 주소 | `127.0.0.1:5434` | `127.0.0.1:5433` | 환경 변수 `DAYBOOK_DB_URL` |
| DB, 사용자 | `daybook_local` | `daybook` | 사용자는 환경 변수 `DAYBOOK_DB_USERNAME` |
| 비밀번호 | `daybook_local` | `.env`의 `POSTGRES_PASSWORD` | 환경 변수 `DAYBOOK_DB_PASSWORD` |
| DB 켜기 | `docker compose up -d local-db` | `docker compose up -d` | |
| 서버 켜기 | `./gradlew bootRun` | `./gradlew bootRun --args='--spring.profiles.active=dev'` | |

- 프로필은 소문자로 하나만 적는다. `local`과 `dev`를 함께 적으면 마지막 것에 연결된다. `prod`는 다른 프로필과 함께 적으면 시작하지 않는다.
- 없는 이름을 적으면 DB에 연결하지 않고 `Failed to configure a DataSource: 'url' attribute is not specified`로 끝난다.
- `prod`는 `.env`를 읽지 않는다. 환경 변수가 빠지면 그 이름을 알리고 시작하지 않는다. `DAYBOOK_DB_URL`은 `jdbc:postgresql://주소:포트/DB이름` 형식이다.
- **`DAYBOOK_DB_URL`에 계정과 비밀번호를 넣지 않고, 비밀번호에 `${`를 쓰지 않는다.** 시작 오류에 비밀번호가 그대로 찍힌다.
- **`./gradlew bootRun`은 서버가 시작하지 못해도 `BUILD SUCCESSFUL`로 끝난다.** 출력에서 `Database:`의 주소와 `Started DaybookApplication`을 확인한다.

DB 도구에는 위 표의 주소와 계정을 등록한다.

**로컬 DB에는 실제 매매 내역을 넣지 않는다.** 초기화하면 사라지고, 백업되지 않으며, 비밀번호가 저장소에 그대로 적혀 있다.

## 로컬 DB 초기화

데이터를 비우고 싶거나, 이미 적용한 마이그레이션 파일을 고쳐 `Migration checksum mismatch`로 서버가 켜지지 않을 때 한다. 서버를 끄고 실행한다.

```bash
docker compose exec -T local-db dropdb -U daybook_local --if-exists --force daybook_local
docker compose exec -T local-db createdb -U daybook_local daybook_local
```

서버를 다시 켜면 마이그레이션이 처음부터 적용된다. 중간에 실패했으면 두 명령을 처음부터 다시 실행한다.

## 개발용 DB에 마이그레이션 적용

적용된 파일은 고칠 수 없으므로 PR을 병합한 뒤에만 한다.

1. 병합된 `main`을 받는다: `git switch main && git pull`
2. 켜 둔 서버를 끄고 개발용 DB를 켠다: `docker compose up -d`
3. 백업한다: `./scripts/backup-db.sh`. DB를 켠 직후라 접속 오류로 끝나면 몇 초 뒤 다시 실행한다.
4. 서버를 켠다: `./gradlew bootRun --args='--spring.profiles.active=dev'`
   포트도 바꾸려면 `--args='--spring.profiles.active=dev --server.port=8082'`로 적는다.
5. 출력에서 `Database: jdbc:postgresql://127.0.0.1:5433/daybook`을 먼저 확인한다. 5434면 프로필을 빠뜨려 로컬 DB에 연결된 것이다. `Database:`가 없으면 시작하지 못한 것이니 오류를 읽는다.
   이어서 `Successfully applied`와 `Started DaybookApplication`이 있는지 보고 서버를 끈다. 적용할 것이 없었으면 `up to date`가 나온다.

문제가 있으면 아래 '복원'을 따른다.

## DB 주의점

- **`SPRING_PROFILES_ACTIVE=dev`를 셸 설정이나 IDE 실행 설정에 저장하지 않는다.** 저장하면 옵션 없이 켜도 개발용 DB에 연결된다.
- **`docker compose down -v`를 쓰지 않는다. 개발용 볼륨이 지워지고 로컬 볼륨은 남는다.** 로컬 DB는 위의 초기화 명령으로 비운다.
- `docker compose down`은 데이터를 남긴다. 로컬 DB는 끄지 않으므로 `docker compose stop local-db`로 따로 끈다.
- 개발용 DB가 만들어진 뒤에는 `.env`의 비밀번호를 바꿔도 DB의 비밀번호는 바뀌지 않는다.
- 볼륨은 백업이 아니다. 아래 방법으로 따로 백업한다.
- `SPRING_DATASOURCE_URL` 같은 `SPRING_DATASOURCE_` 환경 변수를 쓰지 않는다. 모든 프로필의 접속 정보와 시험의 차단 주소를 덮어쓴다. 임시 DB 설정을 빠뜨린 시험이 그 DB에 연결된다.
- `dev`로 서버를 켜면 새 마이그레이션이 개발용 DB에 바로 적용된다. 병합 전 작업 브랜치에서는 `dev`로 켜지 않는다.

## 백업

개발용 DB만 백업한다. 개발용 DB가 켜진 상태에서 실행한다. `backups/`에 파일이 하나 생기고 그 경로가 출력된다.

```bash
./scripts/backup-db.sh
```

- 일지를 쓴 날 한 번, 그리고 새 마이그레이션 적용이나 PostgreSQL·Docker 업데이트 전에 실행한다.
- 최근 30일은 전부, 그 전은 달마다 하나를 남기고 손으로 지운다.
- `backups/`는 git에 올라가지 않는다. `git clean -fdx`를 실행하면 지워진다.
- 같은 디스크에 있으므로 디스크 고장이나 분실은 막지 못한다. 파일은 암호화되지 않는다.

## 복원

개발용 DB를 되돌리는 방법이다. 쓰던 DB에 덮어쓰지 않고 새 DB에 복원한 뒤 이름을 바꾼다. 달마다 한 번 1~2번과 정리만 해서 백업이 쓸 수 있는지 확인한다.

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

4. **마이그레이션 때문에 되돌렸으면 그 파일을 먼저 고치거나 뺀다.** 되돌린 DB에는 적용 기록이 없어 `dev`로 서버를 켜면 다시 적용된다.

5. `./gradlew bootRun --args='--spring.profiles.active=dev'`로 서버를 켜고, 출력의 `Database: jdbc:postgresql://127.0.0.1:5433/daybook`을 먼저 확인한다. 5434면 프로필을 빠뜨려 로컬 DB를 보고 있는 것이다. 며칠 뒤 `docker compose exec -T db dropdb -U daybook daybook_old`로 예전 DB를 지운다.

## 시험

`./gradlew clean build`. 시험은 임시 DB를 따로 띄우므로 Docker가 켜져 있어야 하고, 로컬·개발용 DB는 건드리지 않는다.
