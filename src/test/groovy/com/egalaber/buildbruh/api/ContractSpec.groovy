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
                'POST /api/auth/token',
                'GET /api/auth/token',
                'DELETE /api/auth/token/{id}'
        ] as Set
        implemented.containsAll(inUserContract)

        and: 'a generated interface without a @RestController would show up as missing'
        inContract.size() == 34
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
        operations.size() == 34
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

    // TC4
    def "The contract is version 1.0.0"() {
        expect:
        contract().info.version == '1.0.0'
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
