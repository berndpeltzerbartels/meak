package dev.meak.gradle

import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import org.gradle.api.GradleException

import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

/** Query exact Maven versions. OSV guarantees one result per query, in request order. */
class OsvCheck {
    private static final URI ENDPOINT = URI.create('https://api.osv.dev/v1/querybatch')
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build()

    Map<String, List<String>> scan(List<String> coordinates) {
        if (!coordinates) throw new GradleException('No external runtime dependencies found for OSV.')
        Map findings = [:]
        coordinates.collate(100).each { batch ->
            def queries = batch.collect { coordinate ->
                def (group, name, version) = coordinate.split(':')
                [package: [ecosystem: 'Maven', name: group + ':' + name], version: version]
            }
            def response = new JsonSlurper().parseText(post(JsonOutput.toJson([queries: queries])))
            if (!(response instanceof Map) || !(response.results instanceof List) || response.results.size() != batch.size()) {
                throw new GradleException('Incomplete OSV batch response.')
            }
            response.results.eachWithIndex { result, index ->
                if (!(result instanceof Map) || result.keySet().any { !(it in ['vulns', 'next_page_token']) }
                        || result.next_page_token || (result.containsKey('vulns') && !(result.vulns instanceof List))) {
                    throw new GradleException("Invalid or incomplete OSV result for ${batch[index]}.")
                }
                if (result.vulns) {
                    findings[batch[index]] = result.vulns.collect { advisory ->
                        if (!(advisory instanceof Map) || !(advisory.id instanceof String) || !advisory.id.trim()) {
                            throw new GradleException("Invalid OSV advisory for ${batch[index]}.")
                        }
                        advisory.id
                    }.unique().sort()
                }
            }
        }
        findings
    }

    protected String post(String json) {
        def request = HttpRequest.newBuilder(ENDPOINT)
                .timeout(Duration.ofSeconds(30))
                .header('Content-Type', 'application/json')
                .POST(HttpRequest.BodyPublishers.ofString(json)).build()
        for (int attempt = 1; ; attempt++) {
            try {
                def response = client.send(request, HttpResponse.BodyHandlers.ofString())
                int status = response.statusCode()
                if (status == 200) return response.body()
                if (status != 429 && status < 500) throw new GradleException("OSV returned HTTP ${status}.")
                throw new IOException("HTTP ${status}")
            } catch (IOException failure) {
                if (attempt == 3) throw new GradleException("OSV check failed: ${failure.message}", failure)
                Thread.sleep(1000L * attempt)
            }
        }
    }
}
