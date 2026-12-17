package com.egalaber.buildbruh.dsl

import groovy.transform.NamedParam
import groovy.transform.NamedParams
import java.sql.Connection
import java.time.Instant

/**
 * The DSL: chained methods that declare the database state a spec needs, and lookups of the ids of the rows written for
 * it. A spec extends {@link AbstractBuildBruhSpec}, which calls `buildBruhState()` once, and resets the database and
 * writes the declared state before every test.
 *
 * <pre>
 * class BuildsSpec extends AbstractBuildBruhSpec {
 *     {@literal @}TypeChecked
 *     void buildBruhState() {
 *         team('test-team').build('backend', 'main', 1, data: [qa: 'passed']).server('prod-1').deployment('backend/main#1')
 *     }
 * }
 * </pre>
 *
 * Every method returns the trait, so calls chain. A call belongs to the most recent `team` above it, a `deployment` to
 * the most recent `server`, a `template` to the most recent `buildSet`. Required values are positional, optional ones
 * are named options.
 */
trait BuildBruhState {

    /** What `AbstractBuildBruhSpec` hands over to the test instances: leave it alone. */
    DeclaredState buildBruhDeclared = new DeclaredState()

    /** Declares the state of the spec with the chained methods of this trait. Called once, in `setupSpec`. */
    abstract void buildBruhState()

    /** A connection to the database. Used for the reset and write before every test, then closed. */
    abstract Connection buildBruhConnection()

    // Declaration

    BuildBruhState team(
            @NamedParams([
                    @NamedParam(value = 'createdAt', type = Instant),
                    @NamedParam(value = 'version', type = Number),
            ]) Map options = [:], String name) {
        buildBruhDeclared.declaration.team(name, options)
        this
    }

    BuildBruhState member(
            @NamedParams([
                    @NamedParam(value = 'joinedAt', type = Instant),
                    @NamedParam(value = 'version', type = Number),
            ]) Map options = [:], String login) {
        currentTeam("member('$login')").member(login, options)
        this
    }

    BuildBruhState project(
            @NamedParams([
                    @NamedParam(value = 'active', type = Boolean),
                    @NamedParam(value = 'version', type = Number),
            ]) Map options = [:], String name) {
        currentTeam("project('$name')").project(name, options)
        this
    }

    BuildBruhState branch(
            @NamedParams([
                    @NamedParam(value = 'active', type = Boolean),
                    @NamedParam(value = 'version', type = Number),
            ]) Map options = [:], String project, String name) {
        currentTeam("branch('$project', '$name')").branch(project, name, options)
        this
    }

    BuildBruhState build(
            @NamedParams([
                    @NamedParam(value = 'data', type = Map),
                    @NamedParam(value = 'version', type = Number),
            ]) Map options = [:], String project, String branch, long number) {
        currentTeam("build('$project', '$branch', $number)").build(project, branch, number, options)
        this
    }

    BuildBruhState buildNumber(
            @NamedParams([
                    @NamedParam(value = 'version', type = Number),
            ]) Map options = [:], String project, String branch, long number) {
        currentTeam("buildNumber('$project', '$branch', $number)")
                .buildNumber(project, branch, number, options)
        this
    }

    BuildBruhState server(
            @NamedParams([
                    @NamedParam(value = 'version', type = Number),
            ]) Map options = [:], String name) {
        currentTeam("server('$name')").server(name, options)
        this
    }

    /** A deployment on the most recent `server`, of the builds named `project/branch#number` of the same Team. */
    BuildBruhState deployment(
            @NamedParams([
                    @NamedParam(value = 'deployedAt', type = Instant),
                    @NamedParam(value = 'data', type = Map),
                    @NamedParam(value = 'version', type = Number),
            ]) Map options = [:], String... builds) {
        currentTeam('deployment(...)').deployment(options, builds)
        this
    }

    BuildBruhState buildSet(
            @NamedParams([
                    @NamedParam(value = 'version', type = Number),
            ]) Map options = [:], String name) {
        currentTeam("buildSet('$name')").buildSet(name, options)
        this
    }

    /** A template of the most recent `buildSet`. */
    BuildBruhState template(
            @NamedParams([
                    @NamedParam(value = 'data', type = Map),
                    @NamedParam(value = 'version', type = Number),
            ]) Map options = [:], String project, String branch, long number) {
        currentTeam("template('$project', '$branch', $number)").template(project, branch, number, options)
        this
    }

    /** A token of the Team; its `secret` starts with `bruh_`. */
    BuildBruhState token(
            @NamedParams([
                    @NamedParam(value = 'secret', type = CharSequence, required = true),
                    @NamedParam(value = 'createdAt', type = Instant),
                    @NamedParam(value = 'revokedAt', type = Instant),
            ]) Map options, String name) {
        currentTeam("token('$name')").token(name, options)
        this
    }

    // Lookups of the ids of the rows the last write made, by the names they were declared with

    long teamId(String team) {
        lastWrite().id(['team', team])
    }

    long memberId(String team, String login) {
        lastWrite().id(['member', team, login])
    }

    long projectId(String team, String project) {
        lastWrite().id(['project', team, project])
    }

    long branchId(String team, String project, String branch) {
        lastWrite().id(['branch', team, project, branch])
    }

    long buildId(String team, String project, String branch, long number) {
        lastWrite().id(['build', team, project, branch, number])
    }

    long buildNumberId(String team, String project, String branch) {
        lastWrite().id(['buildNumber', team, project, branch])
    }

    long serverId(String team, String server) {
        lastWrite().id(['server', team, server])
    }

    /** The ids of the deployments on a server, in the order they were declared. */
    List<Long> deploymentIds(String team, String server) {
        lastWrite().deploymentIds(team, server)
    }

    long buildSetId(String team, String name) {
        lastWrite().id(['buildSet', team, name])
    }

    long tokenId(String team, String name) {
        lastWrite().id(['token', team, name])
    }

    /** The Team the call named `call` belongs to: the most recent `team`. */
    private TeamDeclaration currentTeam(String call) {
        buildBruhDeclared.declaration.current(call)
    }

    /** The ids of the last write. */
    private WrittenState lastWrite() {
        buildBruhDeclared.written()
    }
}
