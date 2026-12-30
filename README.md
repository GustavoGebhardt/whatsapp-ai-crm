# Atende

Atende is my demonstration of an AI assistant on WhatsApp, connected to a small CRM. A customer writes in, the assistant works out what they want, and a person takes over when the conversation is ready or stuck.

I built this as a personal project. Ateliê Lume, the customers, and the conversations in the sample data are fictional.

## Screenshots

The longer a customer waits, the larger their words.

![Queue](docs/screenshots/queue.png)

| Conversation | Simulator |
| --- | --- |
| ![Conversation](docs/screenshots/conversation.png) | ![Simulator](docs/screenshots/simulator.png) |

| Pipeline | Settings |
| --- | --- |
| ![Lead pipeline](docs/screenshots/pipeline.png) | ![Settings](docs/screenshots/settings.png) |

<img src="docs/screenshots/queue-mobile.png" alt="Queue on a phone" width="320">

## What it does

A message arrives from the simulator or from WhatsApp. Atende stores the conversation, qualifies the lead, and replies. When the lead is qualified, the thread stalls, or the model fails, the conversation moves to a human queue. An agent can take over, which pauses the assistant, and later return the thread to the AI.

The first screen, **Fila**, lists who is waiting for a person. Each row is the customer's last message, and its size grows with the waiting time. The other screens are **Conversas**, **Funil** (lead pipeline), **Simulador**, and **Ajustes** (settings). The visual rules are in [frontend/DESIGN.md](frontend/DESIGN.md).

The default setup needs no external account:

| Integration | Default | Live adapter |
| --- | --- | --- |
| WhatsApp | Built-in simulator | WhatsApp Cloud API |
| AI | Deterministic demo agent | OpenAI-compatible API via Spring AI |
| CRM handoff | Simulated Chatwoot-style adapter | Chatwoot HTTP API |

## Architecture

The backend is a modular monolith. Spring Modulith checks the module boundaries in the test suite.

```mermaid
flowchart LR
  subgraph channels [Channel]
    SIM[Simulator]
    WA[WhatsApp Cloud API]
  end
  subgraph core [Conversation]
    INBOX[Inbox service]
  end
  subgraph ai [Agent]
    DEMO[Demo agent]
    LLM[Spring AI adapter]
    FALLBACK[Rules fallback]
  end
  subgraph crm [CRM]
    LEADS[Lead pipeline]
  end
  subgraph handoff [Handoff]
    SIMCW[Simulated CRM]
    CW[Chatwoot adapter]
  end
  UI[Next.js UI]
  SIM --> INBOX
  WA --> INBOX
  INBOX --> DEMO
  INBOX --> LLM
  LLM --> FALLBACK
  INBOX --> LEADS
  INBOX --> SIMCW
  INBOX --> CW
  UI --> INBOX
  UI --> LEADS
```

### Message flow

```mermaid
sequenceDiagram
  participant C as Customer
  participant CH as Channel
  participant I as Inbox
  participant A as AI agent
  participant R as CRM
  participant H as Human agent

  C->>CH: Inbound WhatsApp or simulator message
  CH->>I: Idempotent receive
  I->>R: Create or update lead
  I->>A: Qualify with structured output
  alt AI succeeds
    A-->>I: Intent, budget, timeline, score, reply
  else Timeout, retry exhaustion, or simulated failure
    A-->>I: Rules fallback
  end
  I->>CH: Persist and send reply
  alt Qualified, stuck, or AI failure with handoff enabled
    I->>H: Pause AI and open handoff
  end
```

Modules:

- `identity` — login, JWT, roles `ADMIN` and `AGENT`
- `channel` — simulator and WhatsApp Cloud API adapter
- `agent` — demo agent, LLM adapter, timeout, retries, fallback
- `conversation` — inbox, assignment, takeover, idempotent webhooks
- `crm` — lead pipeline
- `handoff` — simulated adapter and optional Chatwoot adapter
- `analytics` — KPIs from stored data
- `settings` — agent behavior
- `shared` — errors, hashing, rate limiting, outbound port

## Stack

- Java 25, Spring Boot 4.1.4, Spring Modulith 2.1.3, Spring AI 2.0.4
- Next.js 16 App Router, TypeScript strict, React 19
- PostgreSQL 16 and Flyway migrations
- Docker Compose and GitHub Actions

## Run locally

```bash
docker compose up --build
```

