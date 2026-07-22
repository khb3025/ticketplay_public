-- 기존 데이터 정리
SET FOREIGN_KEY_CHECKS = 0;
TRUNCATE TABLE payment;
TRUNCATE TABLE reservation_item;
TRUNCATE TABLE reservation;
TRUNCATE TABLE ticket;
TRUNCATE TABLE seat;
TRUNCATE TABLE schedule;
TRUNCATE TABLE work;
TRUNCATE TABLE user;
SET FOREIGN_KEY_CHECKS = 1;

-- =========================
-- USER
-- =========================
INSERT INTO user (user_id, user_name, user_email, password, phone, birth, sex, personal_info_agree, marketing_agree, role) VALUES
    ('user01', '김철수', 'chulsoo@example.com',  '$2y$dummyhash1', '010-1111-1111', '1990-03-15', 'M', 1, 1, 'USER'),
    ('user02', '이영희', 'younghee@example.com', '$2y$dummyhash2', '010-2222-2222', '1993-07-22', 'F', 1, 0, 'USER'),
    ('user03', '박민수', 'minsoo@example.com',   '$2y$dummyhash3', '010-3333-3333', '1988-11-05', 'M', 1, 1, 'USER'),
    ('user04', '정다은', 'daeun@example.com',    '$2y$dummyhash4', '010-4444-4444', '1995-01-30', 'F', 1, 0, 'USER'),
    ('user05', '최준혁', 'junhyuk@example.com',  '$2y$dummyhash5', '010-5555-5555', '1991-09-18', 'M', 1, 1, 'ADMIN');

-- =========================
-- k6 성능테스트 전용 계정 (좌석 선점 동시성 등 다수 유저 경쟁 상황 재현용)
-- 비밀번호는 하단 UPDATE 문에서 user% 패턴으로 일괄 설정됨 (평문: 1234)
-- =========================
INSERT INTO user (user_id, user_name, user_email, password, phone, birth, sex, personal_info_agree, marketing_agree, role)
SELECT
    CONCAT('user', LPAD(n, 2, '0')),
    CONCAT('부하테스트유저', n),
    CONCAT('loadtest', n, '@example.com'),
    '$2y$dummyhash_load',
    CONCAT('010-9999-', LPAD(n, 4, '0')),
    '1999-01-01',
    IF(n % 2 = 0, 'F', 'M'),
    1, 0, 'USER'
FROM (
    SELECT 6 AS n UNION SELECT 7 UNION SELECT 8 UNION SELECT 9 UNION SELECT 10
    UNION SELECT 11 UNION SELECT 12 UNION SELECT 13 UNION SELECT 14 UNION SELECT 15
    UNION SELECT 16 UNION SELECT 17 UNION SELECT 18 UNION SELECT 19 UNION SELECT 20
    UNION SELECT 21 UNION SELECT 22 UNION SELECT 23 UNION SELECT 24 UNION SELECT 25
    UNION SELECT 26 UNION SELECT 27 UNION SELECT 28 UNION SELECT 29 UNION SELECT 30
) AS nums;

