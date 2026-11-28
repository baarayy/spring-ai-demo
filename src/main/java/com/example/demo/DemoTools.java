package com.example.demo;

import java.time.ZoneId;
import java.time.ZonedDateTime;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

/** Plain Java methods Claude can decide to call. The descriptions are what the model reads. */
public class DemoTools {

    @Tool(description = "Get the current date and time in a given IANA time zone, e.g. Asia/Tokyo")
    public String currentTime(@ToolParam(description = "IANA time zone id, e.g. Europe/Paris") String timeZone) {
        return ZonedDateTime.now(ZoneId.of(timeZone)).toString();
    }

    @Tool(description = "Add two numbers exactly")
    public double add(double a, double b) {
        return a + b;
    }
}
