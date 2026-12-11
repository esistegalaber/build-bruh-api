package com.egalaber.buildbruh.api

import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.http.HttpStatus
import org.springframework.web.servlet.mvc.method.RequestMappingInfo
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping
import org.yaml.snakeyaml.Yaml

/**
 * The contract (build-bruh-contract, taken by version as a jar) is the source of the API surface: the running app
 * implements exactly the operations it describes, and serves neither the contract nor docs of it.
 */
class ContractSpec extends BaseRestSpec {

    private static final String CONTRACT = '/openapi/build-bruh-api.yaml'
    private static final String USER_CONTRACT = '/auth-openapi/build-bruh-user.yaml'

    @Autowired
    @Qualifier('requestMappingHandlerMapping')
    RequestMappingHandlerMapping handlerMapping

    // TC1 (task api-on-released-contract)
    def "Both contracts on the classpath come from the build-bruh-contract jar, not from target/classes"() {
        when:
        Map<String, String> urls = [(CONTRACT): ContractSpec.getResource(CONTRACT)?.toString(),
                                    (USER_CONTRACT): ContractSpec.getResource(USER_CONTRACT)?.toString()]

        then: 'both are found'
        urls.values().every { it != null }

        and: 'inside the jar of the contract (jar:file:...build-bruh-contract-<version>.jar!/...), not in a folder of the build'
        urls.every { String path, String url -> url ==~ /jar:file:.*\/build-bruh-contract-[^\/]*\.jar!\Q${path}\E/ }
        urls.values().every { !it.contains('target/classes') }
    }

    // TC3 (task api-on-released-contract), replaces "Serves the contract unchanged" and "Swagger UI shows the contract"
    def "The contract, Swagger UI and its webjar are not served: none answers 200 without a credential"() {
        when:
        Map<String, Integer> statuses = ['/openapi/build-bruh-api.yaml', '/swagger-ui/index.html', '/webjars/swagger-ui/swagger-ui.css']
                .collectEntries { String path ->
                    [(path): anonymous().getForEntity("http://localhost:${port}${path}", String).statusCode.value()]
                }

        then:
        statuses.findAll { it.value == HttpStatus.OK.value() } == [:]
    }

    // TC4 (guard)
    def "No spec is generated from the code any more"() {
        expect:
        restTemplate.getForEntity("http://localhost:${port}/v3/api-docs", String).statusCode == HttpStatus.NOT_FOUND
    }

    // TC2 (guard): 27 operations (34 minus the 7 label operations, plus the 2 merge-data ones in place of the 2 add-labels ones)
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
