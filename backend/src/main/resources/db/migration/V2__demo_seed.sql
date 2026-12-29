-- Fictional demo data for Ateliê Lume. Not real customers.

INSERT INTO users (id, email, password_hash, display_name, role, active, created_at) VALUES
    ('11111111-1111-1111-1111-111111111111', 'admin@atende.demo', '$2b$10$UQyithrpf0A.V655EKK1telWkbQaylD89amgsyaTRxonQExDHjATi', 'Marina Costa', 'ADMIN', TRUE, '2026-12-01T12:00:00Z'),
    ('22222222-2222-2222-2222-222222222222', 'agente@atende.demo', '$2b$10$UQyithrpf0A.V655EKK1telWkbQaylD89amgsyaTRxonQExDHjATi', 'Rafael Nunes', 'AGENT', TRUE, '2026-12-01T12:00:00Z'),
    ('33333333-3333-3333-3333-333333333333', 'camila@atende.demo', '$2b$10$UQyithrpf0A.V655EKK1telWkbQaylD89amgsyaTRxonQExDHjATi', 'Camila Duarte', 'AGENT', TRUE, '2026-12-02T09:00:00Z');

INSERT INTO agent_settings (
    id, business_name, greeting, qualification_threshold, max_ai_turns, ai_timeout_ms, ai_max_retries, handoff_on_ai_failure, updated_at
) VALUES (
    1,
    'Ateliê Lume',
    'Olá! Sou a assistente do Ateliê Lume. Posso ajudar com orçamento, visita ao showroom ou um projeto de iluminação. Como posso te chamar e o que você procura?',
    70,
    6,
    8000,
    2,
    TRUE,
    '2026-12-20T10:00:00Z'
);

INSERT INTO conversations (
    id, customer_phone, customer_name, channel, status, ai_paused, assigned_agent_id,
    last_message_at, last_message_preview, unread_count, ai_turn_count, created_at, updated_at
) VALUES
    ('aaaaaaaa-0001-0001-0001-000000000001', '+5511988112201', 'Helena Prado', 'simulator', 'WAITING_HUMAN', TRUE, NULL,
     '2026-12-28T18:12:00Z', 'Obrigado pelas informações. Vou encaminhar seu atendimento para um especialista.', 1, 3,
     '2026-12-28T18:04:00Z', '2026-12-28T18:12:00Z'),
    ('aaaaaaaa-0001-0001-0001-000000000002', '+5511988112202', 'Bruno Azevedo', 'simulator', 'ASSIGNED', TRUE, '22222222-2222-2222-2222-222222222222',
     '2026-12-28T16:40:00Z', 'Consigo passar no showroom amanhã às 11h.', 0, 2,
     '2026-12-28T16:21:00Z', '2026-12-28T16:40:00Z'),
    ('aaaaaaaa-0001-0001-0001-000000000003', '+5521997003344', 'Lívia Martins', 'simulator', 'OPEN', FALSE, NULL,
     '2026-12-28T15:08:00Z', 'Perfeito. Para eu indicar as peças certas, qual faixa de investimento você imagina para este projeto?', 0, 2,
     '2026-12-28T15:02:00Z', '2026-12-28T15:08:00Z'),
    ('aaaaaaaa-0001-0001-0001-000000000004', '+5531996127788', 'Caio Figueira', 'simulator', 'RESOLVED', TRUE, '33333333-3333-3333-3333-333333333333',
     '2026-12-27T19:30:00Z', 'Pedido confirmado. Qualquer coisa, é só chamar.', 0, 2,
     '2026-12-27T18:50:00Z', '2026-12-27T19:30:00Z'),
    ('aaaaaaaa-0001-0001-0001-000000000005', '+5511977445566', 'Sofia Ribeiro', 'simulator', 'WAITING_HUMAN', TRUE, NULL,
     '2026-12-28T14:11:00Z', 'Tive uma instabilidade agora. Vou pedir para um atendente humano continuar com você.', 2, 1,
     '2026-12-28T14:10:00Z', '2026-12-28T14:11:00Z'),
    ('aaaaaaaa-0001-0001-0001-000000000006', '+5541988332211', 'Diego Pires', 'simulator', 'OPEN', FALSE, NULL,
     '2026-12-28T11:45:00Z', 'Anotado. E qual o prazo ideal — algo urgente, ainda neste mês, ou com mais flexibilidade?', 0, 3,
     '2026-12-28T11:30:00Z', '2026-12-28T11:45:00Z');

