package dev.meak.distributed;

import lombok.RequiredArgsConstructor;
import dev.meak.http.Controller;
import dev.meak.http.Get;
import dev.meak.http.ResponseEntity;

import java.util.List;

@Controller
@RequiredArgsConstructor
public class DistributedHostsController {

    private final MeakDistributedConfig config;

    @Get("/meak/distributed/hosts")
    public ResponseEntity<List<String>> getHosts() {
        return ResponseEntity.ok(config.getHosts());
    }
}
