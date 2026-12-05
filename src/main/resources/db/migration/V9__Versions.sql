-- Optimistic locking: every row carries the version Hibernate checks on update, so a write based on a stale read fails.
-- Existing rows start at 0.
alter table app_user add column version bigint not null default 0;
alter table branch add column version bigint not null default 0;
alter table build add column version bigint not null default 0;
alter table build_number add column version bigint not null default 0;
alter table build_set_template add column version bigint not null default 0;
alter table build_template add column version bigint not null default 0;
alter table deployment add column version bigint not null default 0;
alter table project add column version bigint not null default 0;
alter table server add column version bigint not null default 0;
alter table team add column version bigint not null default 0;
alter table team_member add column version bigint not null default 0;
alter table token add column version bigint not null default 0;
