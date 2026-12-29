package com.gustavogebhardt.atende.settings.internal;

import com.gustavogebhardt.atende.settings.AgentSettings;
import com.gustavogebhardt.atende.settings.AgentSettingsService;
import com.gustavogebhardt.atende.shared.ApiException;
import com.gustavogebhardt.atende.shared.Time;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class JpaAgentSettingsService implements AgentSettingsService {

    private final AgentSettingsRepository repository;

    public JpaAgentSettingsService(AgentSettingsRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional(readOnly = true)
    public AgentSettings current() {
        return repository.findById((short) 1)
                .map(this::toDto)
                .orElseThrow(() -> ApiException.notFound("Configurações do agente não encontradas."));
    }

    @Override
    @Transactional
    public AgentSettings update(AgentSettingsUpdate update) {
        if (update.qualificationThreshold() < 0 || update.qualificationThreshold() > 100) {
            throw ApiException.badRequest("O limiar de qualificação deve estar entre 0 e 100.");
        }
        if (update.maxAiTurns() < 1 || update.maxAiTurns() > 20) {
            throw ApiException.badRequest("O máximo de turnos da IA deve estar entre 1 e 20.");
        }
        if (update.aiTimeoutMs() < 500 || update.aiTimeoutMs() > 30_000) {
            throw ApiException.badRequest("O timeout da IA deve estar entre 500 e 30000 ms.");
        }
        if (update.aiMaxRetries() < 0 || update.aiMaxRetries() > 5) {
            throw ApiException.badRequest("O número de tentativas deve estar entre 0 e 5.");
        }
        AgentSettingsEntity entity = repository.findById((short) 1)
                .orElseThrow(() -> ApiException.notFound("Configurações do agente não encontradas."));
        entity.setBusinessName(update.businessName().trim());
        entity.setGreeting(update.greeting().trim());
        entity.setQualificationThreshold(update.qualificationThreshold());
        entity.setMaxAiTurns(update.maxAiTurns());
        entity.setAiTimeoutMs(update.aiTimeoutMs());
        entity.setAiMaxRetries(update.aiMaxRetries());
        entity.setHandoffOnAiFailure(update.handoffOnAiFailure());
        entity.setUpdatedAt(Time.now());
        return toDto(entity);
    }

    private AgentSettings toDto(AgentSettingsEntity entity) {
        return new AgentSettings(
                entity.getBusinessName(),
                entity.getGreeting(),
                entity.getQualificationThreshold(),
                entity.getMaxAiTurns(),
                entity.getAiTimeoutMs(),
                entity.getAiMaxRetries(),
                entity.isHandoffOnAiFailure(),
                entity.getUpdatedAt()
        );
    }
}
