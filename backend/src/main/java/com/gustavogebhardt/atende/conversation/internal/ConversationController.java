package com.gustavogebhardt.atende.conversation.internal;

import com.gustavogebhardt.atende.conversation.ConversationQueryService;
import com.gustavogebhardt.atende.crm.LeadService;
import com.gustavogebhardt.atende.crm.LeadView;
import com.gustavogebhardt.atende.identity.UserAccount;
import com.gustavogebhardt.atende.identity.UserDirectory;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class ConversationController {

    private final ConversationQueryService queryService;
    private final ConversationCommandService commandService;
    private final LeadService leadService;
    private final UserDirectory userDirectory;

    public ConversationController(
            ConversationQueryService queryService,
            ConversationCommandService commandService,
            LeadService leadService,
            UserDirectory userDirectory
    ) {
        this.queryService = queryService;
        this.commandService = commandService;
        this.leadService = leadService;
        this.userDirectory = userDirectory;
    }

    @GetMapping("/conversations")
    public List<ConversationQueryService.ConversationSummary> list(@RequestParam(required = false) String status) {
        return queryService.list(status);
    }

    @GetMapping("/conversations/{id}")
    public ConversationDetailResponse get(@PathVariable UUID id) {
        commandService.markRead(id);
        ConversationQueryService.ConversationDetail detail = queryService.get(id);
        return new ConversationDetailResponse(detail.conversation(), detail.messages(), detail.lead());
    }

    @PostMapping("/conversations/{id}/takeover")
    public ConversationQueryService.ConversationDetail takeover(
            @PathVariable UUID id,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return commandService.takeover(id, acceptLanguage);
    }

    @PostMapping("/conversations/{id}/release")
    public ConversationQueryService.ConversationDetail release(
            @PathVariable UUID id,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return commandService.release(id, acceptLanguage);
    }

    @PostMapping("/conversations/{id}/assign")
    public ConversationQueryService.ConversationDetail assign(
            @PathVariable UUID id,
            @Valid @RequestBody AssignRequest request
    ) {
        return commandService.assign(id, request.agentId());
    }

    @PostMapping("/conversations/{id}/messages")
    public ConversationQueryService.ConversationDetail reply(
            @PathVariable UUID id,
            @Valid @RequestBody ReplyRequest request
    ) {
        return commandService.reply(id, request.body());
    }

    @PostMapping("/conversations/{id}/resolve")
    public ConversationQueryService.ConversationDetail resolve(@PathVariable UUID id) {
        return commandService.resolve(id);
    }

    @GetMapping("/agents")
    public List<UserAccount> agents() {
        return userDirectory.listActive();
    }

    public record ConversationDetailResponse(
            ConversationQueryService.ConversationSummary conversation,
            List<ConversationQueryService.MessageView> messages,
            LeadView lead
    ) {
    }

    public record ReplyRequest(@NotBlank @Size(max = 4000) String body) {
    }

    public record AssignRequest(@NotNull UUID agentId) {
    }
}
