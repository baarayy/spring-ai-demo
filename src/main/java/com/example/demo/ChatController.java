package com.example.demo;

import java.util.List;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import reactor.core.publisher.Flux;

@RestController
public class ChatController {

    private final ChatClient chatClient;

    // Spring AI auto-configures a ChatClient.Builder wired to Claude from application.properties.
    public ChatController(ChatClient.Builder builder) {
        this.chatClient = builder
                .defaultSystem("You are a friendly, concise assistant.")
                .build();
    }

    /** 1. Simple chat: send a message, get the whole answer back as text. */
    @GetMapping("/chat")
    public String chat(@RequestParam(defaultValue = "Tell me a fun fact about Java.") String message) {
        return chatClient.prompt().user(message).call().content();
    }

    /** 2. Streaming: tokens are pushed to the client as Server-Sent Events while Claude writes. */
    @GetMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> stream(@RequestParam(defaultValue = "Write a haiku about Spring.") String message) {
        return chatClient.prompt().user(message).stream().content();
    }

    /** 3. Tool calling: Claude may call the @Tool methods in DemoTools to answer. */
    @GetMapping("/chat/tools")
    public String tools(@RequestParam(defaultValue = "What time is it in Tokyo right now?") String message) {
        return chatClient.prompt().user(message).tools(new DemoTools()).call().content();
    }

    /** 4. Structured output: the reply is parsed straight into a Java record (returned as JSON). */
    @GetMapping("/movies")
    public MovieList movies(@RequestParam(defaultValue = "Christopher Nolan") String director) {
        return chatClient.prompt()
                .user("List 3 well-known movies directed by " + director + ".")
                .call()
                .entity(MovieList.class);
    }

    public record Movie(String title, int year, String oneLineSummary) {}

    public record MovieList(String director, List<Movie> movies) {}
}