-- =========================
-- k6 breakpoint 테스트 전용 계정 (user31~user3000, VU 최대 3,000명과 1:1 매칭)
-- user06~30 풀(25명)로는 VU가 30을 넘는 순간부터 서로 다른 VU가 같은 계정을 공유하게 되어,
-- 좌석 해제(releaseByUser)가 같은 userId를 쓰는 다른 VU의 미확정 좌석까지 지워버리는 문제가 있었다
-- (confirmPayment 400 에러율 급증 → abortOnFail 조기 중단의 원인). VU 수만큼 계정을 늘려 해결한다.
-- userId는 k6 pickTestUserId()의 padStart(2,'0') 규칙과 동일하게 생성한다
-- (n>=31은 이미 2자리 이상이라 LPAD 없이 그대로 이어붙임 -- LPAD(n,2,'0')을 쓰면 n>=100에서 잘려서
-- user100이 user10과 충돌하므로 주의).
-- 비밀번호는 하단 UPDATE 문에서 user% 패턴으로 일괄 설정됨 (평문: 1234)
-- =========================
-- MariaDB 재귀 CTE는 기본 max_recursive_iterations=1000까지만 허용한다. 31~3000은 2,970회
-- 반복이 필요해 기본값을 넘으므로, 이 문장에 한해서만 SET STATEMENT로 상한을 올린다.
SET STATEMENT max_recursive_iterations = 3000 FOR
INSERT INTO user (user_id, user_name, user_email, password, phone, birth, sex, personal_info_agree, marketing_agree, role)
WITH RECURSIVE seq AS (
    SELECT 31 AS n
    UNION ALL
    SELECT n + 1 FROM seq WHERE n < 3000
)
SELECT
    CONCAT('user', n),
    CONCAT('부하테스트유저', n),
    CONCAT('loadtest', n, '@example.com'),
    '$2y$dummyhash_load',
    CONCAT('010-9999-', LPAD(n, 4, '0')),
    '1999-01-01',
    IF(n % 2 = 0, 'F', 'M'),
    1, 0, 'USER'
FROM seq;

