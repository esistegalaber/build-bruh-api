-- STUB for the red commit of task team-scoped-data: only so that testdata.sql loads. The implementer replaces this file:
-- V6 deletes all core rows, then adds team_id (bigint not null, foreign key to team(id), index fk_<table>_team) to the 12
-- entity tables, makes the unique indexes per Team and setting's primary key (team_id, setting_key).
alter table build_number add column team_id bigint;
alter table build add column team_id bigint;
alter table build_label add column team_id bigint;
alter table build_set_template add column team_id bigint;
alter table build_template add column team_id bigint;
alter table project add column team_id bigint;
alter table branch add column team_id bigint;
alter table server add column team_id bigint;
alter table deployment add column team_id bigint;
alter table deployment_label add column team_id bigint;
alter table label_definition add column team_id bigint;
alter table setting add column team_id bigint;
