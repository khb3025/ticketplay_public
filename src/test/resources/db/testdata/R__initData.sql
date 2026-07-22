-- 기존 데이터 정리
SET FOREIGN_KEY_CHECKS = 0;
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
-- WORK (작품)
-- =========================
INSERT INTO work (work_name, age_limit, genre, poster_url, running_time) VALUES
    ('어벤져스', 12, 'Action', 'https://example.com/poster1.jpg', 150),
    ('라라랜드', 12, 'Musical', 'https://example.com/poster2.jpg', 128),
    ('기생충', 15, 'Drama', 'https://example.com/poster3.jpg', 132),
    ('인터스텔라', 12, 'SF', 'https://example.com/poster4.jpg', 169),
    ('토이 스토리', 0, 'Animation', 'https://example.com/poster5.jpg', 95);

-- =========================
-- SCHEDULE (회차)
-- =========================
INSERT INTO schedule (work_seq, start_time, end_time) VALUES
    (1, '2026-02-01 10:00:00', '2026-02-01 12:30:00'),
    (1, '2026-02-01 14:00:00', '2026-02-01 16:30:00'),
    (2, '2026-02-01 18:00:00', '2026-02-01 20:10:00'),
    (3, '2026-02-02 20:00:00', '2026-02-02 22:15:00'),
    (4, '2026-02-02 13:00:00', '2026-02-02 15:50:00'),
    (5, '2026-02-03 11:00:00', '2026-02-03 12:35:00');

-- =========================
-- SEAT (물리적 좌석 마스터)
-- =========================
INSERT INTO seat (row_no, seat_no, seat_type) VALUES
    ('A', '1', 'NORMAL'),  -- 1
    ('A', '2', 'NORMAL'),  -- 2
    ('A', '3', 'NORMAL'),  -- 3
    ('A', '4', 'NORMAL'),  -- 4
    ('B', '1', 'VIP'),     -- 5
    ('B', '2', 'VIP'),     -- 6
    ('B', '3', 'VIP');     -- 7

-- =========================
-- TICKET (회차 × 좌석 조합)
-- =========================
INSERT INTO ticket (schedule_seq, seat_seq, price, status) VALUES
-- 어벤져스 1회차 (schedule 1)
(1, 1, 12000, 'AVAILABLE'),  -- 1
(1, 2, 12000, 'AVAILABLE'),  -- 2
(1, 3, 12000, 'SOLD'),       -- 3 → 김철수
(1, 4, 15000, 'SOLD'),       -- 4 → 김철수

-- 어벤져스 2회차 (schedule 2)
(2, 5, 12000, 'AVAILABLE'),  -- 5
(2, 6, 12000, 'AVAILABLE'),  -- 6
(2, 7, 15000, 'AVAILABLE'),  -- 7

-- 라라랜드 1회차 (schedule 3)
(3, 1, 13000, 'SOLD'),       -- 8 → 이영희
(3, 2, 13000, 'AVAILABLE'),  -- 9
(3, 3, 16000, 'AVAILABLE'),  -- 10

-- 기생충 1회차 (schedule 4)
(4, 4, 14000, 'AVAILABLE'),  -- 11 → 정다은
(4, 5, 14000, 'AVAILABLE'),  -- 12 → 정다은
(4, 6, 17000, 'AVAILABLE'),  -- 13

-- 인터스텔라 1회차 (schedule 5)
(5, 1, 11000, 'AVAILABLE'),  -- 14
(5, 2, 11000, 'AVAILABLE'),  -- 15 → 최준혁

-- 토이스토리 1회차 (schedule 6)
(6, 1, 10000, 'AVAILABLE'),  -- 16
(6, 2, 10000, 'AVAILABLE'),  -- 17
(6, 3, 10000, 'AVAILABLE');  -- 18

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












