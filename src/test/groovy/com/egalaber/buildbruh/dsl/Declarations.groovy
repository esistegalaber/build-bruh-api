package com.egalaber.buildbruh.dsl

import java.time.Instant

/**
 * What every declared entity can set: its `version` (build, deployment and template add `data`). The options a chained call
 * gives arrive as a map: {@link #apply} checks each key and value type against {@link #optionTypes} and sets the property.
 */
abstract class Declared {

    Long version

    /** The options this kind of entity takes, with the type of each value. */
    protected Map<String, Class> optionTypes() {
        [version: Number]
    }

    /** A short description of the entity for messages, such as `build 'backend/main#1'`. */
    protected abstract String describe()

    /** Sets the given options, or throws a {@link DeclarationException} naming the first unknown one or the first of the wrong type. */
    void apply(Map options) {
        Map<String, Class> known = optionTypes()
        options.each { Object key, Object value ->
            Class type = known[key]
            if (type == null) {
                throw new DeclarationException("The ${describe()} has the unknown option '$key'; the options are ${known.keySet().join(', ')}")
            }
            if (value != null && !type.isInstance(value)) {
                throw new DeclarationException("The option '$key' of the ${describe()} must be a ${type.simpleName}, not a ${value.getClass().simpleName}")
            }
            this[(String) key] = value instanceof Number ? ((Number) value).longValue() : value
        }
    }
}

class MemberDeclaration extends Declared {

    String login
    Instant joinedAt

    @Override
    protected Map<String, Class> optionTypes() {
        [joinedAt: Instant, version: Number]
    }

    @Override
    protected String describe() {
        "member '$login'"
    }
}

class BranchDeclaration extends Declared {

    String project
    String name
    boolean active = true

    @Override
    protected Map<String, Class> optionTypes() {
        [active: Boolean, version: Number]
    }

    @Override
    protected String describe() {
        "branch '$project/$name'"
    }
}

class ProjectDeclaration extends Declared {

    String name
    boolean active = true
    Map<String, BranchDeclaration> branches = [:]

    @Override
    protected Map<String, Class> optionTypes() {
        [active: Boolean, version: Number]
    }

    @Override
    protected String describe() {
        "project '$name'"
    }

    BranchDeclaration branch(String name) {
        branches.computeIfAbsent(name) { new BranchDeclaration(project: this.name, name: name) }
    }
}

/** A build or a build set's template: both name a build by project, branch and number, and take `data`. */
abstract class BuildReference extends Declared {

    String project
    String branch
    long number
    Map data

    String key() {
        "$project/$branch#$number"
    }

    @Override
    protected Map<String, Class> optionTypes() {
        [data: Map, version: Number]
    }
}

class BuildDeclaration extends BuildReference {

    @Override
    protected String describe() {
        "build '${key()}'"
    }
}

class BuildNumberDeclaration extends Declared {

    String project
    String branch
    long number

    @Override
    protected String describe() {
        "build number of '$project/$branch'"
    }
}

class ServerDeclaration extends Declared {

    String name

    @Override
    protected String describe() {
        "server '$name'"
    }
}

class DeploymentDeclaration extends Declared {

    String server
    Instant deployedAt
    Map data
    /** The builds this deployment contains, each as `project/branch#number`, from the same Team. */
    List<String> builds = []

    @Override
    protected Map<String, Class> optionTypes() {
        [deployedAt: Instant, data: Map, version: Number]
    }

    @Override
    protected String describe() {
        "deployment on server '$server'"
    }
}

class TemplateDeclaration extends BuildReference {

    @Override
    protected String describe() {
        "template '${key()}'"
    }
}

class BuildSetDeclaration extends Declared {

    String name
    List<TemplateDeclaration> templates = []

    void template(String project, String branch, long number, Map options) {
        TemplateDeclaration template = new TemplateDeclaration(project: project, branch: branch, number: number)
        template.apply(options)
        templates << template
    }

    @Override
    protected String describe() {
        "build set '$name'"
    }
}

class TokenDeclaration extends Declared {

    String name
    String secret
    Instant createdAt
    Instant revokedAt

    @Override
    protected Map<String, Class> optionTypes() {
        [secret: CharSequence, createdAt: Instant, revokedAt: Instant]
    }

    @Override
    protected String describe() {
        "token '$name'"
    }
}
