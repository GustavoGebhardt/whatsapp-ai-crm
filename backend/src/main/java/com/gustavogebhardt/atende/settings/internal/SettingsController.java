package com.gustavogebhardt.atende.settings.internal;

import com.gustavogebhardt.atende.settings.AgentSettings;
import com.gustavogebhardt.atende.settings.AgentSettingsService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/settings")
public class SettingsController {

    private final AgentSettingsService settingsService;

    public SettingsController(AgentSettingsService settingsService) {
        this.settingsService = settingsService;
    }

    @GetMapping
    public AgentSettings get() {
        return settingsService.current();
    }

    @PutMapping
    public AgentSettings update(@Valid @RequestBody SettingsUpdateRequest request) {
        return settingsService.update(new AgentSettingsService.AgentSettingsUpdate(
                request.businessName(),
                request.greeting(),
                request.qualificationThreshold(),
                request.maxAiTurns(),
                request.aiTimeoutMs(),
                request.aiMaxRetries(),
                request.handoffOnAiFailure()
        ));
    }

    public record SettingsUpdateRequest(
            @NotBlank @Size(max = 120) String businessName,
            @NotBlank @Size(max = 1000) String greeting,
            @Min(0) @Max(100) int qualificationThreshold,
            @Min(1) @Max(20) int maxAiTurns,
            @Min(500) @Max(30000) int aiTimeoutMs,
            @Min(0) @Max(5) int aiMaxRetries,
            boolean handoffOnAiFailure
    ) {
    }
}
