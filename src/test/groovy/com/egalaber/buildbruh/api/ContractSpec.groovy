package com.egalaber.buildbruh.api

import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.servlet.mvc.method.RequestMappingInfo
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping
import org.yaml.snakeyaml.Yaml

/**
 * The contract ({@code openapi/build-bruh-api.yaml}) is the source of the API surface: it is served as the API docs,
 * and the running app implements exactly the operations it describes.
 */
class ContractSpec extends BaseRestSpec {

    private static final String CONTRACT = '/openapi/build-bruh-api.yaml'
    private static final String USER_CONTRACT = '/auth-openapi/build-bruh-user.yaml'

    @Autowired
    @Qualifier('requestMappingHandlerMapping')
    RequestMappingHandlerMapping handlerMapping

    def "Serves the contract unchanged"() {
        when:
        ResponseEntity<String> response = restTemplate.getForEntity("http://localhost:${port}${CONTRACT}", String)

        then:
        response.statusCode == HttpStatus.OK
        response.body == contractText()
    }

    def "Swagger UI shows the contract"() {
        when:
        ResponseEntity<String> ui = restTemplate.getForEntity("http://localhost:${port}/swagger-ui/index.html", String)

        then:
        ui.statusCode == HttpStatus.OK
        ui.body.contains("url: '..${CONTRACT}'")

        and: 'the page loads Swagger UI from the webjar, without a version in the URL'
        ['swagger-ui.css', 'swagger-ui-bundle.js'].every { String file ->
            restTemplate.getForEntity("http://localhost:${port}/webjars/swagger-ui/${file}", String).statusCode == HttpStatus.OK
        }
    }

    def "No spec is generated from the code any more"() {
        expect:
        restTemplate.getForEntity("http://localhost:${port}/v3/api-docs", String).statusCode == HttpStatus.NOT_FOUND
    }

    // TC3 (task data-contract), updated: 27 operations (34 minus the 7 label operations, plus the 2 merge-data ones in place of the 2 add-labels ones)
    def "The app implements exactly the operations of the contract"() {
        given: 'METHOD /path of every operation in the contract'
        Set<String> inContract = operationsOf(contractText())
        Set<String> inUserContract = operationsOf(ContractSpec.getResource(USER_CONTRACT).text)

        and: 'METHOD /path of every /api handler of the running app'
        Set<String> implemented = handlerMapping.handlerMethods.keySet().collectMany { RequestMappingInfo info ->
            info.pathPatternsCondition.patternValues.findAll { it.startsWith('/api/') }.collectMany { String path ->
                info.methodsCondition.methods.collect { "${it} ${path}".toString() }
            }
        } as Set

        expect: 'the UI-only user contract is implemented, but is not part of the public one'
        inUserContract == [
                'GET /api/auth/user',
                'POST /api/auth/logout',
                'POST /api/auth/token',
                'GET /api/auth/token',
                'DELETE /api/auth/token/{id}'
        ] as Set
        implemented.containsAll(inUserContract)

        and: 'a generated interface without a @RestController would show up as missing'
        inContract.size() == 27
        inContract.containsAll(['POST /api/v1/builds/merge-data/{buildId}',
                                'POST /api/v1/deployments/merge-data-to-builds/{deploymentId}'])
        (inContract - implemented) == [] as Set
        (implemented - inUserContract - inContract) == [] as Set
    }

    // TC1, updated: the session needs the Team's header besides (task require-team-credential, TC8)
    def "The contract declares a Team's token, or the session with the Team's header, as credentials"() {
        given:
        Map contract = contract()
        Map schemes = contract.components.securitySchemes as Map
        Map bearer = schemes?.bearerToken as Map
        Map session = schemes?.session as Map
        Map team = schemes?.team as Map
        List security = contract.security as List

        expect:
        bearer?.subMap(['type', 'scheme']) == [type: 'http', scheme: 'bearer']
        session?.subMap(['type', 'in', 'name']) == [type: 'apiKey', in: 'cookie', name: 'JSESSIONID']
        team?.subMap(['type', 'in', 'name']) == [type: 'apiKey', in: 'header', name: 'X-Build-Bruh-Team']

        and: 'a token alone, or the session together with the Team'
        security == [[bearerToken: []], [session: [], team: []]]
    }