INSERT INTO messages (id, conversation_id, direction, sender_type, sender_user_id, body, provider_message_id, created_at) VALUES
    ('bbbbbbbb-0001-0001-0001-000000000001', 'aaaaaaaa-0001-0001-0001-000000000001', 'IN', 'CUSTOMER', NULL, 'Oi, quero um orçamento para iluminar a sala e a varanda.', 'seed-h-1', '2026-12-28T18:04:00Z'),
    ('bbbbbbbb-0001-0001-0001-000000000002', 'aaaaaaaa-0001-0001-0001-000000000001', 'OUT', 'AI', NULL, 'Perfeito. Para eu indicar as peças certas, qual faixa de investimento você imagina para este projeto?', NULL, '2026-12-28T18:04:02Z'),
    ('bbbbbbbb-0001-0001-0001-000000000003', 'aaaaaaaa-0001-0001-0001-000000000001', 'IN', 'CUSTOMER', NULL, 'Penso em até R$ 12 mil.', 'seed-h-2', '2026-12-28T18:08:00Z'),
    ('bbbbbbbb-0001-0001-0001-000000000004', 'aaaaaaaa-0001-0001-0001-000000000001', 'OUT', 'AI', NULL, 'Anotado. E qual o prazo ideal — algo urgente, ainda neste mês, ou com mais flexibilidade?', NULL, '2026-12-28T18:08:01Z'),
    ('bbbbbbbb-0001-0001-0001-000000000005', 'aaaaaaaa-0001-0001-0001-000000000001', 'IN', 'CUSTOMER', NULL, 'Preciso resolver ainda este mês, a obra termina semana que vem.', 'seed-h-3', '2026-12-28T18:12:00Z'),
    ('bbbbbbbb-0001-0001-0001-000000000006', 'aaaaaaaa-0001-0001-0001-000000000001', 'OUT', 'AI', NULL, 'Obrigado pelas informações. Vou encaminhar seu atendimento para um especialista.', NULL, '2026-12-28T18:12:02Z'),

    ('bbbbbbbb-0001-0001-0001-000000000011', 'aaaaaaaa-0001-0001-0001-000000000002', 'IN', 'CUSTOMER', NULL, 'Queria agendar uma visita ao showroom.', 'seed-b-1', '2026-12-28T16:21:00Z'),
    ('bbbbbbbb-0001-0001-0001-000000000012', 'aaaaaaaa-0001-0001-0001-000000000002', 'OUT', 'AI', NULL, 'Claro. Qual o melhor período para você?', NULL, '2026-12-28T16:21:02Z'),
    ('bbbbbbbb-0001-0001-0001-000000000013', 'aaaaaaaa-0001-0001-0001-000000000002', 'IN', 'CUSTOMER', NULL, 'Amanhã de manhã, se possível.', 'seed-b-2', '2026-12-28T16:28:00Z'),
    ('bbbbbbbb-0001-0001-0001-000000000014', 'aaaaaaaa-0001-0001-0001-000000000002', 'OUT', 'SYSTEM', '22222222-2222-2222-2222-222222222222', 'Rafael Nunes assumiu o atendimento. A IA foi pausada.', NULL, '2026-12-28T16:32:00Z'),
    ('bbbbbbbb-0001-0001-0001-000000000015', 'aaaaaaaa-0001-0001-0001-000000000002', 'OUT', 'AGENT', '22222222-2222-2222-2222-222222222222', 'Oi Bruno, sou o Rafael. Temos horário às 11h. Fica bom?', NULL, '2026-12-28T16:33:00Z'),
    ('bbbbbbbb-0001-0001-0001-000000000016', 'aaaaaaaa-0001-0001-0001-000000000002', 'IN', 'CUSTOMER', NULL, 'Consigo passar no showroom amanhã às 11h.', 'seed-b-3', '2026-12-28T16:40:00Z'),

    ('bbbbbbbb-0001-0001-0001-000000000021', 'aaaaaaaa-0001-0001-0001-000000000003', 'IN', 'CUSTOMER', NULL, 'Estou montando um projeto de iluminação para o apartamento.', 'seed-l-1', '2026-12-28T15:02:00Z'),
    ('bbbbbbbb-0001-0001-0001-000000000022', 'aaaaaaaa-0001-0001-0001-000000000003', 'OUT', 'AI', NULL, 'Olá! Sou a assistente do Ateliê Lume. Posso ajudar com orçamento, visita ao showroom ou um projeto de iluminação.', NULL, '2026-12-28T15:02:02Z'),
    ('bbbbbbbb-0001-0001-0001-000000000023', 'aaaaaaaa-0001-0001-0001-000000000003', 'IN', 'CUSTOMER', NULL, 'Quero um projeto completo, ainda estou escolhendo as peças.', 'seed-l-2', '2026-12-28T15:08:00Z'),
    ('bbbbbbbb-0001-0001-0001-000000000024', 'aaaaaaaa-0001-0001-0001-000000000003', 'OUT', 'AI', NULL, 'Perfeito. Para eu indicar as peças certas, qual faixa de investimento você imagina para este projeto?', NULL, '2026-12-28T15:08:01Z'),

    ('bbbbbbbb-0001-0001-0001-000000000031', 'aaaaaaaa-0001-0001-0001-000000000004', 'IN', 'CUSTOMER', NULL, 'Quero comprar a luminária de piso que vi no catálogo.', 'seed-c-1', '2026-12-27T18:50:00Z'),
    ('bbbbbbbb-0001-0001-0001-000000000032', 'aaaaaaaa-0001-0001-0001-000000000004', 'OUT', 'AI', NULL, 'Perfeito. Para eu indicar as peças certas, qual faixa de investimento você imagina para este projeto?', NULL, '2026-12-27T18:50:02Z'),
    ('bbbbbbbb-0001-0001-0001-000000000033', 'aaaaaaaa-0001-0001-0001-000000000004', 'IN', 'CUSTOMER', NULL, 'Até 3 mil, e preciso esta semana.', 'seed-c-2', '2026-12-27T18:55:00Z'),
    ('bbbbbbbb-0001-0001-0001-000000000034', 'aaaaaaaa-0001-0001-0001-000000000004', 'OUT', 'AGENT', '33333333-3333-3333-3333-333333333333', 'Pedido confirmado. Qualquer coisa, é só chamar.', NULL, '2026-12-27T19:30:00Z'),

    ('bbbbbbbb-0001-0001-0001-000000000041', 'aaaaaaaa-0001-0001-0001-000000000005', 'IN', 'CUSTOMER', NULL, '/falha-ia preciso de ajuda com a garantia da peça', 'seed-s-1', '2026-12-28T14:10:00Z'),
    ('bbbbbbbb-0001-0001-0001-000000000042', 'aaaaaaaa-0001-0001-0001-000000000005', 'OUT', 'AI', NULL, 'Tive uma instabilidade agora. Vou pedir para um atendente humano continuar com você.', NULL, '2026-12-28T14:11:00Z'),

    ('bbbbbbbb-0001-0001-0001-000000000051', 'aaaaaaaa-0001-0001-0001-000000000006', 'IN', 'CUSTOMER', NULL, 'Bom dia, quanto custa um projeto para o escritório?', 'seed-d-1', '2026-12-28T11:30:00Z'),
    ('bbbbbbbb-0001-0001-0001-000000000052', 'aaaaaaaa-0001-0001-0001-000000000006', 'OUT', 'AI', NULL, 'Perfeito. Para eu indicar as peças certas, qual faixa de investimento você imagina para este projeto?', NULL, '2026-12-28T11:30:02Z'),
    ('bbbbbbbb-0001-0001-0001-000000000053', 'aaaaaaaa-0001-0001-0001-000000000006', 'IN', 'CUSTOMER', NULL, 'Algo em torno de 8 mil.', 'seed-d-2', '2026-12-28T11:45:00Z'),
    ('bbbbbbbb-0001-0001-0001-000000000054', 'aaaaaaaa-0001-0001-0001-000000000006', 'OUT', 'AI', NULL, 'Anotado. E qual o prazo ideal — algo urgente, ainda neste mês, ou com mais flexibilidade?', NULL, '2026-12-28T11:45:01Z');

