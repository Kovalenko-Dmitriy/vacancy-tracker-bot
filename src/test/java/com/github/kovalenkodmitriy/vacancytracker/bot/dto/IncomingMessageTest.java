package com.github.kovalenkodmitriy.vacancytracker.bot.dto;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class IncomingMessageTest {

    @Test
    void parsesCommandWithoutArgs() {
        IncomingMessage msg = IncomingMessage.of(1, 2, "/start", false);
        assertThat(msg.command()).isEqualTo("/start");
        assertThat(msg.args()).isEmpty();
    }

    @Test
    void parsesCommandWithArgs() {
        IncomingMessage msg = IncomingMessage.of(1, 2, "/notify 15 40", false);
        assertThat(msg.command()).isEqualTo("/notify");
        assertThat(msg.args()).containsExactly("15", "40");
    }

    @Test
    void parsesPlainTextAsKeyword() {
        IncomingMessage msg = IncomingMessage.of(1, 2, "Java", false);
        assertThat(msg.command()).isNull();
        assertThat(msg.rawText()).isEqualTo("Java");
    }

    @Test
    void parsesCallbackDataAsCommand() {
        IncomingMessage msg = IncomingMessage.of(1, 2, "/kw_set Java", true);
        assertThat(msg.command()).isEqualTo("/kw_set");
        assertThat(msg.args()).containsExactly("Java");
        assertThat(msg.callback()).isTrue();
    }
}