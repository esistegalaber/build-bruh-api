package com.egalaber.buildbruh.dsl

import java.time.Instant

/** Everything declared for one `team('<login>')`: its members, projects, builds, servers, deployments, build sets and tokens. */
class TeamDeclaration extends Declared {

    String name
    Instant createdAt
    Map<String, MemberDeclaration> members = [:]
    Map<String, ProjectDeclaration> projects = [:]
    Map<String, BuildDeclaration> builds = [:]
    Map<String, BuildNumberDeclaration> buildNumbers = [:]
    Map<String, ServerDeclaration> servers = [:]
    List<DeploymentDeclaration> deployments = []
    Map<String, BuildSetDeclaration> buildSets = [:]
    Map<String, TokenDeclaration> tokens = [:]
    /** The most recent server and build set: the parents of the deployments and templates declared after them. */
    private ServerDeclaration lastServer
    private BuildSetDeclaration lastBuildSet

    @Override
    protected Map<String, Class> optionTypes() {
        [createdAt: Instant, version: Number]
    }

    @Override
    protected String describe() {
        "team '$name'"
    }

    void member(String login, Map options) {
        declareOnce(members, login, new MemberDeclaration(login: login), options)
    }

    /** Declares a project, or changes the one a build created, for example `project('legacy', active: false)`. */
    void project(String name, Map options) {
        projectNamed(name).apply(options)
    }

    void branch(String project, String name, Map options) {
        projectNamed(project).branch(name).apply(options)
    }

    /** Creates the build and, as the API does, its project and branch. */
    void build(String project, String branch, long number, Map options) {
        BuildDeclaration build = new BuildDeclaration(project: project, branch: branch, number: number)
        declareOnce(builds, build.key(), build, options)
        projectNamed(project).branch(branch)
    }

    /** The row of the `build_number` table, which holds the last number of a branch. Builds don't create one. */
    void buildNumber(String project, String branch, long number, Map options) {
        declareOnce(buildNumbers, "$project/$branch".toString(),
                new BuildNumberDeclaration(project: project, branch: branch, number: number), options)
    }

    void server(String name, Map options) {
        lastServer = declareOnce(servers, name, new ServerDeclaration(name: name), options)
    }

    /** A deployment on the most recent server, containing the builds named by `project/branch#number`. */
    void deployment(Map options, String... buildKeys) {
        if (lastServer == null) {
            throw new DeclarationException("A deployment needs a server above it in team '$name': declare server(...) first")
        }
        DeploymentDeclaration deployment = new DeploymentDeclaration(server: lastServer.name)
        deployment.apply(options)
        deployment.builds.addAll(buildKeys)
        deployments << deployment
    }

    void buildSet(String name, Map options) {
        lastBuildSet = declareOnce(buildSets, name, new BuildSetDeclaration(name: name), options)
    }

    /** A template of the most recent build set. */
    void template(String project, String branch, long number, Map options) {
        if (lastBuildSet == null) {
            throw new DeclarationException("A template needs a build set above it in team '$name': declare buildSet(...) first")
        }
        lastBuildSet.template(project, branch, number, options)
    }

    /** `token 'ci', secret: 'bruh_…'`: the secret must start with `bruh_`, which {@link #validate} checks. */
    void token(String name, Map options) {
        declareOnce(tokens, name, new TokenDeclaration(name: name), options)
    }

    /** Applies the options and adds the declaration under `key`, or throws when the Team already declares that key. */
    private <T extends Declared> T declareOnce(Map<String, T> declared, String key, T declaration, Map options) {
        if (declared.containsKey(key)) {
            throw new DeclarationException("Team '$name' declares ${declaration.describe()} twice")
        }
        declaration.apply(options)
        declared[key] = declaration
        declaration
    }

    private ProjectDeclaration projectNamed(String name) {
        projects.computeIfAbsent(name) { new ProjectDeclaration(name: name) }
    }

    /** The mistakes that only show once the whole Team is declared. */
    void validate() {
        Set<String> secrets = []
        tokens.values().each { TokenDeclaration token ->
            String secret = token.secret
            if (secret == null || !secret.startsWith(Tokens.PREFIX) || secret.length() < Tokens.PREFIX.length() + Tokens.PREFIX_LENGTH) {
                throw new DeclarationException("Token '${token.name}' of team '$name' has the secret '$secret', " +
                        "which must start with '${Tokens.PREFIX}' and have at least ${Tokens.PREFIX_LENGTH} characters after it")
            }
            if (!secrets.add(secret)) {
                throw new DeclarationException("Team '$name' declares the secret '$secret' for more than one token")
            }
        }
        deployments.each { DeploymentDeclaration deployment ->
            Set<String> seen = []
            deployment.builds.each { String key ->
                if (!builds.containsKey(key)) {
                    throw new DeclarationException("A deployment on '${deployment.server}' of team '$name' names the unknown build '$key'")
                }
                if (!seen.add(key)) {
                    throw new DeclarationException("A deployment on '${deployment.server}' of team '$name' names the build '$key' twice")
                }
            }
        }
    }
}