    // TC2
    def "Every operation requires a credential, none opts out"() {
        given:
        Map contract = contract()
        Set<String> operations = operationsByName(contract).keySet()
        Set<String> optedOut = operationsByName(contract).findAll { it.value.containsKey('security') }.keySet()
        List topLevel = contract.security as List

        expect: 'the operations are found, and none has a security block of its own'
        operations.size() == 27
        optedOut == [] as Set

        and: 'so each one inherits the top-level requirement, which is not empty'
        topLevel != null
        !topLevel.isEmpty()
    }

    // TC3
    def "Every operation documents 401 with an IExceptionInfo body, and the description names it"() {
        given:
        Map contract = contract()
        Set<String> without401 = operationsByName(contract).findAll {
            it.value.responses['401'] != ['$ref': '#/components/responses/Unauthorized']
        }.keySet()
        Map unauthorizedSchema = contract.components.responses?.Unauthorized?.content?.get('application/json')?.schema as Map
        String description = contract.info.description

        expect: 'every operation references the shared 401 response'
        without401 == [] as Set

        and: 'which is an IExceptionInfo as JSON'
        unauthorizedSchema == ['$ref': '#/components/schemas/IExceptionInfo']

        and: 'the description names the error'
        description.contains('401 (`unauthorized`)')
    }

    // TC5 (task optimistic-locking)
    def "Every POST, PUT and DELETE operation lists the 409 Conflict response, which is an IExceptionInfo as JSON"() {
        given:
        Map contract = contract()
        Map writes = operationsByName(contract).findAll { it.key.split(' ')[0] in ['POST', 'PUT', 'DELETE'] }
        Set<String> without409 = writes.findAll {
            it.value.responses['409'] != ['$ref': '#/components/responses/Conflict']
        }.keySet()
        Map conflictSchema = contract.components.responses?.Conflict?.content?.get('application/json')?.schema as Map

        expect: 'the write operations are found'
        writes.size() > 10

        and: 'every one of them references the shared 409 response'
        without409 == [] as Set

        and: 'which is an IExceptionInfo as JSON'
        conflictSchema == ['$ref': '#/components/schemas/IExceptionInfo']
    }

    // TC4
    def "The contract is version 1.0.0"() {
        expect:
        contract().info.version == '1.0.0'
    }

    // TC1 (task data-contract)
    def "No path, schema, parameter, tag or property of the contract has a name with label in it"() {
        given:
        Map contract = contract()
        List<String> names = []
        names.addAll(contract.paths.keySet())
        names.addAll(contract.components.schemas.keySet())
        names.addAll((contract.components.parameters ?: [:]).keySet())
        names.addAll(parameterNames(contract))
        names.addAll(tagNames(contract))
        names.addAll(propertyNames(contract))

        expect: 'names of each kind were found, so the walk did look at the contract'
        names.containsAll(['/api/v1/builds/search', 'IBuild', 'IBuildSearch', 'buildNumber', 'project'])
        names.size() > 100

        and: 'none of them mentions labels, in any case'
        names.findAll { it.toLowerCase().contains('label') } == []
    }

    // TC2 (task data-contract)
    def "#schema has a data property: a free JSON object"() {
        given:
        Map schemas = contract().components.schemas as Map
        Map properties = schemas[schema]?.get('properties') as Map
        Map data = properties?.get('data') as Map

        expect: 'the schema is there, and has properties'
        properties?.containsKey('id') || properties?.containsKey('project') || properties?.containsKey('serverName')

        and: 'one of them is data'
        data?.type == 'object'
        data?.additionalProperties == true

        where:
        schema << ['IBuild', 'IDeployment', 'IBuildSearch', 'IDeploymentSearch', 'IBuildTemplate']
    }

    // TC8 (task store-data)
    def "createBuild, createDeployment and saveBuildSet document 400, and the data descriptions of IBuild, IDeployment and IBuildTemplate name 64 KiB"() {
        given:
        Map contract = contract()
        Map operations = operationsByName(contract).values().collectEntries { Map operation -> [(operation.operationId): operation] }
        Map schemas = contract.components.schemas as Map

        expect: 'the 3 operations document 400'
        ['createBuild', 'createDeployment', 'saveBuildSet'].collectEntries { String id ->
            [(id): operations[id]?.responses?.get('400') != null]
        } == [createBuild: true, createDeployment: true, saveBuildSet: true]

        and: 'the data description of each of the 3 schemas names the limit'
        ['IBuild', 'IDeployment', 'IBuildTemplate'].collectEntries { String schema ->
            [(schema): ((schemas[schema]?.get('properties') as Map)?.get('data') as Map)?.get('description')?.toString()?.contains('64 KiB')]
        } == [IBuild: true, IDeployment: true, IBuildTemplate: true]
    }

