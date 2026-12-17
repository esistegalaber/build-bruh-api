package com.egalaber.buildbruh.dsl

/** What the last write wrote: the generated ids, by the names the declaration gave. */
class WrittenState {

    private final Map<List, Long> ids = [:]
    private final Map<List, List<Long>> deployments = [:]

    void put(List key, long id) {
        ids[key] = id
    }

    void putDeployment(String team, String server, long id) {
        deployments.computeIfAbsent(['deployment', team, server]) { [] } << id
    }

    /** The id of the row written for `key`, such as `['build', team, project, branch, number]`. */
    long id(List key) {
        Long id = ids[key]
        if (id == null) {
            throw new IllegalStateException("Nothing was declared and written for ${key.join(' / ')}")
        }
        id
    }

    /** The ids of the deployments on a server, in the order they were declared. */
    List<Long> deploymentIds(String team, String server) {
        List<Long> found = deployments[['deployment', team, server]]
        if (found == null) {
            throw new IllegalStateException("No deployments of server '$server' in team '$team' were declared and written")
        }
        found.asImmutable()
    }
}
