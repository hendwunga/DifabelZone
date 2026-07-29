package difabelzone.backend.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;

@RestController
@Tag(name = "OpenAPI Export", description = "Download OpenAPI specification for frontend development")
public class OpenApiExportController {

    private static final String OPENAPI_JSON_URL = "http://localhost:8088/api/v1/api-docs";

    @Operation(summary = "Download OpenAPI spec as pretty-printed JSON")
    @GetMapping("/public/api-docs/export.json")
    public ResponseEntity<String> exportJson() {
        try {
            RestTemplate rt = new RestTemplate();
            String json = rt.getForObject(OPENAPI_JSON_URL, String.class);
            ObjectMapper mapper = new ObjectMapper();
            Object pretty = mapper.readValue(json, Object.class);
            String prettyJson = mapper.writerWithDefaultPrettyPrinter().writeValueAsString(pretty);
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_JSON)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=difabelzone-openapi.json")
                    .body(prettyJson);
        } catch (Exception e) {
            return ResponseEntity.ok()
                    .contentType(MediaType.TEXT_PLAIN)
                    .body("Error fetching OpenAPI spec: " + e.getMessage());
        }
    }
}
