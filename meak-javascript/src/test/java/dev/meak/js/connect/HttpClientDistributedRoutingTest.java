package dev.meak.js.connect;

import dev.meak.js.Javascript;
import dev.meak.context.PolyglotPromises;
import dev.meak.test.js.JSUtil;
import org.junit.jupiter.api.Test;

import javax.script.ScriptException;

import static dev.meak.js.JavascriptSource.CLASSES;
import static org.assertj.core.api.Assertions.assertThat;

class HttpClientDistributedRoutingTest {

    @Test
    void keepsShellLoginAndLocalFrontletWhenRemoteAlsoProvidesThem() throws ScriptException {
        var script = Javascript.getScript(CLASSES) + """
                function timeZone() { return 'Europe/Berlin'; }
                var client = new HttpClient({}, 'test-client');
                var config = new ClientConfig();
                config.pageIds = ['/login.html'];
                config.pageAttributes['/login.html'] = { host: null };
                config.frontletIds = ['Menu'];
                config.frontletAttributes.Menu = { host: null };
                client.mergeRemoteConfig(config, {
                    pageIds: ['/login.html'],
                    pageAttributes: {'/login.html': {}},
                    frontletIds: ['Menu', 'Leave'],
                    frontletAttributes: {Menu: {}, Leave: {}}
                }, 'https://remote.example.com');
                client.config = config;
                [config.pageIds.length, config.frontletIds.length,
                 client.resolvePageUri('/login', '/login.html'),
                 client.resolveFrontletUri('/menu', 'Menu'),
                 client.resolveFrontletUri('/leave', 'Leave')].join('|');
                """;
        assertThat(JSUtil.execute(script).asString())
                .isEqualTo("1|2|/login|/menu|https://remote.example.com/leave");
    }

    @Test
    void keepsRelativeUriWhenNoPageHostIsConfigured() throws ScriptException {
        var script = Javascript.getScript(CLASSES) + """
                function timeZone() { return 'Europe/Berlin'; }
                var config = new ClientConfig();
                var client = new HttpClient({ post: function(){}, get: function(){} }, 'test-client');
                client.config = config;
                client.resolvePageUri('/meak/page/model', '/shop/*.html');
                """;

        var result = JSUtil.execute(script).asString();

        assertThat(result).isEqualTo("/meak/page/model");
    }

    @Test
    void prefixesConfiguredPageHost() throws ScriptException {
        var script = Javascript.getScript(CLASSES) + """
                function timeZone() { return 'Europe/Berlin'; }
                var config = new ClientConfig();
                config.pageAttributes['/shop/*.html'] = { host: 'https://shop.example.com' };
                var client = new HttpClient({ post: function(){}, get: function(){} }, 'test-client');
                client.config = config;
                client.resolvePageUri('/meak/page/model', '/shop/*.html');
                """;

        var result = JSUtil.execute(script).asString();

        assertThat(result).isEqualTo("https://shop.example.com/meak/page/model");
    }

    @Test
    void prefixesConfiguredFrontletHostForFrontletRequests() throws ScriptException {
        var script = Javascript.getScript(CLASSES) + """
                function timeZone() { return 'Europe/Berlin'; }
                var config = new ClientConfig();
                config.frontletAttributes['scoreboard'] = { host: 'https://frontlets.example.com/' };
                var client = new HttpClient({ post: function(){}, get: function(){} }, 'test-client');
                client.config = config;
                client.resolveFrontletUri('/meak/frontlet/model', 'scoreboard');
                """;

        var result = JSUtil.execute(script).asString();

        assertThat(result).isEqualTo("https://frontlets.example.com/meak/frontlet/model");
    }

    @Test
    void skipsHostDiscoveryForLocalApps() throws ScriptException {
        var script = Javascript.getScript(CLASSES) + """
                function timeZone() { return 'Europe/Berlin'; }
                var requests = [];
                var connector = {
                    get: function(uri) {
                        requests.push(uri);
                        if (uri === '/meak/config') {
                            return Promise.resolve({
                                status: 200,
                                responseText: JSON.stringify({
                                    pageIds: ['/local.html'],
                                    frontletIds: [],
                                    includeIds: [],
                                    pageAttributes: {
                                        '/local.html': {
                                            path: { pathElement: { type: 'static', content: '/local.html' } },
                                            normalizedPath: '/local.html'
                                        }
                                    }
                                })
                            });
                        }
                        if (uri === '/meak/distributed/hosts') {
                            return Promise.resolve({ status: 404, responseText: '' });
                        }
                        throw new Error('unexpected uri ' + uri);
                    }
                };
                var client = new HttpClient(connector, 'test-client');
                client.loadConfig().then(config => requests.join(',') + '|' + Object.keys(config.pageAttributes).join(','));
                """;

        var result = PolyglotPromises.await(JSUtil.execute(script));

        assertThat(result.toString()).isEqualTo("/meak/config|/local.html");
    }

    @Test
    void loadsAndMergesRemoteConfigsFromDistributedHosts() throws ScriptException {
        var script = Javascript.getScript(CLASSES) + """
                function timeZone() { return 'Europe/Berlin'; }
                var requests = [];
                var connector = {
                    get: function(uri) {
                        requests.push(uri);
                        if (uri === '/meak/config') {
                            return Promise.resolve({
                                status: 200,
                                responseText: JSON.stringify({
                                    distributedHostsEnabled: true,
                                    pageIds: ['/local.html'],
                                    frontletIds: [],
                                    includeIds: [],
                                    pageAttributes: {
                                        '/local.html': {
                                            path: { pathElement: { type: 'static', content: '/local.html' } },
                                            normalizedPath: '/local.html'
                                        }
                                    }
                                })
                            });
                        }
                        if (uri === '/meak/distributed/hosts') {
                            return Promise.resolve({
                                status: 200,
                                responseText: JSON.stringify(['https://remote.example.com'])
                            });
                        }
                        if (uri === 'https://remote.example.com/meak/config') {
                            return Promise.resolve({
                                status: 200,
                                responseText: JSON.stringify({
                                    pageIds: ['/remote.html'],
                                    frontletIds: ['RemoteFrontlet'],
                                    includeIds: [],
                                    pageAttributes: {
                                        '/remote.html': {
                                            path: { pathElement: { type: 'static', content: '/remote.html' } },
                                            normalizedPath: '/remote.html'
                                        }
                                    },
                                    frontletAttributes: {
                                        RemoteFrontlet: { id: 'RemoteFrontlet', url: '/remote-frontlet' }
                                    }
                                })
                            });
                        }
                        throw new Error('unexpected uri ' + uri);
                    }
                };
                var client = new HttpClient(connector, 'test-client');
                client.loadConfig().then(config => {
                    var pageHost = config.pageAttributes['/remote.html'].host;
                    var frontletHost = config.frontletAttributes.RemoteFrontlet.host;
                    return requests.join(',') + '|' + pageHost + '|' + frontletHost;
                });
                """;

        var result = PolyglotPromises.await(JSUtil.execute(script));

        assertThat(result.toString()).isEqualTo("/meak/config,/meak/distributed/hosts,https://remote.example.com/meak/config"
                + "|https://remote.example.com|https://remote.example.com");
    }
}
