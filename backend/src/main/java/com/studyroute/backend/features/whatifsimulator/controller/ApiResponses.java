package com.studyroute.backend.features.whatifsimulator.controller;

import com.studyroute.backend.features.whatifsimulator.dto.SimulatorDtos.Success;
import java.net.URI;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;

/** Standard success envelope {"success":true,"message":...,"data":...}; private data is never cached. */
final class ApiResponses {
    private ApiResponses() {}

    static <T> ResponseEntity<Success<T>> ok(String message, T data) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new Success<>(true, message, data));
    }

    static <T> ResponseEntity<Success<T>> created(String location, String message, T data) {
        return ResponseEntity.created(URI.create(location)).cacheControl(CacheControl.noStore())
                .body(new Success<>(true, message, data));
    }

    static ResponseEntity<Void> noContent() {
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }
}
