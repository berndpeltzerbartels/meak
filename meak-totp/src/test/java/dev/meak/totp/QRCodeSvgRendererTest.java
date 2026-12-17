package dev.meak.totp;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class QRCodeSvgRendererTest {

    @Test
    void rendersSvgQrCode() {
        String svg = new QRCodeSvgRenderer().render("otpauth://totp/MEAK:mara?secret=ABC&issuer=MEAK");

        assertThat(svg).startsWith("<svg");
        assertThat(svg).contains("<path fill=\"#000\"");
        assertThat(svg).endsWith("</svg>");
    }
}
