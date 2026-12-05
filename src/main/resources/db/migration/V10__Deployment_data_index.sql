-- Searching deployments filters by the JSON data a deployment contains (task filter-deployments-by-data).
-- jsonb_path_ops is smaller than the default operator class and supports the containment operator @> only, which is
-- all the filter uses.

create index idx_deployment_data on deployment using gin (data jsonb_path_ops);
