package dev.meak.boot.http;

/**
 * Marker type for the {@code meak-boot-http} convenience module.
 * <p>
 * Applications normally do not use this class directly. The module exists so a standalone MEAK Boot HTTP application can
 * depend on one artifact instead of declaring {@code meak-boot} and {@code meak-http-controller} separately.
 */
public final class MeakBootHttp {

    private MeakBootHttp() {
    }
}
