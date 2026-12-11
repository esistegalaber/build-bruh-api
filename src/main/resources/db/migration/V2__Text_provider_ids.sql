-- Bitbucket's ids are UUIDs, so the provider's ids are text.
alter table app_user alter column provider_user_id type varchar(255) collate case_accent_insensitive using provider_user_id::text;
alter table team alter column provider_id type varchar(255) collate case_accent_insensitive using provider_id::text;
