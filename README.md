# Car Search Agent

A Spring Boot AI agent that searches for rental cars and exposes the capability to other agents over the
[Agent2Agent (A2A) protocol](https://a2a-protocol.org/). Incoming natural-language requests are handled by a
Spring AI `ChatClient` backed by OpenAI `gpt-4o`, which calls a `search_cars` tool that queries the RapidAPI car
search endpoint.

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

## Tests

```bash
./mvnw verify
```

Tests mock OpenAI, Chroma, and RapidAPI, so no API keys or running services are needed. `verify` enforces a 90%
JaCoCo line and instruction coverage gate.
