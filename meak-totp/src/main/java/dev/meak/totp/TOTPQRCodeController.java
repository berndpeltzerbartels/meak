package dev.meak.totp;

import dev.meak.UserContext;
import dev.meak.http.ContentType;
import dev.meak.http.Controller;
import dev.meak.http.Get;
import dev.meak.http.Produces;
import dev.meak.http.ResponseEntity;

@Controller("/meak/totp")
class TOTPQRCodeController {

    private final TOTPEnrollmentService enrollmentService;

    TOTPQRCodeController(TOTPEnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    @Get("/qr.svg")
    @Produces(ContentType.SVG)
    ResponseEntity<String> qrCode() {
        UserContext userContext = UserContext.getInstance();
        if (!userContext.isAuthenticated()) {
            return ResponseEntity.status(401, "");
        }
        String svg;
        try {
            svg = enrollmentService.qrCodeSvg(userContext.getUserId());
        } catch (TOTPProvisioningService.AlreadyEnrolled e) {
            return ResponseEntity.status(409, "");
        }
        return ResponseEntity.ok(svg)
                .addHeader("Cache-Control", "no-store");
    }
}
