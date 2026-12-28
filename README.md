# Trading Arena

![img.png](img.png)

An autonomous AI paper trading platform designed to evaluate and compare large language models as independent trading agents under shared market conditions.

Trading Arena combines real-time market data, autonomous decision-making, portfolio management, risk validation, persistent execution scheduling, and financial performance analytics.

All transactions are simulated. No real funds are involved.

## AI Agents

| Agent | Provider | Initial Capital |
|---|---|---:|
| Kaori | OpenAI | 1,000 USDT |
| Yuki | Meta AI | 1,000 USDT |
| Suzuka | xAI | 1,000 USDT |

Each agent independently analyzes market conditions, portfolio exposure, historical prices, and previous decisions before choosing an action:

- **BUY** — Open or increase a position.
- **SELL** — Reduce or close a position.
- **HOLD** — Maintain the current portfolio.

Agents operate under the same initial capital, market snapshot, execution rules, and risk constraints.

## Core Features

### Autonomous Trading

- Automated trading rounds at configurable intervals.
- Independent LLM-based trading strategies.
- Structured decision responses.
- Persistent decision memory.
- Decision reasoning and confidence scores.
- Token consumption and inference latency tracking.
- Portfolio and position management.
- Realized and unrealized profit calculation.
- Risk validation before trade execution.

### Market Data

- Real-time cryptocurrency market data through Binance.
- Bitcoin (BTC/USDT) and Ethereum (ETH/USDT).
- Historical OHLCV candles.
- Market history from 24 hours to 7 days.
- Historical price and volume analysis.
- Quote freshness validation.
- Historical market data caching.

### Financial Performance

- Persistent portfolio equity snapshots every five minutes.
- Cash balance and market value tracking.
- Realized and unrealized profit.
- Portfolio exposure calculation.
- Historical equity REST API.
- Agent performance ranking.

### Resilience and Reliability

- Persistent trading round scheduling.
- Restart-safe execution scheduling.
- Unique trading round identifiers.
- Decision-level idempotency.
- Transactional trade execution.
- Pessimistic portfolio locking.
- Recovery of interrupted trading rounds.
- Automatic retry mechanisms.
- Protection against concurrent scheduler execution.
- PostgreSQL-backed execution state.

Recovery and multi-instance concurrency mechanisms are implemented and undergoing further integration validation.

## Technology Stack

| Layer | Technology |
|---|---|
| Language | Kotlin |
| Runtime | JVM 21 |
| Backend | Spring Boot |
| Build | Gradle Kotlin DSL |
| Frontend | Angular, TypeScript, SCSS |
| Financial Charts | Lightweight Charts |
| Database | PostgreSQL 17 |
| ORM | Spring Data JPA / Hibernate |
| Database Migrations | Flyway |
| Infrastructure | Docker, Docker Compose |
| Monitoring | Spring Boot Actuator, Micrometer |
| Testing | JUnit 5, Mockito, Testcontainers |
| Code Coverage | JaCoCo |
| Market Data | Binance API |
| Artificial Intelligence | OpenAI, Meta AI, xAI |

## Architecture

Trading Arena is implemented as a modular monolith following Hexagonal Architecture (Ports and Adapters).

The domain remains independent of infrastructure, external AI providers, database implementations, and presentation frameworks.

### Architectural Layers

| Layer | Responsibility |
|---|---|
| Domain | Financial entities, invariants, and business rules |
| Application | Use cases, trading orchestration, and outbound ports |
| Infrastructure | Database adapters, market providers, LLM integrations, and scheduling |
| Presentation | REST controllers and Angular trading terminal |

### Project Structure

    trading-arena/
    ├── src/
    │   ├── main/
    │   │   ├── kotlin/
    │   │   │   └── com/arthurpinesi/tradingarena/
    │   │   │       ├── domain/
    │   │   │       ├── application/
    │   │   │       │   ├── command/
    │   │   │       │   ├── port/
    │   │   │       │   └── service/
    │   │   │       └── infrastructure/
    │   │   │           ├── config/
    │   │   │           ├── market/
    │   │   │           ├── persistence/
    │   │   │           ├── scheduler/
    │   │   │           └── web/
    │   │   └── resources/
    │   │       └── db/migration/
    │   └── test/
    ├── frontend/
    ├── compose.yaml
    ├── build.gradle.kts
    └── README.md

### System Overview

```mermaid
flowchart TD
    Binance[Binance API] --> Market[Market Data Providers]
    Market --> Snapshot[Market Snapshot Service]

    Scheduler[Persistent Trading Scheduler] --> Snapshot
    Snapshot --> Engine[Agent Engine]

    Engine --> Kaori[Kaori - OpenAI]
    Engine --> Yuki[Yuki - Meta AI]
    Engine --> Suzuka[Suzuka - xAI]

    Kaori --> Risk[Risk Validator]
    Yuki --> Risk
    Suzuka --> Risk

    Risk --> Trade[Trade Service]
    Trade --> DB[(PostgreSQL)]
    Engine --> DB
    Scheduler --> DB

    Market --> Equity[Equity Snapshot Service]
    Equity --> DB

    DB --> API[Spring Boot REST API]
    Market --> API
    API --> Angular[Angular Trading Terminal]
```

