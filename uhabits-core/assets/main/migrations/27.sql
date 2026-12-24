alter table habits add column slots text not null default '';
create table if not exists slot_checks (habit text not null, date integer not null, mask integer not null, primary key (habit, date));
