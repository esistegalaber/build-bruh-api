package com.egalaber.buildbruh.dsl

import groovy.json.JsonOutput
import java.sql.Connection
import java.sql.PreparedStatement
import java.sql.ResultSet
import java.sql.Timestamp
import java.time.Instant
import java.time.temporal.ChronoUnit

/** Writes a checked declaration with plain JDBC on the connection it is given, which it neither commits nor closes. */
class StateWriter {

    private final Connection connection
    private final WrittenState written = new WrittenState()
    /** One instant for the whole write: the default of every timestamp. */
    private final Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS)
    private long providerIdCounter = 1
    private final Map<String, Long> userIds = [:]

    StateWriter(Connection connection) {
        this.connection = connection
    }

    /** The provider ids are text: the counter in decimal, unique across Teams and users. */
    private String nextProviderId() {
        String.valueOf(providerIdCounter++)
    }

    WrittenState write(StateDeclaration state) {
        state.teams.values().each { writeTeam(it) }
        written
    }

    private void writeTeam(TeamDeclaration team) {
        String name = team.name
        long teamId = insert('team', [provider: 'github', provider_id: nextProviderId(), login: name,
                                      created_at: team.createdAt ?: now, version: team.version])
        written.put(['team', name], teamId)

        Long firstUserId = null
        team.members.values().each { MemberDeclaration member ->
            long userId = userId(member.login, member.version)
            long memberId = insert('team_member', [team_id: teamId, user_id: userId, joined_at: member.joinedAt ?: now,
                                                   version: member.version])
            written.put(['member', name, member.login], memberId)
            firstUserId = firstUserId ?: userId
        }

        team.projects.values().each { ProjectDeclaration project ->
            long projectId = insert('project', [name: project.name, active: project.active, team_id: teamId, version: project.version])
            written.put(['project', name, project.name], projectId)
            project.branches.values().each { BranchDeclaration branch ->
                long branchId = insert('branch', [name: branch.name, project_id: projectId, active: branch.active,
                                                  team_id: teamId, version: branch.version])
                written.put(['branch', name, project.name, branch.name], branchId)
            }
        }

        Map<String, Long> buildIds = [:]
        team.builds.values().each { BuildDeclaration build ->
            long id = insert('build', [project: build.project, branch: build.branch, build_number: build.number,
                                       team_id: teamId, data: build.data, version: build.version])
            buildIds[build.key()] = id
            written.put(['build', name, build.project, build.branch, build.number], id)
        }
        team.buildNumbers.values().each { BuildNumberDeclaration number ->
            long id = insert('build_number', [project: number.project, branch: number.branch, number: number.number,
                                              team_id: teamId, version: number.version])
            written.put(['buildNumber', name, number.project, number.branch], id)
        }

        Map<String, Long> serverIds = [:]
        team.servers.values().each { ServerDeclaration server ->
            long id = insert('server', [name: server.name, team_id: teamId, version: server.version])
            serverIds[server.name] = id
            written.put(['server', name, server.name], id)
        }
        team.deployments.each { DeploymentDeclaration deployment ->
            long id = insert('deployment', [deployed_at: deployment.deployedAt ?: now, server_id: serverIds[deployment.server],
                                            team_id: teamId, data: deployment.data, version: deployment.version])
            written.putDeployment(name, deployment.server, id)
            deployment.builds.each { String key ->
                insert('deployed_builds', [deployment_id: id, build_id: buildIds[key]], false)
            }
        }

        team.buildSets.values().each { BuildSetDeclaration buildSet ->
            long id = insert('build_set_template', [name: buildSet.name, team_id: teamId, version: buildSet.version])
            written.put(['buildSet', name, buildSet.name], id)
            buildSet.templates.each { TemplateDeclaration template ->
                insert('build_template', [project: template.project, branch: template.branch, build_number: template.number,
                                          build_set_template_id: id, team_id: teamId, data: template.data, version: template.version])
            }
        }

        team.tokens.values().each { TokenDeclaration token ->
            long creator = firstUserId ?: (firstUserId = adminOf(team, teamId))
            long id = insert('token', [team_id: teamId, name: token.name, prefix: Tokens.prefix(token.secret),
                                       secret_hash: Tokens.hash(token.secret), created_by: creator,
                                       created_at: token.createdAt ?: now, revoked_at: token.revokedAt, version: token.version])
            written.put(['token', name, token.name], id)
        }
    }

    /** The Team's `<team>-admin`, a member of it, made when the first token without a declared member needs one. */
    private long adminOf(TeamDeclaration team, long teamId) {
        String login = team.name + '-admin'
        long userId = userId(login, null)
        long memberId = insert('team_member', [team_id: teamId, user_id: userId, joined_at: now])
        written.put(['member', team.name, login], memberId)
        userId
    }

    /** One user per login across the whole declaration, so that a person can be a member of several Teams. */
    private long userId(String login, Long version) {
        userIds.computeIfAbsent(login) {
            insert('app_user', [provider: 'github', provider_user_id: nextProviderId(), login: login,
                                created_at: now, last_sign_in_at: now, version: version])
        }
    }

    /** Inserts a row with the columns that are set; a column without a value keeps the database's default. */
    private long insert(String table, Map<String, Object> columns, boolean returnId = true) {
        List<String> names = columns.findAll { it.value != null }.keySet().toList()
        String placeholders = names.collect { it == 'data' ? 'cast(? as jsonb)' : '?' }.join(', ')
        String sql = "insert into $table (${names.join(', ')}) values ($placeholders)" + (returnId ? ' returning id' : '')
        PreparedStatement statement = connection.prepareStatement(sql)
        try {
            names.eachWithIndex { String column, int index -> statement.setObject(index + 1, convert(columns[column])) }
            if (!returnId) {
                statement.executeUpdate()
                return 0L
            }
            ResultSet result = statement.executeQuery()
            try {
                result.next()
                return result.getLong(1)
            } finally {
                result.close()
            }
        } finally {
            statement.close()
        }
    }

    private static Object convert(Object value) {
        switch (value) {
            case Instant: return Timestamp.from((Instant) value)
            case Map: return JsonOutput.toJson(value)
            case CharSequence: return value.toString()
            default: return value
        }
    }
}
