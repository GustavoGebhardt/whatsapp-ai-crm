package com.gustavogebhardt.atende.crm.internal;

import com.gustavogebhardt.atende.crm.LeadService;
import com.gustavogebhardt.atende.crm.LeadStage;
import com.gustavogebhardt.atende.crm.LeadView;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/leads")
public class LeadController {

    private final LeadService leadService;

    public LeadController(LeadService leadService) {
        this.leadService = leadService;
    }

    @GetMapping
    public List<LeadView> list() {
        return leadService.listAll();
    }

    @PatchMapping("/{id}/stage")
    public LeadView updateStage(@PathVariable UUID id, @Valid @RequestBody StageUpdate request) {
        return leadService.updateStage(id, request.stage());
    }

    public record StageUpdate(@NotNull LeadStage stage) {
    }
}
