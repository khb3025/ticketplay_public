--  create database ticketPlay;
--  create user `ticketPlay`@`%` identified By 'ticket123$';
--  grant all privileges on ticketPlay.* TO 'ticketPlay'@'%';

-- =========================
-- USER
-- =========================
CREATE TABLE user (
  user_seq           BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '사용자 PK',
  user_id            VARCHAR(50)  NOT NULL UNIQUE COMMENT '로그인용 사용자 아이디',
  user_name          VARCHAR(50)  NOT NULL COMMENT '사용자 이름',
  user_email         VARCHAR(100) NOT NULL UNIQUE COMMENT '사용자 이메일',
  password           VARCHAR(255) NOT NULL COMMENT '비밀번호(해시 저장)',
  phone              VARCHAR(20)  COMMENT '전화번호',
  birth              DATE COMMENT '생년월일',
  sex                VARCHAR(10)  COMMENT '성별',
  personal_info_agree BOOLEAN     COMMENT '개인정보 동의 여부',
  marketing_agree    BOOLEAN      COMMENT '마켓팅 정보 수신 동의 여부',
  role               VARCHAR(20)  NOT NULL DEFAULT 'USER' COMMENT '권한'
) COMMENT='사용자 정보';

-- =========================
-- WORK (작품)
-- =========================
CREATE TABLE work (
  work_seq BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '작품 PK',
  work_name VARCHAR(100) NOT NULL COMMENT '작품명',
  age_limit INT COMMENT '관람 등급',
  category VARCHAR(50) COMMENT '카테고리',
  poster_url VARCHAR(255) COMMENT '포스터 이미지 URL',
  running_time INT COMMENT '상영 시간(분)'
) COMMENT='상영 작품 정보';

-- =========================
-- schedule (회차)
-- =========================
CREATE TABLE schedule (
  schedule_seq BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '회차 PK',
  work_seq BIGINT NOT NULL COMMENT '작품 FK',
  start_time DATETIME NOT NULL COMMENT '상영 시작 시간',
  end_time DATETIME NOT NULL COMMENT '상영 종료 시간',
  CONSTRAINT fk_schedule_work
    FOREIGN KEY (work_seq)
    REFERENCES work(work_seq)
    ON DELETE CASCADE
) COMMENT='작품별 상영 회차';

-- =========================
-- seat (좌석 마스터)
-- =========================
CREATE TABLE seat (
  seat_seq BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '좌석 PK',
  row_no VARCHAR(10) NOT NULL COMMENT '좌석 행',
  seat_no VARCHAR(10) NOT NULL COMMENT '좌석 번호',
  seat_type VARCHAR(10) NOT NULL COMMENT '좌석 타입(NORMAL, VIP)'
) COMMENT='좌석 마스터 정보';

-- =========================
-- ticket (회차별 좌석 상태)
-- =========================
CREATE TABLE ticket (
  ticket_seq BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '티켓 PK',
  schedule_seq BIGINT NOT NULL COMMENT '회차 FK',
  seat_seq BIGINT NOT NULL COMMENT '좌석 FK',
  price INT NOT NULL COMMENT '좌석 가격',
  status ENUM(
    'AVAILABLE',
    'RESERVED',
    'SOLD'
  ) NOT NULL COMMENT 'AVAILABLE:예매가능, RESERVED:임시예약, SOLD:판매완료',
  CONSTRAINT fk_ticket_schedule
    FOREIGN KEY (schedule_seq)
    REFERENCES schedule(schedule_seq)
    ON DELETE CASCADE,
  CONSTRAINT fk_ticket_seat
    FOREIGN KEY (seat_seq)
    REFERENCES seat(seat_seq)
    ON DELETE CASCADE,
  CONSTRAINT uq_schedule_seat
    UNIQUE (schedule_seq, seat_seq)
) COMMENT='회차별 좌석 티켓 상태';

-- =========================
-- RESERVATION (예약 헤더)
-- =========================
CREATE TABLE reservation (
  reservation_seq BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '예약 PK',
  user_seq BIGINT NOT NULL COMMENT '예약자 FK',
  status ENUM(
    'PENDING',
    'CONFIRMED',
    'CANCELED'
  ) NOT NULL COMMENT 'PENDING:결제대기, CONFIRMED:결제완료, CANCELED:예약취소',
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '예약 생성 시간',
  CONSTRAINT fk_reservation_user
    FOREIGN KEY (user_seq)
    REFERENCES user(user_seq)
    ON DELETE CASCADE
) COMMENT='예약 정보 헤더';

-- =========================
-- RESERVATION ITEMS (예약 상세)
-- =========================
CREATE TABLE reservation_item (
  reservation_seq BIGINT NOT NULL COMMENT '예약 FK',
  ticket_seq BIGINT NOT NULL COMMENT '티켓 FK',
  PRIMARY KEY (reservation_seq, ticket_seq),
  CONSTRAINT fk_res_item_reservation
    FOREIGN KEY (reservation_seq)
    REFERENCES reservation(reservation_seq)
    ON DELETE CASCADE,
  CONSTRAINT fk_res_item_ticket
    FOREIGN KEY (ticket_seq)
    REFERENCES ticket(ticket_seq)
    ON DELETE CASCADE
) COMMENT='예약별 티켓 상세';
