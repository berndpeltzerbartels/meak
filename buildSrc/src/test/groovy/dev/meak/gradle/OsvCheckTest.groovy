package dev.meak.gradle

import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import org.gradle.api.GradleException
import org.junit.jupiter.api.Test

import static org.junit.jupiter.api.Assertions.assertThrows

class OsvCheckTest {
    private static class Stub extends OsvCheck {
        List<String> responses = []
        List requests = []

        @Override
        protected String post(String json) {
            requests << new JsonSlurper().parseText(json).queries
            responses.remove(0)
        }
    }

    @Test
    void keepsVersionsSeparateAcrossBatches() {
        def coordinates = (1..101).collect { 'org.example:library:' + it }
        def stub = new Stub(responses: [
                JsonOutput.toJson([results: Collections.nCopies(100, [:])]),
                '{"results":[{"vulns":[{"id":"GHSA-example"}]}]}'
        ])
        assert stub.scan(coordinates) == ['org.example:library:101': ['GHSA-example']]
        assert stub.requests*.size() == [100, 1]
        assert stub.requests.last().first() == [package: [ecosystem: 'Maven', name: 'org.example:library'], version: '101']
    }

    @Test
    void rejectsMissingCoverageAndInvalidResults() {
        assertThrows(GradleException) { new Stub().scan([]) }
        ['{}', '{"results":[]}', '{"results":[null]}', '{"results":[{"error":"unavailable"}]}',
         '{"results":[{"next_page_token":"more"}]}', '{"results":[{"vulns":[{}]}]}'].each { body ->
            assertThrows(GradleException) { new Stub(responses: [body]).scan(['org.example:library:1']) }
        }
    }
}
