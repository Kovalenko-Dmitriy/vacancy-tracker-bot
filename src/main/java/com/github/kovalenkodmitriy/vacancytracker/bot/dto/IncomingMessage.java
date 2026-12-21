package com.github.kovalenkodmitriy.vacancytracker.bot.dto;

import java.util.Arrays;

public record IncomingMessage(
        long userId,
        long chatId,
        String rawText,
        String command,
        String[] args,
        boolean callback
) {
    public String arg(int index) {
        return (args != null && index < args.length) ? args[index] : null;
    }

    public String argsAsText() {
        if (args == null || args.length == 0) return "";
        return String.join(" ", args);
    }

    public static IncomingMessage of(long userId, long chatId, String rawText, boolean callback) {
        String stripped = rawText == null ? "" : rawText.stripLeading();
        String[] parts = stripped.isEmpty() ? new String[0] : stripped.split("\\s+");
        String command = parts.length > 0 && parts[0].startsWith("/")
                ? parts[0].toLowerCase()
                : null;
        String[] args = parts.length > 1
                ? Arrays.copyOfRange(parts, 1, parts.length)
                : new String[0];
        return new IncomingMessage(userId, chatId, stripped, command, args, callback);
    }
}