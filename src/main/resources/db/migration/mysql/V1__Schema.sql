-- The clean schema (issue #52): the same tables as the earlier migrations V1_1 to V1_3, in syntax that runs without
-- warnings on MariaDB 12.3 and MySQL 9.7. Every table names its character set and collation, so the result doesn't
-- depend on how the database was created. utf8mb4_unicode_520_ci is the same implementation on both databases:
-- case- and accent-insensitive, and keys and values are unique ignoring case and accents.

create table build_number
(
    id      bigint       not null auto_increment,
    branch  varchar(255) not null,
    number  bigint       not null,
    project varchar(255) not null,
    primary key (id)
) default charset = utf8mb4 collate = utf8mb4_unicode_520_ci;
create unique index idx_project_branch on build_number (project, branch);

create table build
(
    id           bigint       not null auto_increment,
    branch       varchar(255) not null,
    build_number bigint       not null,
    project      varchar(255) not null,
    primary key (id)
) default charset = utf8mb4 collate = utf8mb4_unicode_520_ci;
create unique index idx_build_project_branch_number on build (project, branch, build_number);

create table build_label
(
    id          bigint       not null auto_increment,
    label_key   varchar(255) not null,
    label_value varchar(255) not null,
    build_id    bigint       not null,
    primary key (id),
    key fk_build (build_id),
    constraint fk_build foreign key (build_id) references build (id)
) default charset = utf8mb4 collate = utf8mb4_unicode_520_ci;
create index idx_build_label_key on build_label (label_key);

create table build_set_template
(
    id   bigint       not null auto_increment,
    name varchar(255) not null,
    primary key (id)
) default charset = utf8mb4 collate = utf8mb4_unicode_520_ci;
create unique index unq_env_name on build_set_template (name);

create table build_template
(
    id                    bigint not null auto_increment,
    branch                varchar(255) default null,
    project               varchar(255) default null,
    build_number          bigint,
    build_set_template_id bigint not null,
    primary key (id),
    key fk_build_set_template (build_set_template_id),
    constraint fk_build_set_template foreign key (build_set_template_id) references build_set_template (id)
) default charset = utf8mb4 collate = utf8mb4_unicode_520_ci;

create table build_template_labels
(
    build_template_id bigint       not null,
    labels            varchar(255)          default null,
    labels_key        varchar(255) not null default '',
    primary key (build_template_id, labels_key),
    constraint fk_build_template foreign key (build_template_id) references build_template (id)
) default charset = utf8mb4 collate = utf8mb4_unicode_520_ci;

create table project
(
    id     bigint       not null auto_increment,
    name   varchar(255) not null,
    active boolean      not null default true,
    primary key (id)
) default charset = utf8mb4 collate = utf8mb4_unicode_520_ci;

create table branch
(
    id         bigint       not null auto_increment,
    name       varchar(255) not null,
    project_id bigint       not null,
    active     boolean      not null default true,
    primary key (id),
    constraint fk_project_id foreign key (project_id) references project (id)
) default charset = utf8mb4 collate = utf8mb4_unicode_520_ci;

create table server
(
    id          bigint       not null auto_increment,
    name        varchar(255) not null,
    nick_name   varchar(255) null,
    description varchar(999) null,
    primary key (id)
) default charset = utf8mb4 collate = utf8mb4_unicode_520_ci;
create unique index unq_server_name on server (name);

create table deployment
(
    id          bigint   not null auto_increment,
    deployed_at datetime not null,
    server_id   bigint   not null,
    primary key (id),
    constraint fk_deploy_server foreign key (server_id) references server (id)
) default charset = utf8mb4 collate = utf8mb4_unicode_520_ci;

create table deployed_builds
(
    deployment_id bigint not null,
    build_id      bigint not null,
    constraint fk_deployment_id foreign key (deployment_id) references deployment (id) on delete cascade,
    constraint fk_build_id foreign key (build_id) references build (id) on delete cascade
) default charset = utf8mb4 collate = utf8mb4_unicode_520_ci;

create table deployment_label
(
    id            bigint       not null auto_increment,
    label_key     varchar(255) not null,
    label_value   varchar(255) not null,
    deployment_id bigint       not null,
    primary key (id),
    key fk_deployment (deployment_id),
    constraint fk_deployment foreign key (deployment_id) references deployment (id) on delete cascade
) default charset = utf8mb4 collate = utf8mb4_unicode_520_ci;
create index idx_deployment_label_key on deployment_label (label_key);

-- Optional label definitions (issue #7): a type, allowed values and a display style per label key.
create table label_definition
(
    id                    bigint       not null auto_increment,
    label_key             varchar(255) not null,
    display_name          varchar(255)          default null,
    description           varchar(1024)         default null,
    applies_to_build      boolean      not null default true,
    applies_to_deployment boolean      not null default true,
    label_type            varchar(32)  not null default 'STRING',
    pattern               varchar(1024)         default null,
    style                 varchar(32)           default null,
    primary key (id)
) default charset = utf8mb4 collate = utf8mb4_unicode_520_ci;
create unique index unq_label_definition_key on label_definition (label_key);

create table label_definition_allowed_value
(
    label_definition_id bigint       not null,
    position            int          not null,
    label_value         varchar(255) not null,
    primary key (label_definition_id, position),
    constraint fk_allowed_value_definition foreign key (label_definition_id) references label_definition (id)
) default charset = utf8mb4 collate = utf8mb4_unicode_520_ci;

create table label_definition_value_style
(
    label_definition_id bigint       not null,
    label_value         varchar(255) not null,
    style               varchar(32)  not null,
    primary key (label_definition_id, label_value),
    constraint fk_value_style_definition foreign key (label_definition_id) references label_definition (id)
) default charset = utf8mb4 collate = utf8mb4_unicode_520_ci;

-- Instance-wide settings as key/value pairs, e.g. `label.validation` (issue #7).
create table setting
(
    setting_key   varchar(64)  not null,
    setting_value varchar(255) not null,
    primary key (setting_key)
) default charset = utf8mb4 collate = utf8mb4_unicode_520_ci;
