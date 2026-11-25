# BankFlow – Digital Banking Platform

A full-stack digital banking platform built using Java, Spring Boot microservices, React, Kafka, Redis, MySQL, and Docker.

BankFlow demonstrates a modular banking architecture with secure authentication, account management, fund transfers, transaction processing, fraud detection, notifications, audit logging, and AI-assisted customer issue resolution.

## Architecture

```text
                 React Frontend
                       |
                       v
                  API Gateway
                       |
       +---------------+----------------+
       |               |                |
       v               v                v
  Auth Service   Account Service  Transaction Service
       |               |                |
       +---------------+----------------+
                       |
                Kafka Event Bus
                       |
       +---------------+----------------+
       |               |                |
       v               v                v
  Fraud Service  Notification Service  Audit Log Service
                       |
                       v
              Customer Issue Service
                       |
                 Ollama AI Assistant

Supporting infrastructure:
MySQL | Redis | Kafka | Zookeeper | Docker
```

## Microservices

| Service | Responsibility |
|---|---|
| Auth Service | Customer authentication, JWT-based authorization |
| Account Service | Account creation, balance and account operations |
| Transaction Service | Transaction processing, idempotency and recovery |
| Fraud Service | Rule-based fraud detection and transaction velocity checks |
| Notification Service | Event-driven customer notifications |
| Audit Log Service | Centralized audit event recording |
| Customer Issue Service | Customer issue management and AI-assisted support |
| API Gateway | Centralized routing and request security |

## Technology Stack

**Backend**
- Java 21
- Spring Boot 4
- Spring Security and JWT
- Spring Data JPA
- REST APIs
- Apache Kafka

**Frontend**
- React.js
- JavaScript
- CSS
- Axios

**Infrastructure and Data**
- MySQL 8
- Redis
- Docker and Docker Compose
- Apache Kafka and Zookeeper
- Ollama for local AI inference

## Key Features

- Secure authentication and role-based access
- Banking account management
- Fund transfers and transaction history
- Transaction idempotency and recovery mechanisms
- Rule-based fraud detection
- Asynchronous event processing using Kafka
- Customer notifications
- Audit logging
- AI-assisted customer issue resolution
- API Gateway-based routing

## Project Structure

```text
BankFlow/
├── account-service/
├── api-gateway/
├── audit-log-service/
├── auth-service/
├── customer-issue-service/
├── fraud-service/
├── notification-service/
├── transaction-service/
├── bankflow-frontend/
├── docker-compose.yml
├── docker-compose-mysql.yml
├── docker-compose-kafka.yml
└── pom.xml
```

## Running the Project

### Prerequisites

- Java 21
- Maven
- Node.js and npm
- Docker Desktop
- MySQL-compatible Docker database
- Redis
- Kafka and Zookeeper
- Ollama (for AI assistant functionality)

### Configuration

Configure the required environment variables before starting the services.

Examples of configuration variable names:

- `MYSQL_ROOT_PASSWORD`
- `DB_USERNAME`
- `DB_PASSWORD`
- `JWT_SECRET`
- `INTERNAL_SERVICE_KEY`

Keep actual credentials in your local `.env` file. Never commit secrets to GitHub.

### Docker Deployment

The project includes Dockerfiles for the application services and Docker Compose configurations.

Start the supporting infrastructure and application services using the appropriate Compose configurations.

```bash
docker compose -f docker-compose-mysql.yml up -d
docker compose -f docker-compose-kafka.yml up -d
docker compose up -d --build
```

Ensure Redis is running and reachable by the application containers before starting services that depend on it. Configure Ollama connectivity for the AI assistant.

### Frontend

```bash
cd bankflow-frontend
npm install
npm run dev
```

The frontend development server normally runs at:

`http://localhost:5173`

The API Gateway runs at:

`http://localhost:8090`

## Engineering Highlights

- Microservices-based architecture
- Database separation by business service
- Synchronous REST communication and asynchronous Kafka events
- Redis-backed functionality
- JWT-based security
- Idempotent transaction processing
- Docker-based application packaging

## Future Improvements

- Cloud deployment
- CI/CD automation
- Centralized monitoring and observability
- Distributed tracing
- Further performance and scalability optimization

## Project Status

BankFlow is an actively developed portfolio project focused on backend engineering, distributed systems, secure banking workflows, and cloud deployment.

---

**BankFlow – Digital Banking Platform**

Built to demonstrate practical microservices engineering and modern banking application design.
