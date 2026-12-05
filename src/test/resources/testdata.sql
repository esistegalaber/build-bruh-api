-- noinspection SqlWithoutWhereForFile

delete
from deployed_builds;
delete
from deployment;
delete
from server;
delete
from build_template;
delete
from build_set_template;
delete
from build_number;
delete
from build;
delete
from branch;
delete
from project;
delete
from token;
delete
from team_member;
delete
from team;
delete
from app_user;

-- the credentials the REST specs send: BaseRestSpec.TEST_TOKEN_SECRET (the default) and OTHER_TEAM_TOKEN_SECRET (only their
-- SHA-256 is stored), tokens of the Teams test-team and other-team (a provider of their own, so no sign-in spec meets
-- them), made by the user test-user
insert into app_user (id, provider, provider_user_id, login, name, avatar_url, created_at, last_sign_in_at)
values (1, 'test', 1, 'test-user', 'Test User', null, '2026-01-01 00:00:00+00', '2026-01-01 00:00:00+00');

-- the Teams: test-team owns the core rows below, other-team the few at the end of this file
insert into team (id, provider, provider_id, login, avatar_url, created_at)
values (1, 'test', 1, 'test-team', null, '2026-01-01 00:00:00+00'),
       (2, 'test', 2, 'other-team', null, '2026-01-01 00:00:00+00');

insert into token (id, team_id, name, prefix, secret_hash, created_by, created_at, revoked_at)
values (1, 1, 'specs', 'testtoke', 'e839e90fb7252c82d4dca9b9bcbac09b61479b4541905e1883475fc0fe06cb0e', 1,
        '2026-01-01 00:00:00+00', null),
       (2, 2, 'specs', 'othertea', 'bbabbe27bd7480cb65aa482d1660e5b862b0fac6e93375fc0a2457f3818d9025', 1,
        '2026-01-01 00:00:00+00', null);

-- a build count
INSERT INTO build_number (id, branch, number, project, team_id)
VALUES (1, 'main', 10, 'backend', 1),
       (2, 'next', 10, 'backend', 1),
       (3, 'feature/feature-backend', 10, 'backend', 1),
       (4, 'main', 10, 'frontend', 1),
       (5, 'next', 10, 'frontend', 1),
       (6, 'feature/feature-frontend', 10, 'frontend', 1),
       (7, 'main', 10, 'backoffice', 1),
       (8, 'next', 10, 'backoffice', 1),
       (9, 'feature/feature-backoffice', 10, 'backoffice', 1);