INSERT INTO leads (
    id, conversation_id, name, phone, intent, budget, timeline, score, summary, stage, qualified, qualification_source, created_at, updated_at
) VALUES
    ('cccccccc-0001-0001-0001-000000000001', 'aaaaaaaa-0001-0001-0001-000000000001', 'Helena Prado', '+5511988112201', 'ORCAMENTO', 'R$ 12 mil', 'ESTE_MES', 90,
     'Helena Prado procura orçamento, com orçamento R$ 12 mil e prazo este mês. Score 90.', 'HANDOFF', TRUE, 'DEMO',
     '2026-12-28T18:04:00Z', '2026-12-28T18:12:00Z'),
    ('cccccccc-0001-0001-0001-000000000002', 'aaaaaaaa-0001-0001-0001-000000000002', 'Bruno Azevedo', '+5511988112202', 'VISITA', NULL, 'URGENTE', 60,
     'Bruno Azevedo quer agendar uma visita ao showroom. Score 60.', 'HANDOFF', FALSE, 'DEMO',
     '2026-12-28T16:21:00Z', '2026-12-28T16:40:00Z'),
    ('cccccccc-0001-0001-0001-000000000003', 'aaaaaaaa-0001-0001-0001-000000000003', 'Lívia Martins', '+5521997003344', 'PROJETO', NULL, NULL, 50,
     'Lívia Martins está montando um projeto de iluminação. Score 50.', 'QUALIFYING', FALSE, 'DEMO',
     '2026-12-28T15:02:00Z', '2026-12-28T15:08:00Z'),
    ('cccccccc-0001-0001-0001-000000000004', 'aaaaaaaa-0001-0001-0001-000000000004', 'Caio Figueira', '+5531996127788', 'COMPRA', '3 mil', 'URGENTE', 95,
     'Caio Figueira quer comprar uma luminária, com orçamento até 3 mil e prazo urgente. Score 95.', 'WON', TRUE, 'DEMO',
     '2026-12-27T18:50:00Z', '2026-12-27T19:30:00Z'),
    ('cccccccc-0001-0001-0001-000000000005', 'aaaaaaaa-0001-0001-0001-000000000005', 'Sofia Ribeiro', '+5511977445566', 'SUPORTE', NULL, NULL, 40,
     'Sofia Ribeiro pediu suporte de garantia. A IA falhou e a conversa foi para um humano. Score 40.', 'HANDOFF', FALSE, 'FALLBACK',
     '2026-12-28T14:10:00Z', '2026-12-28T14:11:00Z'),
    ('cccccccc-0001-0001-0001-000000000006', 'aaaaaaaa-0001-0001-0001-000000000006', 'Diego Pires', '+5541988332211', 'ORCAMENTO', '8 mil', NULL, 70,
     'Diego Pires pediu orçamento para o escritório, com faixa em torno de 8 mil. Score 70.', 'QUALIFYING', FALSE, 'DEMO',
     '2026-12-28T11:30:00Z', '2026-12-28T11:45:00Z');

