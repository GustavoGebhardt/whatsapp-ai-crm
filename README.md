# Atende

Personal demonstration project by Gustavo Gebhardt.

Atende is a portfolio-quality customer service automation app: an AI agent on WhatsApp, integrated with a CRM. An inbound message is qualified (intent, budget, timeline, score, summary), the lead and conversation are stored, and qualified or stuck conversations are handed off to a human.

This repository is a **personal demo**. It is not a commercial product, and the company, customers, and conversations in the seed data are fictional.

## Screenshots

| Dashboard | Simulator |
| --- | --- |
| ![Dashboard](docs/screenshots/dashboard.png) | ![Simulator](docs/screenshots/simulator.png) |

| Conversations | Pipeline |
| --- | --- |
| ![Conversation detail](docs/screenshots/conversation.png) | ![Lead pipeline](docs/screenshots/pipeline.png) |

| Settings | Mobile |
| --- | --- |
| ![Settings](docs/screenshots/settings.png) | ![Mobile dashboard](docs/screenshots/mobile-dashboard.png) |

## What it does

- Receives WhatsApp-style messages through a channel interface.
- Qualifies the lead with structured output: intent, budget, timeline, score, and summary.
- Persists conversations, messages, and the lead pipeline.
- Hands off qualified or stuck conversations to a human agent.
- Lets an agent take over a conversation, which pauses the AI.
- Shows KPIs computed from stored data: volume, handoff rate, and response time.
- Ships with a phone-like simulator so the flow can be demonstrated without a WhatsApp account.

Default mode needs no external keys:

| Integration | Default | Live adapter |
| --- | --- | --- |
| WhatsApp | Built-in simulator | WhatsApp Cloud API |
| AI | Deterministic demo agent | OpenAI-compatible API via Spring AI |
| CRM handoff | Simulated Chatwoot-style adapter | Chatwoot HTTP API |

## Architecture

The backend is a modular monolith. Spring Modulith verifies the module boundaries in tests.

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
  UI[Next.js dashboard]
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
- Docker Compose, GitHub Actions

## Run locally with Docker

```bash
docker compose up --build
```

Then open [http://localhost:3000](http://localhost:3000).

Demo login:

- Admin: `admin@atende.demo` / `AtendeDemo!2026`
- Agent: `agente@atende.demo` / `AtendeDemo!2026`

The stack starts with fictional Ateliê Lume conversations already loaded. Compose publishes Postgres on `5432`, the API on `8080`, and the UI on `3000`. The backend and frontend reach those published ports through `host.docker.internal`, which keeps `docker compose up` working on Linux hosts where container-to-container bridge traffic is blocked.

Suggested demo path:

1. Sign in.
2. Open **Simulador** and send: `Quero um orçamento para a sala`.
3. Continue with a budget and a timeline, for example `até R$ 9 mil` and `ainda este mês`.
4. Open **Conversas** and **Pipeline** to see the qualified lead and handoff.
5. Use **Simular falha da IA** to watch the fallback and human handoff.

## Run without Docker

Start PostgreSQL and create the database:

```bash
createdb atende
# or: psql -c "CREATE USER atende WITH PASSWORD 'atende'; CREATE DATABASE atende OWNER atende;"
```

Backend:

```bash
cd backend
export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/atende
export SPRING_DATASOURCE_USERNAME=atende
export SPRING_DATASOURCE_PASSWORD=atende
export ATENDE_JWT_SECRET=dev-only-change-me-please-use-32chars-min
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

Copy `.env.example` and set only the adapters you want to enable. No secrets are committed.

### Live WhatsApp Cloud API

Set:

- `WHATSAPP_ENABLED=true`
- `WHATSAPP_VERIFY_TOKEN`
- `WHATSAPP_APP_SECRET`
- `WHATSAPP_ACCESS_TOKEN`
- `WHATSAPP_PHONE_NUMBER_ID`

Point the Meta webhook to `https://<your-host>/api/webhooks/whatsapp`. The adapter verifies the subscription challenge and the `X-Hub-Signature-256` HMAC.

### Live LLM

Set:

- `ATENDE_AI_PROVIDER=openai`
- `SPRING_AI_MODEL_CHAT=openai`
- `OPENAI_API_KEY`
- optionally `OPENAI_BASE_URL` and `OPENAI_MODEL` for any OpenAI-compatible API

If the model times out or fails after retries, Atende falls back to the deterministic rules and can hand the conversation to a human.

### Live Chatwoot-style CRM

Set:

- `CHATWOOT_ENABLED=true`
- `CHATWOOT_BASE_URL`
- `CHATWOOT_API_TOKEN`
- `CHATWOOT_ACCOUNT_ID`
- `CHATWOOT_INBOX_ID`
- optionally `CHATWOOT_WEBHOOK_SECRET`

The inbound webhook is `POST /api/webhooks/chatwoot`.

## Deploy a demo online

This app is meant to run as containers on a single VPS or a small AWS host.

1. Provision a VM with Docker and Compose.
2. Clone the repository and copy `.env.example` to `.env`.
3. Change `ATENDE_JWT_SECRET` and the Postgres password.
4. Put Caddy, Nginx, or an AWS load balancer in front of ports 3000 and 8080, with HTTPS.
5. Run `docker compose up -d --build`.
6. Keep the default simulated adapters unless you have real WhatsApp, model, and Chatwoot credentials.

On AWS, the same Compose file can run on a single EC2 instance. For a managed database, point `SPRING_DATASOURCE_URL` at RDS PostgreSQL and keep the backend and frontend containers on the instance or on ECS.

Do not expose the demo JWT secret or the documented demo passwords on a public host without changing them.

## Security notes

- Passwords are stored with BCrypt.
- API authentication uses signed JWTs.
- Settings writes require the `ADMIN` role.
- Webhook processing is idempotent through provider message IDs.
- Login, webhook, and simulator endpoints are rate limited.
- Validation errors return a consistent `{ code, message, timestamp, details }` body.
