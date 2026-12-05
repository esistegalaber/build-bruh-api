-- Builds, deployments and build templates store the free-form JSON `data` of CI (task store-data). The label tables
-- that came before it are dropped without converting their contents, as are the label definitions and the settings,
-- which nothing reads any more. Dropping a table drops its indexes with it.

alter table build add column data jsonb not null default '{}';
alter table deployment add column data jsonb not null default '{}';
alter table build_template add column data jsonb not null default '{}';

drop table build_label;
drop table deployment_label;
drop table build_template_labels;
drop table label_definition_allowed_value;
drop table label_definition_value_style;
drop table label_definition;
drop table setting;
