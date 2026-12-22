# backend

## 실행

Docker Desktop을 켜고 이 폴더에서 실행한다.

1. 처음 한 번: `.env.example`을 `.env`로 복사하고 `POSTGRES_PASSWORD`를 적는다. 영문과 숫자만 쓴다. 이미 있으면 건너뛴다.
2. DB: `docker compose up -d`
3. 서버: `./gradlew bootRun`. IDE로 실행할 때는 작업 폴더를 이 폴더로 둔다.
   8080 포트가 비어 있어야 한다. 쓰이는 중이면 `./gradlew bootRun --args='--server.port=8081'`로 켠다.

DB는 `127.0.0.1:5433`이고 DB와 사용자 이름은 `daybook`이다.

## DB 주의점

- `docker compose down`은 데이터를 남기지만 **`docker compose down -v`는 데이터를 지운다.**
- DB가 만들어진 뒤에는 `.env`의 비밀번호를 바꿔도 DB의 비밀번호는 바뀌지 않는다.
- 볼륨은 백업이 아니다.

## 시험

`./gradlew clean build`. 시험은 임시 DB를 따로 띄우므로 Docker가 켜져 있어야 하고, 위 DB의 데이터는 건드리지 않는다.
