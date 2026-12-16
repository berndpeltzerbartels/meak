package test.page.core;

import lombok.RequiredArgsConstructor;
import dev.meak.ModelData;
import dev.meak.Page;

@Page("/link.html")
@RequiredArgsConstructor
class LinkPage {
    private final LinkPageService linkPageService;

    @ModelData("page")
    String getPageUri() {
        return linkPageService.getPageUri();
    }

    @ModelData("frontlet")
    String getFrontletId() {
        return linkPageService.getFrontletId();
    }
}
