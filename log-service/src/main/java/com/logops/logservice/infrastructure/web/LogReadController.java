package com.logops.logservice.infrastructure.web;

import com.logops.logservice.application.model.LogReadModels.Scope;
import com.logops.logservice.application.port.in.ReadLogsPort;
import com.logops.logservice.infrastructure.web.dto.LogReadResponses;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.security.SecuritySchemes;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@RestController
@RequestMapping("/api/logs")
@SecuritySchemes({
        @SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT"),
        @SecurityScheme(name = "internalApiKey", type = SecuritySchemeType.APIKEY,
                in = SecuritySchemeIn.HEADER, paramName = "X-Internal-Api-Key")
})
public class LogReadController {
    private final ReadLogsPort logs;

    public LogReadController(ReadLogsPort logs) {
        this.logs = logs;
    }

    @GetMapping
    @Operation(summary = "Lister les événements autorisés",
            description = "Filtre par périmètre avant pagination. Taille entre 1 et 100.",
            security = {@SecurityRequirement(name = "bearerAuth"), @SecurityRequirement(name = "internalApiKey")})
    @ApiResponse(responseCode = "400", description = "Pagination invalide")
    @ApiResponse(responseCode = "401", description = "Authentification absente ou invalide")
    @ApiResponse(responseCode = "403", description = "Accès interdit")
    public LogReadResponses.Page list(Authentication authentication,
            @Parameter(schema = @Schema(type = "integer", defaultValue = "0", minimum = "0"))
            @RequestParam(required = false) String page,
            @Parameter(schema = @Schema(type = "integer", defaultValue = "20", minimum = "1", maximum = "100"))
            @RequestParam(required = false) String size) {
        int pageNumber = number(page, 0);
        int pageSize = number(size, 20);
        if (pageSize < 1 || pageSize > 100 || (long) pageNumber * pageSize > Integer.MAX_VALUE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid pagination");
        }
        return LogReadResponses.Page.from(logs.list(scope(authentication), pageNumber, pageSize));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter un événement autorisé et ses données associées",
            security = {@SecurityRequirement(name = "bearerAuth"), @SecurityRequirement(name = "internalApiKey")})
    @ApiResponse(responseCode = "400", description = "Identifiant invalide")
    @ApiResponse(responseCode = "401", description = "Authentification absente ou invalide")
    @ApiResponse(responseCode = "403", description = "Accès interdit")
    @ApiResponse(responseCode = "404", description = "Événement inconnu ou hors périmètre")
    public LogReadResponses.Detail detail(Authentication authentication, @PathVariable String id) {
        if (!id.matches("(?i)[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid identifier");
        }
        return logs.detail(scope(authentication), UUID.fromString(id))
                .map(LogReadResponses.Detail::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private Scope scope(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof LogReadAccessPrincipal principal)
                || principal.environments().isEmpty() || principal.services().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return new Scope(principal.environments(), principal.services());
    }

    private int number(String value, int defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        try {
            if (!value.matches("[0-9]+")) {
                throw new NumberFormatException();
            }
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid pagination");
        }
    }
}