INSERT INTO build (id, branch, build_number, project, team_id)
VALUES (21, 'feature-backend', 1, 'backend', 1),
       (22, 'feature-backend', 2, 'backend', 1),
       (23, 'feature-backend', 3, 'backend', 1),
       (24, 'feature-backend', 4, 'backend', 1),
       (25, 'feature-backend', 5, 'backend', 1),
       (26, 'feature-backend', 6, 'backend', 1),
       (27, 'feature-backend', 7, 'backend', 1),
       (28, 'feature-backend', 8, 'backend', 1),
       (29, 'feature-backend', 9, 'backend', 1),
       (30, 'feature-backend', 10, 'backend', 1),
       (1, 'main', 1, 'backend', 1),
       (2, 'main', 2, 'backend', 1),
       (3, 'main', 3, 'backend', 1),
       (4, 'main', 4, 'backend', 1),
       (5, 'main', 5, 'backend', 1),
       (6, 'main', 6, 'backend', 1),
       (7, 'main', 7, 'backend', 1),
       (8, 'main', 8, 'backend', 1),
       (9, 'main', 9, 'backend', 1),
       (10, 'main', 10, 'backend', 1),
       (11, 'next', 1, 'backend', 1),
       (12, 'next', 2, 'backend', 1),
       (13, 'next', 3, 'backend', 1),
       (14, 'next', 4, 'backend', 1),
       (15, 'next', 5, 'backend', 1),
       (16, 'next', 6, 'backend', 1),
       (17, 'next', 7, 'backend', 1),
       (18, 'next', 8, 'backend', 1),
       (19, 'next', 9, 'backend', 1),
       (20, 'next', 10, 'backend', 1),
       (81, 'feature-backoffice', 1, 'backoffice', 1),
       (82, 'feature-backoffice', 2, 'backoffice', 1),
       (83, 'feature-backoffice', 3, 'backoffice', 1),
       (84, 'feature-backoffice', 4, 'backoffice', 1),
       (85, 'feature-backoffice', 5, 'backoffice', 1),
       (86, 'feature-backoffice', 6, 'backoffice', 1),
       (87, 'feature-backoffice', 7, 'backoffice', 1),
       (88, 'feature-backoffice', 8, 'backoffice', 1),
       (89, 'feature-backoffice', 9, 'backoffice', 1),
       (90, 'feature-backoffice', 10, 'backoffice', 1),
       (61, 'main', 1, 'backoffice', 1),
       (62, 'main', 2, 'backoffice', 1),
       (63, 'main', 3, 'backoffice', 1),
       (64, 'main', 4, 'backoffice', 1),
       (65, 'main', 5, 'backoffice', 1),
       (66, 'main', 6, 'backoffice', 1),
       (67, 'main', 7, 'backoffice', 1),
       (68, 'main', 8, 'backoffice', 1),
       (69, 'main', 9, 'backoffice', 1),
       (70, 'main', 10, 'backoffice', 1),
       (71, 'next', 1, 'backoffice', 1),
       (72, 'next', 2, 'backoffice', 1),
       (73, 'next', 3, 'backoffice', 1),
       (74, 'next', 4, 'backoffice', 1),
       (75, 'next', 5, 'backoffice', 1),
       (76, 'next', 6, 'backoffice', 1),
       (77, 'next', 7, 'backoffice', 1),
       (78, 'next', 8, 'backoffice', 1),
       (79, 'next', 9, 'backoffice', 1),
       (80, 'next', 10, 'backoffice', 1),
       (51, 'feature-frontend', 1, 'frontend', 1),
       (52, 'feature-frontend', 2, 'frontend', 1),
       (53, 'feature-frontend', 3, 'frontend', 1),
       (54, 'feature-frontend', 4, 'frontend', 1),
       (55, 'feature-frontend', 5, 'frontend', 1),
       (56, 'feature-frontend', 6, 'frontend', 1),
       (57, 'feature-frontend', 7, 'frontend', 1),
       (58, 'feature-frontend', 8, 'frontend', 1),
       (59, 'feature-frontend', 9, 'frontend', 1),
       (60, 'feature-frontend', 10, 'frontend', 1),
       (31, 'main', 1, 'frontend', 1),
       (32, 'main', 2, 'frontend', 1),
       (33, 'main', 3, 'frontend', 1),
       (34, 'main', 4, 'frontend', 1),
       (35, 'main', 5, 'frontend', 1),
       (36, 'main', 6, 'frontend', 1),
       (37, 'main', 7, 'frontend', 1),
       (38, 'main', 8, 'frontend', 1),
       (39, 'main', 9, 'frontend', 1),
       (40, 'main', 10, 'frontend', 1),
       (41, 'next', 1, 'frontend', 1),
       (42, 'next', 2, 'frontend', 1),
       (43, 'next', 3, 'frontend', 1),
       (44, 'next', 4, 'frontend', 1),
       (45, 'next', 5, 'frontend', 1),
       (46, 'next', 6, 'frontend', 1),
       (47, 'next', 7, 'frontend', 1),
       (48, 'next', 8, 'frontend', 1),
       (49, 'next', 9, 'frontend', 1),
       (50, 'next', 10, 'frontend', 1);

-- environments
INSERT INTO build_set_template (id, name, team_id)
VALUES (1, 'main', 1);
INSERT INTO build_template (id, branch, project, build_set_template_id, build_number, team_id)
VALUES (1, 'main', 'backend', 1, '9', 1);
INSERT INTO build_template (id, branch, project, build_set_template_id, team_id)
VALUES (2, 'main', 'frontend', 1, 1);

INSERT INTO build_set_template (id, name, team_id)
VALUES (2, 'feature-test-stage-1', 1);

INSERT INTO build_set_template (id, name, team_id)
VALUES (3, 'Environment of StageServer', 1);