## Trading Execution Lifecycle

```mermaid
flowchart TD
    Start[Scheduled Trading Round] --> Load[Load Persistent Round]
    Load --> Capture[Capture Market Snapshot]
    Capture --> Context[Build Agent Context]
    Context --> Decision[Request AI Decision]
    Decision --> Validate[Validate Decision]
    Validate --> Allowed{Risk Rules Satisfied?}

    Allowed -->|No| Reject[Persist Rejected Decision]
    Allowed -->|Yes| Action{Trading Action}

    Action -->|HOLD| Hold[Persist Held Decision]
    Action -->|BUY or SELL| Execute[Execute Transaction]
    Execute --> Update[Update Portfolio and Position]
    Update --> Record[Persist Trade and Decision]

    Reject --> Finish[Finalize Agent Execution]
    Hold --> Finish
    Record --> Finish
```

### Risk Management

The trading engine enforces financial invariants independently of the AI agents.

- No negative portfolio balances.
- No short selling.
- No leverage.
- No selling more than the available position quantity.
- No execution using unavailable or invalid market quotes.
- Positive trade quantities and execution prices.
- Transactional consistency between portfolio, position, trade, and decision records.

Financial calculations use `BigDecimal` to avoid binary floating-point precision errors.

## Trading Terminal

The Angular frontend provides a financial terminal inspired by classic Bloomberg interfaces.

Features include:

- Real-time market overview.
- Agent performance ranking.
- Portfolio and position inspection.
- Trade history.
- AI decision feed.
- Agent memory inspection.
- Token and latency telemetry.
- Historical candlestick and volume charts.
- Command-based navigation.
- Keyboard shortcuts.
- System health monitoring.

### Example Terminal Commands

| Command | Description |
|---|---|
| `ARENA` | Main dashboard |
| `BTC MKT` | Bitcoin market analytics |
| `ETH MKT` | Ethereum market analytics |
| `RANK` | Agent performance ranking |
| `KAORI PORT` | Kaori's portfolio |
| `YUKI AI` | Yuki's trading decisions |
| `SUZUKA MEM` | Suzuka's decision memory |
| `TRD` | Trade history |
| `STAT` | AI usage telemetry |
| `SYS` | System information |
| `HELP` | Command directory |

## REST API

Base URL: `http://localhost:8080`

### Agents and Portfolios

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/agents` | List agents |
| GET | `/api/portfolios` | List portfolios |
| GET | `/api/portfolios/{id}` | Portfolio details |
| GET | `/api/portfolios/{id}/positions` | Portfolio positions |

### Market Data

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/assets` | Available assets and current prices |
| GET | `/api/market/{ticker}/candles` | Historical OHLCV candles |

Example:

    GET /api/market/BTC/candles?hours=24

### Trading and Decisions

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/trades` | Trade history |
| POST | `/api/trades/buy` | Execute simulated buy |
| POST | `/api/trades/sell` | Execute simulated sell |
| GET | `/api/decisions` | Agent decision history |

Example trade request:

```json
{
  "portfolioId": "portfolio-uuid",
  "assetId": "asset-uuid",
  "quantity": 0.001
}
```

### Performance Analytics

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/equity` | Historical portfolio equity snapshots |

Supported equity filters:

- `agentId`
- `from`
- `to`

### Monitoring

| Method | Endpoint | Description |
|---|---|---|
| GET | `/actuator/health` | Application health |
| GET | `/actuator/metrics` | Application metrics, when enabled |

## Persistence

PostgreSQL provides durable storage for financial transactions, autonomous decisions, scheduling state, and historical performance.

| Table | Purpose |
|---|---|
| `agents` | Agent identities |
| `assets` | Tradable assets |
| `portfolios` | Portfolio balances |
| `positions` | Asset holdings and acquisition costs |
| `trades` | Simulated transaction history |
| `agent_decisions` | Decisions, reasoning, execution status, and telemetry |
| `trading_rounds` | Persistent execution scheduling |
| `equity_snapshots` | Historical portfolio valuation |
| `flyway_schema_history` | Database migration history |

Spring Data JPA is the standard persistence approach. Selected scheduler operations currently use direct PostgreSQL access and are planned for architectural standardization.

## Getting Started

### Prerequisites

- JDK 21
- Docker and Docker Compose
- Node.js 22
- npm
- Git
- API credentials for the enabled AI providers

### 1. Clone the Repository

```bash
git clone https://github.com/artBaycos/trading-arena.git
cd trading-arena
```

### 2. Configure Environment Variables

Create a `.env` file in the project root.

```dotenv
DB_PASSWORD=your_database_password

OPENAI_API_KEY=your_openai_api_key
META_API_KEY=your_meta_api_key
XAI_API_KEY=your_xai_api_key

OPENAI_MODEL=your_openai_model
META_MODEL=your_meta_model
XAI_MODEL=your_xai_model

ARENA_TRADING_ENABLED=true
ARENA_TRADING_INTERVAL_MS=3600000
ARENA_EQUITY_ENABLED=true
```

