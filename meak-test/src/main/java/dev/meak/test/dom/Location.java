package dev.meak.test.dom;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.net.URI;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class Location {
    public String pathname;
    public String href;
    public String origin;
    public String search;

    public Location(String pathname, String href) {
        this.pathname = pathname;
        this.href = href;
    }

    public void replace(String target) {
        URI destination = URI.create(href).resolve(target);
        href = destination.toString();
        origin = destination.getScheme() + "://" + destination.getRawAuthority();
        pathname = destination.getRawPath();
        search = destination.getRawQuery() == null ? "" : "?" + destination.getRawQuery();
    }

    void reset() {
        pathname = null;
        href = null;
        origin = null;
        search = null;
    }
}