INSERT INTO project(id, name, active, team_id)
VALUES (1, 'backend', true, 1),
       (2, 'backoffice', true, 1),
       (3, 'frontend', true, 1),
       (4, 'abandoned', false, 1);

INSERT INTO branch(id, name, project_id, active, team_id)
VALUES (1, 'main', 1, true, 1),
       (2, 'next', 1, true, 1),
       (3, 'feature-backend', 1, true, 1),
       (4, 'merged-feature-backend', 1, false, 1),
       (5, 'main', 3, true, 1),
       (6, 'next', 3, true, 1),
       (7, 'feature-frontend', 3, true, 1),
       (8, 'merged-feature-frontend', 3, false, 1),
       (9, 'main', 2, true, 1),
       (10, 'next', 2, true, 1),
       (11, 'feature-backoffice', 2, true, 1),
       (12, 'merged-feature-backoffice', 2, false, 1),
       (13, 'main', 4, true, 1),
       (14, 'merged', 4, false, 1);

INSERT INTO server(id, name, nick_name, description, team_id)
VALUES (1, 'testserver', 'Tester', 'Main Testing Server', 1),
       (2, 'staging', 'Company Staging', 'Main Staging Server', 1),
       (3, 'prod-1', 'Prod', 'Prod-1', 1);

INSERT INTO deployment(id, deployed_at, server_id, team_id)
VALUES (1, NOW() - INTERVAL '1' DAY, 1, 1);
INSERT INTO deployment(id, deployed_at, server_id, team_id)
VALUES (2, NOW() - INTERVAL '2' DAY, 1, 1);
INSERT INTO deployment(id, deployed_at, server_id, team_id)
VALUES (3, NOW() - INTERVAL '3' DAY, 1, 1);
INSERT INTO deployment(id, deployed_at, server_id, team_id)
VALUES (4, NOW() - INTERVAL '4' DAY, 1, 1);
INSERT INTO deployment(id, deployed_at, server_id, team_id)
VALUES (5, NOW() - INTERVAL '5' DAY, 2, 1);
INSERT INTO deployment(id, deployed_at, server_id, team_id)
VALUES (6, NOW() - INTERVAL '6' DAY, 1, 1);
INSERT INTO deployment(id, deployed_at, server_id, team_id)
VALUES (7, NOW() - INTERVAL '7' DAY, 1, 1);
INSERT INTO deployment(id, deployed_at, server_id, team_id)
VALUES (8, NOW() - INTERVAL '8' DAY, 1, 1);
INSERT INTO deployment(id, deployed_at, server_id, team_id)
VALUES (9, NOW() - INTERVAL '9' DAY, 1, 1);
INSERT INTO deployment(id, deployed_at, server_id, team_id)
VALUES (10, NOW() - INTERVAL '10' DAY, 1, 1);
INSERT INTO deployment(id, deployed_at, server_id, team_id)
VALUES (11, NOW() - INTERVAL '11' DAY, 1, 1);

INSERT INTO deployed_builds(deployment_id, build_id)
VALUES (1, 10),
       (1, 40),
       (1, 70),
       (2, 9),
       (2, 39),
       (2, 69),
       (3, 8),
       (3, 38),
       (3, 68),
       (4, 7),
       (4, 37),
       (4, 67),
       (5, 6),
       (5, 36),
       (5, 66),
       (6, 30),
       (6, 60),
       (6, 90),
       (7, 80),
       (7, 50),
       (7, 20),
       (8, 81),
       (8, 51),
       (8, 21),
       (9, 82),
       (9, 52),
       (9, 22),
       (10, 83),
       (10, 53),
       (10, 23),
       (11, 84),
       (11, 54),
       (11, 24)
;

-- other-team: a project backend (as test-team has) with its branch and a server of its own. The server's name differs from
-- test-team's: unique indexes are per Team only from V6 on
insert into project(id, name, active, team_id)
values (5, 'backend', true, 2);

insert into branch(id, name, project_id, active, team_id)
values (15, 'main', 5, true, 2);

insert into server(id, name, nick_name, description, team_id)
values (4, 'other-server', 'Other', 'Server of other-team', 2);

