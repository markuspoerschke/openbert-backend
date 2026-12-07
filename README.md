# Openbert – Backend

[![Build](https://github.com/markuspoerschke/openbert-backend/actions/workflows/test.yml/badge.svg)](https://github.com/markuspoerschke/openbert-backend/actions/workflows/test.yml)

Openbert collects data from German council information systems (*Ratsinformationssysteme*, RIS) through OParl. Citizens, council members, and political parties can access that data through an application programming interface (API) and Model Context Protocol (MCP) tools. See the [OParl 1.1 specification](docs/oparl/OParl-1.1.md).

Openbert is my personal project. I develop the product idea and write the code.

The long-term goal is to connect information from different municipalities. The project plans to add data such as geographic information. This data would help people follow developments outside their own city. For example, the data would help construction businesses see what several councils plan.

## Current status

MCP is the main way to use Openbert. The MCP tools list councils and search their data. You can use these tools with clients such as Claude and LM Studio.

The frontend is in development. Public hosting depends on authentication. Openbert has no hosted demo yet.

The `access` and `download` endpoints stream the original file content.

Openbert supports part of the OParl specification. Work remains on data refresh, deletion, and some relationships.

## System overview

```mermaid
flowchart TD
    Clients[MCP clients]
    CIS[Council Information System]

    subgraph Openbert[Openbert]
        Frontend[Frontend — in development]
        Backend[Backend]
        DB[(PostgreSQL)]
        Proxy[OParl Proxy]

        Frontend -->|API| Backend
        Backend --> DB
        Backend -->|OParl API| Proxy
    end

    Clients -->|MCP| Backend
    Backend -->|OParl API| CIS
    Proxy -->|HTML crawler / other API| CIS
```

## Implementation

**Kotlin · Spring Boot 4 · Spring MVC · Spring Data JPA · PostgreSQL · Flyway · Spring AI MCP · Testcontainers**

```mermaid
flowchart LR
    Source[OParl source] --> Crawler
    Crawler --> Raw[(Raw tables)]
    Raw --> Enrichment
    Enrichment --> Resolver
    Resolver --> Resolved[(Resolved tables)]
    Resolved --> API[API / MCP]
```

Raw records can contain incomplete relationships from the source.

Openbert uses deterministic rules to enrich location data. It trims fields and standardizes street abbreviations. It corrects address and room values in the wrong fields.

Openbert stores corrections as separate overrides. The source fields keep their original values. The resolver applies the overrides and builds the relationships for the API.

The project follows domain-driven design and hexagonal architecture. The `parldata` context contains three layers.

- The `domain` layer contains the model.
- The `application` layer resolves data and processes searches.
- The `adapter` layer contains the code for HTTP, MCP, the crawler, and persistence.

Entities use JPA annotations. Repository ports extend Spring Data interfaces. Architecture tests enforce the rules for the layers.

The crawler sends HTTP requests before it processes data in a transaction. Each resolver job uses a separate transaction.

## Documentation

- The contribution guide explains how to run, test, build, and deploy the project. It also explains how to contribute. [CONTRIBUTING.md](CONTRIBUTING.md)
- The instructions for AI coding agents include project standards. [AGENTS.md](AGENTS.md)
- The glossary defines domain terms in German and English. [docs/GLOSSARY.md](docs/GLOSSARY.md)
- The crawler guide describes the rules for list representations and embedded objects. [docs/crawling.md](docs/crawling.md)
- The OParl directory contains the OParl 1.1 specification and project notes on mandatory resources and URL structure. [docs/oparl/](docs/oparl/)