INSERT INTO handoff_records (id, conversation_id, reason, adapter, external_ref, created_at) VALUES
    ('dddddddd-0001-0001-0001-000000000001', 'aaaaaaaa-0001-0001-0001-000000000001', 'QUALIFIED', 'simulated', 'sim-cw-helena', '2026-12-28T18:12:02Z'),
    ('dddddddd-0001-0001-0001-000000000002', 'aaaaaaaa-0001-0001-0001-000000000002', 'MANUAL', 'simulated', 'sim-cw-bruno', '2026-12-28T16:32:00Z'),
    ('dddddddd-0001-0001-0001-000000000003', 'aaaaaaaa-0001-0001-0001-000000000005', 'AI_FAILURE', 'simulated', 'sim-cw-sofia', '2026-12-28T14:11:00Z');

INSERT INTO response_timings (id, conversation_id, inbound_message_id, outbound_message_id, response_ms, created_at) VALUES
    ('eeeeeeee-0001-0001-0001-000000000001', 'aaaaaaaa-0001-0001-0001-000000000001', 'bbbbbbbb-0001-0001-0001-000000000001', 'bbbbbbbb-0001-0001-0001-000000000002', 1800, '2026-12-28T18:04:02Z'),
    ('eeeeeeee-0001-0001-0001-000000000002', 'aaaaaaaa-0001-0001-0001-000000000001', 'bbbbbbbb-0001-0001-0001-000000000003', 'bbbbbbbb-0001-0001-0001-000000000004', 1200, '2026-12-28T18:08:01Z'),
    ('eeeeeeee-0001-0001-0001-000000000003', 'aaaaaaaa-0001-0001-0001-000000000001', 'bbbbbbbb-0001-0001-0001-000000000005', 'bbbbbbbb-0001-0001-0001-000000000006', 1600, '2026-12-28T18:12:02Z'),
    ('eeeeeeee-0001-0001-0001-000000000004', 'aaaaaaaa-0001-0001-0001-000000000003', 'bbbbbbbb-0001-0001-0001-000000000021', 'bbbbbbbb-0001-0001-0001-000000000022', 1400, '2026-12-28T15:02:02Z'),
    ('eeeeeeee-0001-0001-0001-000000000005', 'aaaaaaaa-0001-0001-0001-000000000006', 'bbbbbbbb-0001-0001-0001-000000000051', 'bbbbbbbb-0001-0001-0001-000000000052', 1500, '2026-12-28T11:30:02Z');

INSERT INTO qualification_attempts (id, conversation_id, provider, success, latency_ms, error_message, created_at) VALUES
    ('ffffffff-0001-0001-0001-000000000001', 'aaaaaaaa-0001-0001-0001-000000000001', 'DEMO', TRUE, 40, NULL, '2026-12-28T18:12:01Z'),
    ('ffffffff-0001-0001-0001-000000000002', 'aaaaaaaa-0001-0001-0001-000000000005', 'FALLBACK', FALSE, 12, 'fallback', '2026-12-28T14:10:30Z');
