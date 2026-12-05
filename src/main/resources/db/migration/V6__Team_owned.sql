-- Every core row belongs to one Team (task team-scoped-data). Existing core rows have no owner, so they are deleted
-- first, children before parents. A fresh database has none.
delete from deployed_builds;
delete from deployment_label;
delete from deployment;
delete from build_label;
delete from build;
delete from build_template_labels;
delete from build_template;
delete from build_set_template;
delete from label_definition_allowed_value;
delete from label_definition_value_style;
delete from label_definition;
delete from setting;
delete from branch;
delete from project;
delete from server;
delete from build_number;

-- team_id on the 12 entity tables: not null, a foreign key to team and an index. The 4 collection and join tables
-- (build_template_labels, deployed_builds, label_definition_allowed_value, label_definition_value_style) load through
-- their owner and don't get one.
alter table build_number add column team_id bigint not null;
alter table build_number add constraint fk_build_number_team foreign key (team_id) references team (id);
create index fk_build_number_team on build_number (team_id);
alter table build add column team_id bigint not null;
alter table build add constraint fk_build_team foreign key (team_id) references team (id);
create index fk_build_team on build (team_id);
alter table build_label add column team_id bigint not null;
alter table build_label add constraint fk_build_label_team foreign key (team_id) references team (id);
create index fk_build_label_team on build_label (team_id);
alter table build_set_template add column team_id bigint not null;
alter table build_set_template add constraint fk_build_set_template_team foreign key (team_id) references team (id);
create index fk_build_set_template_team on build_set_template (team_id);
alter table build_template add column team_id bigint not null;
alter table build_template add constraint fk_build_template_team foreign key (team_id) references team (id);
create index fk_build_template_team on build_template (team_id);
alter table project add column team_id bigint not null;
alter table project add constraint fk_project_team foreign key (team_id) references team (id);
create index fk_project_team on project (team_id);
alter table branch add column team_id bigint not null;
alter table branch add constraint fk_branch_team foreign key (team_id) references team (id);
create index fk_branch_team on branch (team_id);
alter table server add column team_id bigint not null;
alter table server add constraint fk_server_team foreign key (team_id) references team (id);
create index fk_server_team on server (team_id);
alter table deployment add column team_id bigint not null;
alter table deployment add constraint fk_deployment_team foreign key (team_id) references team (id);
create index fk_deployment_team on deployment (team_id);
alter table deployment_label add column team_id bigint not null;
alter table deployment_label add constraint fk_deployment_label_team foreign key (team_id) references team (id);
create index fk_deployment_label_team on deployment_label (team_id);
alter table label_definition add column team_id bigint not null;
alter table label_definition add constraint fk_label_definition_team foreign key (team_id) references team (id);
create index fk_label_definition_team on label_definition (team_id);
alter table setting add column team_id bigint not null;
alter table setting add constraint fk_setting_team foreign key (team_id) references team (id);
create index fk_setting_team on setting (team_id);

-- Unique per Team: the unique indexes start with team_id, and so does the key of setting.
drop index unq_server_name;
create unique index unq_server_name on server (team_id, name);
drop index unq_env_name;
create unique index unq_env_name on build_set_template (team_id, name);
drop index unq_label_definition_key;
create unique index unq_label_definition_key on label_definition (team_id, label_key);
drop index idx_project_branch;
create unique index idx_project_branch on build_number (team_id, project, branch);
drop index idx_build_project_branch_number;
create unique index idx_build_project_branch_number on build (team_id, project, branch, build_number);
alter table setting drop constraint setting_pkey;
alter table setting add primary key (team_id, setting_key);
