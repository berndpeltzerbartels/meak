package dev.meak.server;

import com.google.gson.Gson;
import lombok.RequiredArgsConstructor;
import dev.meak.Include;
import dev.meak.Modal;
import dev.meak.Page;
import dev.meak.Frontlet;
import dev.meak.Route;
import dev.meak.Router;
import dev.meak.context.Component;
import dev.meak.context.Init;
import dev.meak.context.Inject;
import dev.meak.html.HtmlParser;
import dev.meak.html.document.Element;
import dev.meak.html.document.HtmlDocument;
import dev.meak.resource.GenericResource;
import dev.meak.resource.Resource;
import dev.meak.resource.ResourceCache;
import dev.meak.resource.Resources;
import dev.meak.utils.lang.MethodUtils;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
class ResourceService {

    private static final Gson JSON = new Gson();
    private final Resources resources;
    private final PathResolver pathResolver;
    private final HtmlParser htmlParser = new HtmlParser();
    @Inject(annotatedWith = Frontlet.class)
    private Collection<Object> frontletControllers;
    @Inject(annotatedWith = Modal.class)
    private Collection<Object> modalControllers;
    @Inject(annotatedWith = Page.class)
    private Collection<Object> pageControllers;
    @Inject(annotatedWith = Router.class)
    private Collection<Object> routerControllers;
    @Inject(annotatedWith = Include.class)
    private Collection<Object> includes;
    @Inject
    private RootPageService rootPageService;
    @Inject
    private HtmlResourcePathResolver htmlResourcePathResolver;
    @Inject
    private Collection<HtmlDocumentTransformer> htmlDocumentTransformers;
    private Map<String, HtmlDocumentResource> frontletDocumentCache;
    private Map<String, HtmlDocumentResource> pageDocumentCache;
    private ResourceCache<Resource> includeHtmlResourceCache;

    @Init
    void initFrontletResources() {
        frontletDocumentCache = new LinkedHashMap<>();
        controllersById(frontletControllers, modalControllers).forEach((id, controller) ->
                frontletDocumentCache.put(id, htmlDocumentResource(controller, "Frontlet")));
    }

    static Map<String, Object> controllersById(Collection<Object> frontlets, Collection<Object> modals) {
        var controllers = new LinkedHashMap<String, Object>();
        for (var group : java.util.List.of(frontlets, modals)) {
            for (var controller : group) {
                var type = controller.getClass();
                if (type.isAnnotationPresent(Modal.class) && type.isAnnotationPresent(Frontlet.class)) {
                    throw new IllegalStateException(type.getName()
                            + " has both @Modal and @Frontlet. A @Modal controller already uses frontlet rendering. Remove @Frontlet and keep @Modal.");
                }
                var id = FrontletUtil.getId(controller);
                var previous = controllers.putIfAbsent(id, controller);
                if (previous != null) {
                    throw new IllegalStateException("Duplicate frontlet ID '" + id + "' on "
                            + previous.getClass().getName() + " and " + type.getName()
                            + ". Frontlets and modals share IDs. Check for duplicate registrations or assign distinct IDs.");
                }
            }
        }
        return controllers;
    }

    @Init
    void initPageResources() {
        pageDocumentCache = pageControllers.stream()
                .collect(Collectors.toMap(
                        pathResolver::normalizedPath,
                        controller -> htmlDocumentResource(controller, "Page")
        ));
        for (Object routerController : routerControllers) {
            for (var method : MethodUtils.allMethods(routerController)) {
                if (method.isAnnotationPresent(Route.class)) {
                    var path = pathResolver.createPath(RouterUtil.getRouteUrl(routerController, method)).normalized();
                    pageDocumentCache.put(path, emptyRouterPageResource(path));
                }
            }
        }
    }

    @Init
    void initIncludeResources() {
        var includeHtmlResources = includes.stream()
                .collect(Collectors.toMap(
                        inc -> inc.getClass().getAnnotation(Include.class).value(),
                        this::htmlResource
                ));
        includeHtmlResourceCache = new ResourceCache<>(r -> r, includeHtmlResources);
    }

    String getRootPageHtml() {
        return rootPageService.getRootPageHtml();
    }

    Resource getFrontletHtml(String id) {
        HtmlDocumentResource docResource = frontletDocumentCache.get(id);
        if (docResource == null) throw new IllegalArgumentException("Frontlet not found: " + id);
        return new GenericResource<>(docResource.getObjectContent().toHtml(), docResource.getLastModified(), docResource.getResourcePath());
    }

    Resource getIncludeHtml(String key) {
        return includeHtmlResourceCache.getResourceContent(key).orElseThrow();
    }

    Resource getPageHead(String id) {
        HtmlDocumentResource docResource = pageDocumentCache.get(id);
        if (docResource == null) throw new IllegalArgumentException("Page not found: " + id);
        Element head = docResource.getObjectContent().getDocumentElement().getElementByTagName("head");
        return new GenericResource<>(head == null ? "<head></head>" : head.toHtml(), docResource.getLastModified(), docResource.getResourcePath());
    }

    Resource getPageBody(String id) {
        HtmlDocumentResource docResource = pageDocumentCache.get(id);
        if (docResource == null) throw new IllegalArgumentException("Page not found: " + id);
        Element body = docResource.getObjectContent().getDocumentElement().getElementByTagName("body");
        return new GenericResource<>(body.toHtml(), docResource.getLastModified(), docResource.getResourcePath());
    }

    GenericResource<String> getBodyAttributes(String id) {
        HtmlDocumentResource docResource = pageDocumentCache.get(id);
        if (docResource == null) throw new IllegalArgumentException("Page not found: " + id);
        Element body = docResource.getObjectContent().getDocumentElement().getElementByTagName("body");
        return new GenericResource<>(JSON.toJson(body.getAttributes()), docResource.getLastModified(), docResource.getResourcePath());
    }

    private HtmlDocumentResource htmlDocumentResource(Object controller, String type) {
        var path = htmlResourcePathResolver.htmlResourcePath(controller.getClass());
        var resource = resources.getByPath(path);
        return new HtmlDocumentResource(resource, htmlParser, controller.getClass(), type, htmlDocumentTransformers);
    }

    private HtmlDocumentResource emptyRouterPageResource(String path) {
        var doc = htmlParser.parse("<!DOCTYPE html><html><head><title></title></head><body></body></html>");
        return new HtmlDocumentResource(doc, "router:" + path);
    }

    private Resource htmlResource(Object controller) {
        var path = htmlResourcePathResolver.htmlResourcePath(controller.getClass());
        return resources.getByPath(path);
    }
}