-- =========================
-- WORK (작품)
-- =========================
INSERT INTO work (work_name, age_limit, place, price, category, poster_url, running_time, rating) VALUES
    ('미스터트롯3', 8, '올림픽공원 체조경기장', '99000','concert', 'https://example.com/poster1.jpg', 150, 4.9),
    ('IU 2026 CONCERT', 8,'고척스카이돔' , '143000','concert','https://example.com/poster2.jpg', 128, 3.0),
    ('2026 락페스티벌', 15,'난지한강공원' , '165000','concert', 'https://example.com/poster3.jpg', 132, 4.8),
    ('BTS WORLD TOUR', 8, '잠실종합운동장', '198000','concert', 'https://example.com/poster4.jpg', 169,  5.0),
    ('IVE WORLD TOUR 2026', 8, 'KSPO DOME','132000','concert', 'https://example.com/poster4.jpg', 150,  4.9),
    ('NewJeans FAN MEETING', 15, '올림픽공원 체조경기장','110000','concert', 'https://example.com/poster4.jpg', 120, 3.0),
    ('SEVENTEEN TOUR 2026', 15, '인천 아시아드 주경기장','154000','concert', 'https://example.com/poster4.jpg', 160, 5.0),
    ('aespa SYNK: PARALLEL LINE', 15, '고척스카이돔','121000','concert', 'https://example.com/poster4.jpg', 160, 4.5),
    ('BLACKPINK WORLD TOUR', 15, '잠실종합운동장', '187000','concert', 'https://example.com/poster4.jpg', 130, 4.9),
    ('Stray Kids MANIAC TOUR', 8, 'KSPO DOME','143000','concert', 'https://example.com/poster4.jpg', 75, 3.0),
    ('임영웅 IM HERO 전국투어', 8, '전국 순회','99000','concert', 'https://example.com/poster4.jpg', 150, 5.0),
    ('Ultra Korea 2026', 19, '잠실종합운동장','220000' ,'concert', 'https://example.com/poster4.jpg', 300, 4.5),
    ('DAY6 FOREVER YOUNG TOUR', 12, '올림픽공원 올림픽홀', '118000', 'concert', 'https://example.com/poster5.jpg', 140, 4.7),
    ('LE SSERAFIM FLAME RISES', 15, 'KSPO DOME', '137000', 'concert', 'https://example.com/poster6.jpg', 155, 4.8),

    ('레미제라블', 12, '블루스퀘어','170000','musical', 'https://example.com/poster5.jpg', 170, '4.9'),
    ('오페라의 유령', 12,'샬롯시어터', '150000','musical', 'https://example.com/poster5.jpg', 160, '4.8'),
    ('위키드', 8, '예술의전당','180000','musical', 'https://example.com/poster5.jpg', 165, '4.9'),
    ('시카고', 15, 'LG아트센터','140000','musical', 'https://example.com/poster5.jpg', 145, '4.7'),
    ('맘마미아!', 8,'디큐브아트센터', '110000','musical', 'https://example.com/poster5.jpg', 150, '4.8'),
    ('노트르담 드 파리', 12,'세종문화회관', '160000','musical', 'https://example.com/poster5.jpg', 160, '4.9'),
    ('엘리자벳', 15, '블루스퀘어','190000','musical', 'https://example.com/poster5.jpg', 170, '5.0'),
    ('빌리 엘리어트', 12, '샤롯데씨어터','130000','musical', 'https://example.com/poster5.jpg', 165, '4.7'),
    ('라이온킹', 0, '예술의전당','200000','musical', 'https://example.com/poster5.jpg', 155, '4.9'),
    ('모차르트!', 12, 'LG아트센터','155000','musical', 'https://example.com/poster5.jpg', 170, '4.8'),



    ('햄릿', 15,'대학로 예술극장', '50000','play', 'https://example.com/poster5.jpg', 180, '4.8'),
    ('베니스의상인', 12,'명동예술극장', '45000','play', 'https://example.com/poster5.jpg', 140, '4.6'),
    ('맥베스', 15, '세종문화회관','55000','play', 'https://example.com/poster5.jpg', 150, '4.7'),
    ('오이디푸스 왕', 15,'국립극장 해오름극장','60000', 'play', 'https://example.com/poster5.jpg', 130,'4.8'),
    ('고도를기다리며', 15, '대학로 아르코예술극장','40000','play', 'https://example.com/poster5.jpg', 160, '4.7'),
    ('로미오와줄리엣', 12, '명동예술극장','55000','play', 'https://example.com/poster5.jpg', 150, '4.9'),
    ('리어왕', 15, '국립극단 백성희장민호극장','45000','play', 'https://example.com/poster5.jpg', 190, '4.6'),
    ('세일즈맨의죽음', 15, '세종문화회관 M씨어터','65000','play', 'https://example.com/poster5.jpg', 170, '4.8'),
    ('유리동물원', 12, '대학로 소극장','35000','play', 'https://example.com/poster5.jpg', 135, '4.7'),


    ('모네 특별전', 0, '서울시립미술관','25000','exhibition', 'https://example.com/poster5.jpg', 90,'4.9'),
    ('반 고흐 전시회', 0, '국립중앙박물관','30000','exhibition', 'https://example.com/poster5.jpg', 100,'5.0'),
    ('피카소 회고전', 0, '예술의전당','28000','exhibition', 'https://example.com/poster5.jpg', 110, '4.7'),
    ('레오나르도 다빈치 특별전', 0, '국립현대미술관 서울관','22000','exhibition', 'https://example.com/poster5.jpg', 120, '4.6'),
    ('프리다 칼로 특별전', 15, '세종문화회관 미술관','24000','exhibition', 'https://example.com/poster5.jpg', 100, '4.3'),
    ('내셔널 지오그래픽 사진전', 0, '코엑스 아티움','18000','exhibition', 'https://example.com/poster5.jpg', 80, '4.9'),
    ('자연사박물관', 0, '국립자연사박물관','15000','exhibition', 'https://example.com/poster5.jpg', 150, '4.8');

-- =========================
-- SCHEDULE (회차)
-- =========================
INSERT INTO schedule (work_seq, order_id, start_time, end_time) VALUES
    (1, 1, '2026-03-01 14:00:00', '2026-03-01 16:30:00'),  -- 어벤져스 1회차
    (1, 2,'2026-03-08 14:00:00', '2026-03-08 16:30:00'),  -- 어벤져스 2회차
    (2, 1,'2026-03-01 18:00:00', '2026-03-01 20:10:00'),  -- 라라랜드 1회차
    (3, 1,'2026-03-02 20:00:00', '2026-03-02 22:15:00'),  -- 기생충 1회차
    (4, 1,'2026-03-02 13:00:00', '2026-03-02 15:50:00'),  -- 인터스텔라 1회차
    (5, 1,'2026-03-03 11:00:00', '2026-03-03 12:35:00');  -- 토이스토리 1회차