Open [http://localhost:3000](http://localhost:3000).

Demo login:

- Admin: `admin@atende.demo` / `AtendeDemo!2026`
- Agent: `agente@atende.demo` / `AtendeDemo!2026`

Compose starts Postgres, the API, and the UI on the internal Docker network. Postgres is not published to the host. The UI is on port 3000 and the API is on port 8080.

The sample history covers the last seven days for Ateliê Lume. The default dataset and demo agent replies are in Brazilian Portuguese. Set `ATENDE_DEMO_LOCALE=en` to load the English sample history. When the UI language is English, the demo agent understands the customer and replies with an English summary.

A short path through the demo:

1. Sign in.
2. Open **Simulador** and send `Quero um orçamento para a sala`.
3. Continue with `até R$ 9 mil` and `ainda este mês`.
4. Watch the lead being filled in beside the conversation, then find the customer in **Fila** and in **Funil**.
5. Use **Simular falha da IA** to see the fallback and the handoff.

For an English walkthrough, start the stack with `ATENDE_DEMO_LOCALE=en`, switch the UI to English, and send `I need a quote for the living room`, then `up to R$ 9 thousand` and `still this month`.

## Run without Docker

Start PostgreSQL and create the database:

```bash
psql -c "CREATE USER atende WITH PASSWORD 'atende'; CREATE DATABASE atende OWNER atende;"
```

Backend:

```bash
cd backend
export SPRING_PROFILES_ACTIVE=demo
export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/atende
export SPRING_DATASOURCE_USERNAME=atende
export SPRING_DATASOURCE_PASSWORD=atende
mvn spring-boot:run
```

Frontend:

```bash
cd frontend
npm install
npm run dev
```

## Tests

```bash
cd backend && mvn test
cd frontend && npm test && npm run build
```

End-to-end smoke, with the stack already running:

```bash
cd frontend
PLAYWRIGHT_SKIP_WEBSERVER=1 PLAYWRIGHT_BASE_URL=http://localhost:3000 npx playwright test
```

Backend integration tests use Testcontainers and PostgreSQL.

## Configuration

Copy `.env.example` when you want to override the defaults. No secrets are committed.

- `ATENDE_DEMO_LOCALE` selects the sample dataset. `pt-BR` is the default. `en` loads the English history, greeting, and summaries. Restart the API after changing it so the sample text is rewritten.

### Live WhatsApp Cloud API

- `WHATSAPP_ENABLED=true`
- `WHATSAPP_VERIFY_TOKEN`
- `WHATSAPP_APP_SECRET`
- `WHATSAPP_ACCESS_TOKEN`
- `WHATSAPP_PHONE_NUMBER_ID`

Point the Meta webhook to `https://<your-host>/api/webhooks/whatsapp`. The adapter checks the subscription challenge and the `X-Hub-Signature-256` HMAC.

### Live model

- `ATENDE_AI_PROVIDER=openai`
- `SPRING_AI_MODEL_CHAT=openai`
- `OPENAI_API_KEY`
- optionally `OPENAI_BASE_URL` (host only, without `/v1`) and `OPENAI_MODEL`

If the model times out or fails after retries, Atende falls back to the deterministic rules and can hand the conversation to a person.

### Live Chatwoot-style CRM

- `CHATWOOT_ENABLED=true`
- `CHATWOOT_BASE_URL`
- `CHATWOOT_API_TOKEN`
- `CHATWOOT_ACCOUNT_ID`
- `CHATWOOT_INBOX_ID`
- `CHATWOOT_WEBHOOK_SECRET`, required to receive events

The inbound webhook is `POST /api/webhooks/chatwoot`. Without the secret it rejects every call.

## Deploy a demo

The app can run as containers on one VPS or a small AWS host.

1. Install Docker and Compose on the machine.
2. Clone the repository.
3. Set `SPRING_PROFILES_ACTIVE=prod` and a unique `ATENDE_JWT_SECRET` of at least 32 characters. Outside the demo and test profiles, the API refuses to start with the demo secret.
4. Change the Postgres password.
5. Put Caddy, Nginx, or a load balancer in front of the UI, with HTTPS.
6. Run `docker compose up -d --build`.
7. Leave the simulated adapters on unless the real WhatsApp, model, and Chatwoot credentials are available.

On AWS, the same Compose file can run on one EC2 instance. For a managed database, point `SPRING_DATASOURCE_URL` at RDS and keep Postgres unpublished.

Change the documented demo passwords before putting a public host online.

## Security

- Passwords are stored with BCrypt.
- API authentication uses signed JWTs.
- The demo JWT secret is accepted only in the `demo` and `test` profiles.
- Settings writes require the `ADMIN` role.
- Webhook processing is idempotent through provider message IDs.
- Login, webhook, and simulator endpoints are rate limited.
- Validation errors return a consistent `{ code, message, timestamp, details }` body.
- Postgres stays on the Compose network and is not published by default.
