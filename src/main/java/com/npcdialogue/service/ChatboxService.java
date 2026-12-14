package com.npcdialogue.service;

import com.npcdialogue.DialogueConfig;
import com.npcdialogue.model.Dialogue;
import com.npcdialogue.util.DialogueUtils;
import com.npcdialogue.util.NameHighlighter.Segment;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.client.chat.ChatMessageBuilder;
import net.runelite.client.chat.ChatMessageManager;
import net.runelite.client.chat.QueuedMessage;

import java.awt.Color;
import javax.inject.Inject;

@Slf4j
public class ChatboxService {
    @Inject private DialogueConfig config;
    @Inject private ChatMessageManager chatMessageManager;
    @Inject private HighlightService highlightService;

    /**
     * Adds NPC/Player dialogue to chatbox
     */
    public void addDialogMessage(Dialogue dialogue) {
        final ChatMessageBuilder chatMessage = new ChatMessageBuilder()
                .append(config.nameColor(), DialogueUtils.trimName(dialogue.getName()))
                .append(config.nameColor(), ": ");

        for (Segment segment : highlightService.segments(dialogue.getText())) {
            Color colour = segment.getCategory() == null ? null : highlightService.colourFor(segment.getCategory());
            chatMessage.append(colour == null ? config.contentColor() : colour, segment.getText());
        }

        chatMessageManager.queue(QueuedMessage.builder()
                .type(ChatMessageType.CONSOLE)
                .runeLiteFormattedMessage(chatMessage.build())
                .build());

        log.debug("Chatbox dialogue built and queued: {}", dialogue);
    }
}
