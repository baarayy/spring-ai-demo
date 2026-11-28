# Spring AI Demo (Anthropic Claude)

A small Spring Boot app that shows the four core features of [Spring AI](https://docs.spring.io/spring-ai/reference/) using Anthropic's Claude:

| # | Feature | Endpoint | What you'll see |
|---|---------|----------|-----------------|
| 1 | Simple chat | `GET /chat` | Claude's answer as plain text |
| 2 | Streaming | `GET /chat/stream` | The answer arriving token by token (Server-Sent Events) |
| 3 | Tool calling | `GET /chat/tools` | Claude calling your Java methods to get real data |
| 4 | Structured output | `GET /movies` | The answer parsed into a Java record and returned as JSON |

**Stack:** Java 21+, Spring Boot 4.2.0, Spring AI 2.1.0, Maven (wrapper included, so you don't need Maven installed).

---

## 1. Prerequisites

- **JDK 21 or newer.** Check with `java -version`.
- **An Anthropic API key.** Create one at <https://console.anthropic.com/settings/keys>. API calls are billed to your Anthropic account, but this demo uses very few tokens.

## 2. Set your API key

The app reads the key from the `ANTHROPIC_API_KEY` environment variable. It is never stored in the code.

```bash
# macOS / Linux
export ANTHROPIC_API_KEY=sk-ant-...

# Windows (PowerShell)
$env:ANTHROPIC_API_KEY="sk-ant-..."
```

## 3. Run the app

```bash
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
```

The first run downloads Maven and the dependencies, which takes a minute. The app is ready when you see `Started SpringAiDemoApplication` in the log. It listens on <http://localhost:8080>.

To build a jar and run it instead:

```bash
./mvnw package
java -jar target/spring-ai-demo-0.0.1-SNAPSHOT.jar
```

## 4. Try it

Every endpoint has a default prompt, so you can just open the URL in a browser. To ask your own question, pass `message` (or `director`), and let curl URL-encode it with `-G --data-urlencode`.

### 1. Simple chat

```bash
curl http://localhost:8080/chat
curl -G http://localhost:8080/chat --data-urlencode "message=Explain dependency injection in two sentences"
```

### 2. Streaming

`-N` turns off curl's buffering so you can watch the tokens arrive:

```bash
curl -N http://localhost:8080/chat/stream
curl -N -G http://localhost:8080/chat/stream --data-urlencode "message=Write a short poem about coffee"
```

Each chunk arrives as a `data:` line, which is the Server-Sent Events format.

### 3. Tool calling

```bash
curl http://localhost:8080/chat/tools
curl -G http://localhost:8080/chat/tools --data-urlencode "message=What is 123456.78 plus 987654.32, and what time is it in Paris?"
```

Claude can't know the current time by itself. Here it calls `DemoTools.currentTime(...)`, gets the result, and writes its answer from it.

### 4. Structured output

```bash
curl http://localhost:8080/movies
curl -G http://localhost:8080/movies --data-urlencode "director=Greta Gerwig"
```

Example response:

```json
{
  "director": "Christopher Nolan",
  "movies": [
    { "title": "Inception", "year": 2010, "oneLineSummary": "A thief steals secrets by entering people's dreams." },
    ...
  ]
}
```

---

## 5. How it works

```
src/main/java/com/example/demo/
├── SpringAiDemoApplication.java   # Standard Spring Boot entry point
├── ChatController.java            # The 4 endpoints
└── DemoTools.java                 # Java methods Claude can call
src/main/resources/application.properties   # API key, model, max tokens
```

### Dependency

Everything comes from one starter. Its version is managed by the Spring AI BOM in `pom.xml`:

```xml
<dependency>
    <groupId>org.springframework.ai</groupId>
    <artifactId>spring-ai-starter-model-anthropic</artifactId>
</dependency>
```

### `ChatClient`, the main API

Spring AI auto-configures a `ChatClient.Builder` that is already connected to Claude. You inject it and build a client:

```java
public ChatController(ChatClient.Builder builder) {
    this.chatClient = builder
            .defaultSystem("You are a friendly, concise assistant.")  // system prompt for every request
            .build();
}
```

Each feature is the same fluent call with a different ending:

```java
chatClient.prompt().user(message).call().content();              // 1. full text
chatClient.prompt().user(message).stream().content();            // 2. Flux<String> of tokens
chatClient.prompt().user(message).tools(new DemoTools())
          .call().content();                                     // 3. with tools
chatClient.prompt().user("...").call().entity(MovieList.class);  // 4. mapped to a record
```

### Tool calling

Annotate a method with `@Tool`. Spring AI sends the method's name, description and parameter schema to Claude. When Claude asks to use the tool, Spring AI runs the method and sends the result back to Claude. This loop is automatic.

```java
@Tool(description = "Get the current date and time in a given IANA time zone, e.g. Asia/Tokyo")
public String currentTime(@ToolParam(description = "IANA time zone id") String timeZone) { ... }
```

Write clear descriptions: they are the only information the model has for deciding when to call the tool.

### Structured output

`.entity(MovieList.class)` turns the record into a JSON schema, adds format instructions to the prompt, and parses Claude's reply into the record. Spring MVC then serializes the record to JSON.

### Configuration

`src/main/resources/application.properties`:

| Property | Value | Meaning |
|----------|-------|---------|
| `spring.ai.anthropic.api-key` | `${ANTHROPIC_API_KEY}` | Taken from the environment |
| `spring.ai.anthropic.chat.options.model` | `claude-sonnet-5-5` | Claude model to use |
| `spring.ai.anthropic.chat.options.max-tokens` | `1024` | Maximum length of a reply |

Other Claude models you can use: `claude-opus-5-5` (most capable), `claude-haiku-5-5` (fastest and cheapest). You can also override any property for a single run without editing the file:

```bash
./mvnw spring-boot:run -Dspring-boot.run.arguments=--spring.ai.anthropic.chat.options.model=claude-haiku-5-5
```

---

## 6. Tests

```bash
./mvnw test
```

The tests check that the Spring context starts and that the tools work. They use a dummy key, so they don't need an API key and make no paid calls.

## 7. Troubleshooting

| Symptom | Fix |
|---------|-----|
| Every request returns `500`, and the log shows `401 ... authentication_error` | `ANTHROPIC_API_KEY` isn't set in the terminal that started the app, or the key is wrong. Run the `export` from step 2 and restart. Check it with `echo $ANTHROPIC_API_KEY`. |
| `404` / `not_found_error` mentioning the model | The model name is wrong or your account can't use it. Change `chat.options.model`. |
| `Port 8080 already in use` | Run with `-Dspring-boot.run.arguments=--server.port=8081`. |
| The stream arrives all at once | Pass `-N` to curl. Browsers show SSE progressively too. |
| `release version 21 not supported` | Your JDK is older than 21. Upgrade it. |

## 8. Next steps

Things to try once you're comfortable:

- **Chat memory:** keep a conversation going with `MessageChatMemoryAdvisor`.
- **RAG:** answer questions from your own documents with a `VectorStore` and `QuestionAnswerAdvisor`.
- **Switch providers:** replace the starter with `spring-ai-starter-model-openai` or `-ollama`. The `ChatClient` code stays the same.

Reference docs: <https://docs.spring.io/spring-ai/reference/>
