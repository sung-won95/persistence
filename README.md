# JPA 영속성 컨텍스트 강의 프로젝트

이 프로젝트는 JPA 영속성 컨텍스트에 대한 강의 자료를 실습할 수 있는 Spring Boot 프로젝트입니다.

## 프로젝트 구조

```
persistence/
├── src/
│   ├── main/
│   │   ├── java/com/example/persistence/
│   │   │   ├── PersistenceApplication.java
│   │   │   ├── entity/
│   │   │   │   ├── Member.java
│   │   │   │   ├── Team.java
│   │   │   │   ├── Parent.java
│   │   │   │   ├── Child.java
│   │   │   │   ├── Order.java
│   │   │   │   ├── OrderItem.java
│   │   │   │   └── OrderStatus.java
│   │   │   └── repository/
│   │   │       ├── MemberRepository.java
│   │   │       ├── TeamRepository.java
│   │   │       ├── ParentRepository.java
│   │   │       ├── ChildRepository.java
│   │   │       └── OrderRepository.java
│   │   └── resources/
│   │       └── application.properties (MySQL 설정)
│   └── test/
│       ├── java/com/example/persistence/
│       │   ├── PersistenceContextTest.java        # 영속성 컨텍스트 테스트
│       │   ├── LazyLoadingTest.java              # 지연로딩 테스트
│       │   ├── NPlusOneProblemTest.java          # N+1 문제 테스트
│       │   ├── CascadeTest.java                  # Cascade 테스트
│       │   └── LectureQuizTest.java              # 강의 자료 퀴즈 테스트
│       └── resources/
│           └── application.properties (H2 설정)
├── build.gradle
├── settings.gradle
└── 강의자료.md
```

## 기술 스택

- Java 17
- Spring Boot 3.2.0
- Spring Data JPA
- MySQL (운영)
- H2 Database (테스트)
- Lombok
- JUnit 5

## 데이터베이스 설정

### 운영 환경 (MySQL)
```properties
# src/main/resources/application.properties
spring.datasource.url=jdbc:mysql://localhost:8080/project1
spring.datasource.username=root
spring.datasource.password=root
```

**MySQL 준비:**
```sql
CREATE DATABASE project1;
```

### 테스트 환경 (H2)
테스트는 인메모리 H2 데이터베이스를 사용하므로 별도 설정이 필요 없습니다.

## 프로젝트 실행

### 1. 빌드
```bash
./gradlew build
```

### 2. 테스트 실행
```bash
# 전체 테스트 실행
./gradlew test

# 특정 테스트만 실행
./gradlew test --tests PersistenceContextTest
./gradlew test --tests LazyLoadingTest
./gradlew test --tests NPlusOneProblemTest
./gradlew test --tests CascadeTest
./gradlew test --tests LectureQuizTest
```

### 3. 애플리케이션 실행
```bash
./gradlew bootRun
```

## 테스트 설명

### 1. PersistenceContextTest
영속성 컨텍스트의 핵심 기능을 테스트합니다.

- `firstCacheTest`: 1차 캐시 동작 확인
- `identityTest`: 동일성 보장 확인
- `writeBehindTest`: 쓰기 지연 확인
- `dirtyCheckingTest`: 변경 감지(Dirty Checking) 확인
- `detachedDirtyCheckingTest`: 준영속 상태에서는 변경 감지가 동작하지 않음을 확인
- `flushTest`: 플러시 동작 확인

### 2. LazyLoadingTest
지연 로딩과 즉시 로딩을 테스트합니다.

- `lazyLoadingTest`: 지연 로딩 시 프록시 객체 확인
- `lazyLoadingOnlyMemberTest`: 연관 엔티티를 사용하지 않으면 조회하지 않음
- `eagerLoadingProblemTest`: 즉시 로딩의 문제점

### 3. NPlusOneProblemTest
N+1 문제와 해결 방법을 테스트합니다.

- `nPlusOneProblemOccur`: N+1 문제 발생 확인
- `solvingNPlusOneWithFetchJoin`: Fetch Join으로 해결
- `solvingNPlusOneWithEntityGraph`: @EntityGraph로 해결
- `solvingNPlusOneWithBatchSize`: @BatchSize로 해결
- `oneToManyFetchJoinWithDistinct`: 일대다 Fetch Join

### 4. CascadeTest
Cascade와 OrphanRemoval을 테스트합니다.

- `cascadePersistTest`: Cascade.PERSIST 테스트
- `cascadeRemoveTest`: Cascade.REMOVE 테스트
- `orphanRemovalTest`: OrphanRemoval 테스트
- `orphanRemovalWithClearTest`: clear() 사용 시 OrphanRemoval
- `cascadeAllTest`: Cascade.ALL 테스트
- `cascadeWithOrphanRemovalTest`: Cascade와 OrphanRemoval 함께 사용

### 5. LectureQuizTest
강의 자료의 퀴즈 문제를 테스트합니다.

- `lectureQuestion1`: 문제 1번 (영속성 컨텍스트)
- `lectureQuestion1Explanation`: 문제 1번 해설
- `flushDoesNotClearPersistenceContext`: flush와 영속성 컨텍스트
- `clearRemovesFromPersistenceContext`: clear와 영속성 컨텍스트

## 주요 엔티티 관계

```
Member N:1 Team (지연 로딩, @BatchSize)
Parent 1:N Child (Cascade.ALL, OrphanRemoval)
Order 1:N OrderItem (Cascade.ALL, OrphanRemoval)
```

## 강의 자료

`강의자료.md` 파일을 참고하세요.

## 실습 방법

1. 강의 자료를 먼저 읽어보세요
2. 각 테스트를 실행하면서 콘솔에 출력되는 SQL을 확인하세요
3. 테스트 코드를 수정해보면서 동작을 이해하세요
4. 강의 자료의 연습 문제를 풀어보세요

## 주의사항

- 테스트는 H2 인메모리 DB를 사용하므로 MySQL 설치 없이 실행 가능합니다
- 운영 환경에서 실행하려면 MySQL이 필요합니다
- 각 테스트는 @Transactional이 적용되어 롤백됩니다

## SQL 로그 확인

테스트 실행 시 콘솔에서 다음을 확인할 수 있습니다:

- 실행되는 SQL 쿼리
- 파라미터 바인딩
- N+1 문제 발생 여부
- Cascade 동작

## 문의

강의 자료나 프로젝트에 대한 문의는 이슈로 등록해주세요.
