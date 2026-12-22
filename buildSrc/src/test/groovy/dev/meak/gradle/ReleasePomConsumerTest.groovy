package dev.meak.gradle

import groovy.json.JsonSlurper
import org.gradle.testkit.runner.GradleRunner
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class ReleasePomConsumerTest {
    @TempDir File directory

    @Test
    void keepsBothTransitiveVersionsAndFailsWhenAPublicationIsMissing() {
        ['settings.gradle', 'build.gradle'].each { name ->
            new File(directory, name).text = new File("../gradle/pom-security/$name").text
        }
        // Supply a local stand-in for Maven Central, including two versions of one library.
        new File(directory, 'build.gradle') << '\nrepositories { maven { url = uri("repo") } }\n'
        ['1', '2'].each { version ->
            publish('external', 'library', version, '')
            publish('internal', "entry$version", '1', """
                <dependencies><dependency><groupId>external</groupId><artifactId>library</artifactId>
                <version>$version</version><scope>runtime</scope></dependency></dependencies>""")
        }
        def publications = new File(directory, 'publications.txt')
        publications.text = 'internal:entry1:1\ninternal:entry2:1\n'
        def runner = GradleRunner.create().withProjectDir(directory)
                .withArguments('--offline', '-PsmokeRepo=repo', 'resolveReleasePoms')
        runner.build()
        assert new JsonSlurper().parse(new File(directory, 'owners.json')) == [
                'external:library:1': ['internal:entry1:1'],
                'external:library:2': ['internal:entry2:1']
        ]
        publications << 'internal:missing:1\n'
        assert runner.buildAndFail().output.contains('internal:missing:1')
    }

    private void publish(String group, String name, String version, String dependencies) {
        def folder = new File(directory, "repo/$group/$name/$version")
        folder.mkdirs()
        new File(folder, "$name-${version}.jar").createNewFile()
        new File(folder, "$name-${version}.pom").text = """
            <project><modelVersion>4.0.0</modelVersion><groupId>$group</groupId>
            <artifactId>$name</artifactId><version>$version</version>$dependencies</project>"""
    }
}
