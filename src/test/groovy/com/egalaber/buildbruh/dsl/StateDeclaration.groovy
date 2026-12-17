package com.egalaber.buildbruh.dsl

/** The Teams a spec declares and what they own, in the order they were declared. */
class StateDeclaration {

    Map<String, TeamDeclaration> teams = [:]
    /** The most recent `team`: the one every chained call below it belongs to. */
    private TeamDeclaration current

    void team(String name, Map options) {
        if (!name?.trim()) {
            throw new DeclarationException('A team needs a name')
        }
        if (teams.containsKey(name)) {
            throw new DeclarationException("Team '$name' is declared twice")
        }
        TeamDeclaration team = new TeamDeclaration(name: name)
        team.apply(options)
        teams[name] = team
        current = team
    }

    /** The Team a call named `call` belongs to, or a {@link DeclarationException} naming the call when no `team` is above it. */
    TeamDeclaration current(String call) {
        if (current == null) {
            throw new DeclarationException("$call needs a team above it: declare team(...) first")
        }
        current
    }

    /** Checks the declaration as a whole, so that nothing is written for a declaration with a mistake. */
    void validate() {
        teams.values()*.validate()
    }
}
