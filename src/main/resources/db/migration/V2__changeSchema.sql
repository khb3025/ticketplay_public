-- 1. ticket - reservation_item - reservation
alter table reservation_item drop foreign key fk_res_item_reservation;
alter table reservation_item drop foreign key fk_res_item_ticket;
ALTER TABLE reservation_item DROP INDEX fk_res_item_ticket;
alter table reservation_item drop primary key;
alter table reservation_item change column ticket_seq ticket_seq bigint not null comment '티켓 FK';
alter table reservation_item add column reservation_item_seq bigint auto_increment
    primary key comment '예약-아이템 PK' first;
alter table reservation_item add foreign key (reservation_seq) references reservation(reservation_seq);
alter table reservation_item add foreign key (ticket_seq) references ticket(ticket_seq);
alter table reservation_item add unique (reservation_seq, ticket_seq);

-- 2. schedule
alter table schedule change column schedule_seq schedule_seq bigint auto_increment comment '회차 PK';
alter table schedule drop foreign key fk_schedule_work;
alter table schedule drop index fk_schedule_work;
alter table schedule add foreign key (work_seq) references work(work_seq);


ALTER TABLE ticket CHANGE COLUMN schedule_seq schedule_seq BIGINT NOT NULL COMMENT '회차 FK';
ALTER TABLE ticket ADD FOREIGN KEY (schedule_seq) REFERENCES schedule(schedule_seq) ON DELETE CASCADE;
