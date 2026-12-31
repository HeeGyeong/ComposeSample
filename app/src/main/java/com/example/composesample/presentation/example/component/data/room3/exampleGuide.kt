package com.example.composesample.presentation.example.component.data.room3

/**
 * Room 3.0 Example 참고 자료(#210)
 * - Room 3 릴리스 노트: https://developer.android.com/jetpack/androidx/releases/room3 (3.0.0 2026-07-01 · 3.0.3 2026-09-09 · 3.1.0-rc01 2026-12-18)
 * - SQLite 릴리스 노트: https://developer.android.com/jetpack/androidx/releases/sqlite
 * - KMP Room(드라이버 · 트랜잭션 이전): https://developer.android.com/kotlin/multiplatform/room
 * - SQLite FTS5: https://www.sqlite.org/fts5.html
 * - 계기: Android Weekly #759 'The Data Logger: Room 3.0' https://androidweekly.net/issues/issue-759 (본문 403 — 읽지 않음)
 *
 * ### 의존성
 * - room3 는 새 패키지라 Room 2.8.5 와 한 모듈에서 KSP 처리기 둘이 같이 돈다. 의존성만 넣은 빌드에서 기존 KSP 생성 파일은 바이트 동일
 * - androidx.sqlite 는 2.6.2 → 2.7.1 로 앱 전체가 올라간다. Room 2.8.5 · room-paging · work-runtime 2.12.0 이 참조하는 멤버는 2.7.1 에 모두 있다(javap 대조)
 * - release APK +5.0MB — 거의 전부 sqlite-bundled 의 libsqliteJni.so(arm64 1.28 · armv7 1.25 · x86 1.14 · x86_64 1.19MB)
 *
 * ### 실측 (room3 3.0.3 · sqlite 2.7.1 · 에뮬레이터)
 * - 플랫폼 SQLite 에 FTS5 없음(no such module: fts5) → @Fts5 엔티티가 하나라도 있으면 DB 전체가 첫 쿼리에서 실패. 번들은 SQLite 3.50.1 로 열림
 * - setDriver 없이도 Android 에서는 플랫폼 SQLite 로 열린다(릴리스 노트의 'required' 와 다름)
 * - trigram 은 세 글자부터(두 글자 '검색' 0건), 기호가 든 검색어는 FTS5 문법 오류('no such column: ktx') → 큰따옴표로 감싼다
 * - withWriteTransaction 은 다른 디스패처로 옮겨 부른 DAO 도 같은 트랜잭션에 넣는다
 * - useReaderConnection 의 쓰기: 번들 = readonly 예외, AndroidSQLiteDriver = 그대로 저장
 * - @Upsert 새 id + 이미 있는 UNIQUE 값: 3.0.3 은 조용히 무시(-1), 3.1.0-rc01 은 예외(버전만 임시로 바꿔 같은 테스트로 확인)
 *
 * ### KSP 진단 (임시 DAO 로 확인)
 * - suspend 가 아닌 DAO 는 Android 소스에서 통과(performBlocking) · LiveData / PagingSource / Cursor 반환은 변환기 없으면 오류
 * - 조회에 없는 열은 생성자 기본값으로 채움. Room 2.8.5 는 'The columns returned by the query does not have the properties [name] …' 오류
 */
