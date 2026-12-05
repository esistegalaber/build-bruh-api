-- Searching builds, and resolving build sets, filter by the JSON data a build contains (task filter-builds-by-data).
-- jsonb_path_ops is smaller than the default operator class and supports the containment operator @> only, which is
-- all the filter uses.

create index idx_build_data on build using gin (data jsonb_path_ops);