-- =========================
-- SEAT (물리적 좌석 마스터)
-- seat는 공연장의 고정 좌석이므로 회차와 무관하게 독립적으로 존재
-- =========================
INSERT INTO seat (row_no, seat_no, seat_type) VALUES
    ('A', '1', 'R'),  -- 1
    ('A', '2', 'R'),  -- 2
    ('A', '3', 'R'),  -- 3
    ('A', '4', 'R'),  -- 4
    ('B', '1', 'V'),     -- 5
    ('B', '2', 'V'),     -- 6
    ('B', '3', 'V');     -- 7

-- =========================
-- TICKET (회차 × 좌석 조합)
-- 동일한 물리 좌석이 회차마다 별도 티켓으로 존재
-- =========================
INSERT INTO ticket (schedule_seq, seat_seq, status) VALUES
-- 어벤져스 1회차 (schedule 1)
(1, 1,  'SOLD'),  -- 1
(1, 2,  'SOLD'),  -- 2
(1, 3,  'SOLD'),       -- 3  → 김철수 예약
(1, 4,  'SOLD'),       -- 4  → 김철수 예약

-- 어벤져스 2회차 (schedule 2)
(2, 5,  'SOLD'),  -- 5
(2, 6,  'SOLD'),  -- 6
(2, 7,  'SOLD'),  -- 7

-- 라라랜드 1회차 (schedule 3)
(3, 1,  'SOLD'),       -- 8  → 이영희 예약
(3, 2,  'SOLD'),  -- 9
(3, 3,  'SOLD'),  -- 10

-- 기생충 1회차 (schedule 4)
(4, 4,  'SOLD'),  -- 11 → 정다은 예약
(4, 5,  'SOLD'),  -- 12 → 정다은 예약
(4, 6,  'SOLD'),  -- 13

-- 인터스텔라 1회차 (schedule 5)
(5, 1,  'SOLD'),  -- 14
(5, 2,  'SOLD'),  -- 15 → 최준혁 예약

-- 토이스토리 1회차 (schedule 6)
(6, 1,  'SOLD'),  -- 16
(6, 2,  'SOLD'),  -- 17
(6, 3,  'SOLD');  -- 18

-- =========================
-- RESERVATION (예약 헤더)
-- =========================
INSERT INTO reservation (user_seq, status) VALUES
    (1, 'CONFIRMED'),   -- 1 김철수
    (2, 'CONFIRMED'),   -- 2 이영희
    (3, 'CANCELED'),   -- 3 박민수
    (4, 'CONFIRMED'),   -- 4 정다은
    (5, 'CONFIRMED');   -- 5 최준혁

-- =========================
-- RESERVATION ITEMS (예약 상세)
-- =========================
INSERT INTO reservation_item (reservation_seq, ticket_seq) VALUES
    (1, 3),   -- 김철수 → 어벤져스 1회차 A3
    (1, 4),   -- 김철수 → 어벤져스 1회차 A4
    (2, 8),   -- 이영희 → 라라랜드 1회차 A1
    (4, 11),  -- 정다은 → 기생충 1회차 A4
    (4, 12),  -- 정다은 → 기생충 1회차 B1
    (5, 15);  -- 최준혁 → 인터스텔라 1회차 A2

-- =========================
-- User (암호화된 암호로 업데이트)
-- =========================
UPDATE `user`
SET password = '$2a$10$XpazuFcz9etskTrlK.3aN.VrjmlChJQpPC5Z3A5SoVdNjGZZ3hEBy'
WHERE user_id LIKE 'user%';