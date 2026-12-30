# Car Search Agent

A Spring Boot AI agent that searches for rental cars and exposes the capability to other agents over the
[Agent2Agent (A2A) protocol](https://a2a-protocol.org/) and to MCP clients over the
[Model Context Protocol](https://modelcontextprotocol.io/) (Streamable HTTP). Incoming natural-language A2A
requests are handled by a Spring AI `ChatClient` backed by OpenAI `gpt-4o`, which calls a `search_cars` tool that
queries the RapidAPI car search endpoint; the same `search_cars` tool is also exposed directly over MCP.

## Agent card

| Field | Value |
|---|---|
| Name | Car Search Agent |
| Skill | `search_cars` – rental car search by pick-up/drop-off location, date, and time |
| Protocol version | 0.3.0 |
| Transport | JSON-RPC |
| Streaming / push notifications | Not supported |

## Tool: `search_cars`

Calls `GET https://priceline-com2.p.rapidapi.com/cars/search` with headers `X-RapidAPI-Key` and `X-RapidAPI-Host: priceline-com2.p.rapidapi.com` and the following required string query parameters:

| Parameter | Required | Format / Description |
|---|---|---|
| `pickUpLocation` | Yes | Pick-up location (city, airport code, or location id) |
| `pickUpDate` | Yes | `YYYY-MM-DD` |
| `pickUpTime` | Yes | `HH:MM` |
| `dropOffLocation` | Yes | Drop-off location (city, airport code, or location id) |
| `dropOffDate` | Yes | `YYYY-MM-DD` |
| `dropOffTime` | Yes | `HH:MM` |

## Configuration

| Environment variable | Purpose |
|---|---|
| `OPENAI_API_KEY` | OpenAI chat and embedding models |
| `RAPIDAPI_API_KEY` | RapidAPI key sent in the `X-RapidAPI-Key` header |
| `RAPIDAPI_HOST` | Optional override for the `X-RapidAPI-Host` header (defaults to `priceline-com2.p.rapidapi.com`) |
| `RAPIDAPI_CARS_BASE_URL` | Optional override for the car search URL (defaults to `https://priceline-com2.p.rapidapi.com/cars/search`) |

## Run

```bash
export OPENAI_API_KEY=your_openai_key
export RAPIDAPI_API_KEY=your_rapidapi_key

# optional: start Chroma
docker run -d -p 127.0.0.1:8000:8000 chromadb/chroma

./mvnw spring-boot:run
```

The agent listens on `http://localhost:8085/car-search-agent/a2a/`.

Check the agent card:

```bash
curl http://localhost:8085/car-search-agent/a2a/.well-known/agent-card.json
```

## MCP server

The same `search_cars` tool is exposed over MCP using the Streamable HTTP transport:

| Field | Value |
|---|---|
| Endpoint | `http://localhost:8085/car-search-agent/a2a/mcp` |
| Server name | `car-search-agent` |
| Tools | `search_cars` |

Point any MCP client that supports Streamable HTTP at the endpoint above (the MCP endpoint shares the app's
servlet context path `/car-search-agent/a2a/`). To use the legacy SSE transport instead, set
`spring.ai.mcp.server.protocol: sse`, which serves `/sse` and `/mcp/message` under the same context path.

## Tests

```bash
./mvnw verify
```

Tests mock OpenAI, Chroma, and RapidAPI, so no API keys or running services are needed. `verify` enforces a 90%
JaCoCo line and instruction coverage gate.

Live LLM response evaluation tests (`CarSearchLlmEvaluatorTest`, using Spring AI `RelevancyEvaluator` and
`FactCheckingEvaluator`) run against a local Ollama model managed by Testcontainers (`OllamaContainer`), so they do not
consume OpenAI tokens. They require Docker and are skipped automatically when Docker is unavailable:

```bash
./mvnw test -Dtest=CarSearchLlmEvaluatorTest

# Optional: override the Ollama model (default: llama3.2)
OLLAMA_MODEL=qwen2.5:7b ./mvnw test -Dtest=CarSearchLlmEvaluatorTest
```
