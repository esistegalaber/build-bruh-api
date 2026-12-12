-- A Team has each project name once and each branch name once per project. The columns' collation
-- case_accent_insensitive makes the indexes case- and accent-insensitive.
create unique index uq_project_team_name on project (team_id, name);
create unique index uq_branch_team_project_name on branch (team_id, project_id, name);