    // TC8 (task filter-builds-by-data)
    def "The data descriptions of IBuildSearch and IBuildTemplate say contains, at any depth, exact values"() {
        given:
        Map schemas = contract().components.schemas as Map

        expect:
        ['IBuildSearch', 'IBuildTemplate'].collectEntries { String schema ->
            String description = (((schemas[schema]?.get('properties') as Map)?.get('data') as Map)?.get('description') ?: '')
                    .toString().toLowerCase()
            [(schema): ['contains', 'at any depth', 'exact values'].findAll { !description.contains(it) }]
        } == [IBuildSearch: [], IBuildTemplate: []]
    }

    // TC7 (task filter-deployments-by-data)
    def "The data description of IDeploymentSearch and the searchDeployments description say contains, at any depth, exact values"() {
        given:
        Map contract = contract()
        Map schemas = contract.components.schemas as Map
        Map operation = operationsByName(contract).values().find { it.operationId == 'searchDeployments' } as Map
        String dataDescription = (((schemas['IDeploymentSearch']?.get('properties') as Map)?.get('data') as Map)?.get('description') ?: '')
                .toString().toLowerCase()
        String operationDescription = (operation?.description ?: '').toString().toLowerCase()

        expect: 'the operation is found'
        operation != null

        and:
        ['contains', 'at any depth', 'exact values'].findAll { !dataDescription.contains(it) } == []

        and:
        ['contains', 'exact values'].findAll { !operationDescription.contains(it) } == []
    }

    // TC9 (task merge-data)
    def "#name lists 400, 404 and 409, and its description states the null and array rules"() {
        given:
        Map operation = operationsByName(contract())[name]
        Map responses = operation?.responses as Map
        String description = (operation?.description ?: '').toString().toLowerCase()

        expect: 'the operation is found'
        operation != null

        and: 'it lists the three responses, the shared ones'
        responses?.get('400') == ['$ref': '#/components/responses/InvalidRequest']
        responses?.get('404') == ['$ref': '#/components/responses/NotFound']
        responses?.get('409') == ['$ref': '#/components/responses/Conflict']

        and: 'the description names the null rule and the array rule'
        description.contains('null')
        description.contains('array')

        where:
        name << ['POST /api/v1/builds/merge-data/{buildId}', 'POST /api/v1/deployments/merge-data-to-builds/{deploymentId}']
    }

    private static Map contract() {
        new Yaml().load(contractText()) as Map
    }

    /** {@code METHOD /path} to the operation, for every operation of the contract. */
    private static Map<String, Map> operationsByName(Map contract) {
        Map<String, Map> result = [:]
        contract.paths.each { String path, Map operations ->
            operations.each { String method, Map operation ->
                result["${method.toUpperCase()} ${path}".toString()] = operation
            }
        }
        result
    }

    /** The name of every parameter, inline in an operation or a path, and under components. */
    private static List<String> parameterNames(Map contract) {
        List<String> names = []
        walk(contract) { Map node ->
            if (node.parameters instanceof List) {
                node.parameters.each { if (it instanceof Map && it.name) names << it.name.toString() }
            }
        }
        (contract.components.parameters ?: [:]).values().each { if (it.name) names << it.name.toString() }
        names
    }

    /** The tags of the contract and the tags of every operation. */
    private static List<String> tagNames(Map contract) {
        List<String> names = (contract.tags ?: []).collect { it.name.toString() }
        operationsByName(contract).values().each { Map operation -> names.addAll((operation.tags ?: []) as List<String>) }
        names
    }

    /** The name of every property of every schema, at any depth. */
    private static List<String> propertyNames(Map contract) {
        List<String> names = []
        walk(contract) { Map node ->
            Object properties = node.get('properties')
            if (properties instanceof Map) {
                names.addAll(properties.keySet())
            }
        }
        names
    }

    /** Calls {@code visit} for every map in the tree of {@code node}. */
    private static void walk(Object node, Closure visit) {
        if (node instanceof Map) {
            visit(node)
            node.values().each { walk(it, visit) }
        } else if (node instanceof List) {
            node.each { walk(it, visit) }
        }
    }

    private static Set<String> operationsOf(String contractYaml) {
        Map contract = new Yaml().load(contractYaml) as Map
        contract.paths.collectMany { String path, Map operations ->
            operations.keySet().collect { String method -> "${method.toUpperCase()} ${path}".toString() }
        } as Set
    }

    private static String contractText() {
        ContractSpec.getResource(CONTRACT).text
    }
}
