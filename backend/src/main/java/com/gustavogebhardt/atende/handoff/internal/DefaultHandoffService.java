package com.gustavogebhardt.atende.handoff.internal;

import com.gustavogebhardt.atende.handoff.CrmHandoffPort;
import com.gustavogebhardt.atende.handoff.HandoffCommand;
import com.gustavogebhardt.atende.handoff.HandoffResult;
import com.gustavogebhardt.atende.handoff.HandoffService;
import com.gustavogebhardt.atende.shared.Time;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class DefaultHandoffService implements HandoffService {

    private final CrmHandoffPort crmHandoffPort;
    private final HandoffRecordRepository records;

    public DefaultHandoffService(CrmHandoffPort crmHandoffPort, HandoffRecordRepository records) {
        this.crmHandoffPort = crmHandoffPort;
        this.records = records;
    }

    @Override
    @Transactional
    public HandoffResult requestHandoff(HandoffCommand command) {
        HandoffResult result = crmHandoffPort.handoff(command);
        records.save(new HandoffRecordEntity(
                UUID.randomUUID(),
                command.conversationId(),
                command.reason(),
                result.adapter(),
                result.externalRef(),
                Time.now()
        ));
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public long count() {
        return records.count();
    }

    @Override
    @Transactional(readOnly = true)
    public long countByConversation(UUID conversationId) {
        return records.countByConversationId(conversationId);
    }
}