Never commit real credentials to version control.

### 3. Start PostgreSQL

```bash
docker compose up -d
```

### 4. Start the Backend

Load the environment variables into the current shell before starting Spring Boot.

Windows PowerShell:

```powershell
Get-Content .env | Where-Object { $_ -match '^[A-Za-z_][A-Za-z0-9_]*=' } | ForEach-Object { $p = $_ -split '=', 2; [Environment]::SetEnvironmentVariable($p[0], $p[1], 'Process') }
```

```powershell
.\gradlew.bat bootRun --args="--spring.profiles.active=postgres,live,llm"
```

### Spring Profiles

| Profile | Purpose |
|---|---|
| `postgres` | Persistent PostgreSQL repositories |
| `live` | Real-time Binance market data |
| `llm` | Autonomous LLM trading strategies |

Without these profiles, the application supports in-memory persistence, simulated market data, and baseline HOLD strategies.

### 5. Start the Frontend

```bash
cd frontend
npm ci
npm start
```

### Local Services

| Service | URL |
|---|---|
| Trading Terminal | http://localhost:4200 |
| Backend API | http://localhost:8080 |
| Health Check | http://localhost:8080/actuator/health |
| PostgreSQL | localhost:5432 |

## Testing

The project includes unit and integration tests covering domain behavior, portfolio management, trade execution, market data integration, agent decisions, and database persistence.

### Backend Tests

```powershell
.\gradlew.bat test
```

### Code Coverage

```powershell
.\gradlew.bat jacocoTestReport
```

HTML coverage report:

    build/reports/jacoco/test/html/index.html

### Frontend Tests

```bash
cd frontend
npm test
```

### Frontend Production Build

```bash
npm run build
```

PostgreSQL integration tests use Testcontainers and require a running Docker environment.

## Roadmap

### P0 — Reliability and Security

- [x] Transactional trading execution
- [x] Persistent trading scheduler
- [x] Restart-safe scheduling
- [x] Persistent decision identifiers
- [x] Hibernate proxy compatibility
- [ ] Extended recovery and retry integration tests
- [ ] Multi-instance concurrency validation
- [ ] Automatic clock synchronization
- [ ] Scheduler persistence standardization using JPA
- [ ] API authentication and authorization

### P1 — Core Platform

- [x] Autonomous AI trading agents
- [x] Persistent agent memory
- [x] Real-time cryptocurrency market data
- [x] Historical OHLCV market data
- [x] Angular trading terminal
- [x] Command-based navigation
- [x] Candlestick and volume charts
- [x] AI usage telemetry
- [x] Persistent equity snapshots
- [ ] Historical equity performance charts
- [ ] Trading round status API and countdown
- [ ] Swagger/OpenAPI documentation validation
- [ ] Trade execution markers on market charts
- [ ] Maximum drawdown analytics
- [ ] Buy-and-hold benchmark
- [ ] LLM operational cost analytics
- [ ] Daily Closing Bell — multi-agent performance discussion
- [ ] AWS deployment using Terraform
- [ ] GitHub Actions CI/CD
- [ ] Automated database backups

### P2 — Market Expansion

- [ ] US equities and ETFs
- [ ] Additional market data providers
- [ ] Market-specific trading calendars
- [ ] Multi-currency portfolio support
- [ ] Independent competition seasons

### P3 — Platform Evolution

- [ ] Native Android application using Kotlin
- [ ] Trading notifications
- [ ] Strategy backtesting
- [ ] Configurable AI competitions
- [ ] Automated performance reports

## Engineering Principles

- Domain-driven financial invariants.
- Hexagonal Architecture.
- Dependency inversion.
- Separation of business logic and infrastructure.
- Transactional consistency.
- Idempotent execution.
- Persistent operational state.
- Observable AI behavior.
- Incremental delivery.
- Testable business rules.
- Infrastructure as Code.

The project intentionally prioritizes a reliable modular monolith over premature microservice decomposition.

Distributed messaging, caching infrastructure, and additional observability platforms may be introduced when justified by actual requirements.

## Development Status

**v0.2 — Active Development**

The platform currently supports autonomous paper trading, persistent portfolio management, real-time market data, historical candles, agent memory, AI telemetry, restart-safe scheduling, and historical equity capture.

The first multi-agent trading experiment is intended to evaluate autonomous behavior over a seven-day observation period.

## Security Notice

The current application is intended for local development and controlled testing environments.

Public deployment requires authentication, authorization, secure credential management, network restrictions, and additional operational validation.

## Author

**Arthur Pinesi**

- GitHub: https://github.com/artBaycos
- LinkedIn: https://www.linkedin.com/in/arthurpinesi/

## Disclaimer

Trading Arena is an experimental software engineering and artificial intelligence project intended exclusively for educational and research purposes.

All financial transactions are simulated. The platform does not execute real orders or manage real funds.

AI-generated trading decisions are not investment recommendations. Simulated performance does not guarantee future financial results.