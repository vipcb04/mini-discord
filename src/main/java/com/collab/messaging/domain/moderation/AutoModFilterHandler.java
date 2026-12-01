package com.collab.messaging.domain.moderation;

import com.collab.messaging.domain.ModerationHandler;

import java.util.List;
import java.util.Locale;

/**
 * Pattern: CHAIN OF RESPONSIBILITY | Role: Concrete Handler (4)
 * AutoMod filter blocking banned words / malicious spam links.
 */
public final class AutoModFilterHandler extends ModerationHandler {

    private final List<String> bannedWords;

    public AutoModFilterHandler(List<String> bannedWords) {
        this.bannedWords = bannedWords == null
                ? List.of()
                : bannedWords.stream()
                .filter(w -> w != null && !w.isBlank())
                .map(w -> w.trim().toLowerCase(Locale.ROOT))
                .toList();
    }

    @Override
    protected ModerationResult check(MessageContext context) {
        String content = context.rawContent();
        if (content == null || content.isBlank()) {
            return ModerationResult.reject("EMPTY_MESSAGE", "Nội dung tin nhắn không được để trống.");
        }
        String normalized = content.toLowerCase(Locale.ROOT);
        for (String banned : bannedWords) {
            if (normalized.contains(banned)) {
                return ModerationResult.reject(
                        "AUTOMOD_BLOCKED",
                        "Tin nhắn bị AutoMod chặn vì chứa từ cấm: \"" + banned + "\"."
                );
            }
        }
        return ModerationResult.ok();
    }
}
