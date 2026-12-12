package com.egalaber.buildbruh.api

import static com.egalaber.buildbruh.api.model.ApiModels.aBuild

import com.egalaber.buildbruh.api.model.IBuild
import com.egalaber.buildbruh.api.model.IProject
import java.util.concurrent.Callable
import java.util.concurrent.CountDownLatch
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.TimeUnit
import org.springframework.boot.resttestclient.TestRestTemplate

/**
 * The REST specs of the project and branch a build creates: they exist, each once per Team, when the build request
 * has answered. Helpers to create builds one by one or in parallel, and to read the projects as a Team sees them.
 */
abstract class BaseTrackingSpec extends BaseRestSpec {

    /** Creates a build as the Team of {@code client} and answers the status code of the response. */
    protected int createBuild(TestRestTemplate client, String project, String branch, long number) {
        client.postForEntity("${baseUrl()}/builds/create", aBuild(
                project: project,
                branch: branch,
                buildNumber: number
        ), IBuild).statusCode.value()
    }

    /** The projects, with their branches, that the Team of {@code client} lists right now. */
    protected List<IProject> projects(TestRestTemplate client) {
        (client.getForEntity("${baseUrl()}/projects", IProject[]).body as List<IProject>)
    }

    /**
     * Creates the builds (each a map of project, branch and number) as test-team, all in parallel and released
     * together by a latch, and answers the status codes of the responses.
     */
    protected List<Integer> createInParallel(List<Map> builds) {
        ExecutorService pool = Executors.newFixedThreadPool(builds.size())
        CountDownLatch ready = new CountDownLatch(builds.size())
        CountDownLatch go = new CountDownLatch(1)
        try {
            List<Future<Integer>> responses = builds.collect { Map build ->
                pool.submit({
                    ready.countDown()
                    go.await()
                    createBuild(restTemplate, build.project as String, build.branch as String, build.number as long)
                } as Callable<Integer>)
            }
            ready.await()
            go.countDown()
            responses.collect { Future<Integer> response -> response.get(60, TimeUnit.SECONDS) }
        } finally {
            pool.shutdownNow()
        }
    }
}
