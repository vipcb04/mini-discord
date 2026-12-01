package com.collab.engagement.infrastructure.notification;

import com.collab.engagement.domain.NotificationRoutingStrategy;
import com.collab.engagement.domain.PresenceStatus;
import com.collab.engagement.domain.UserPresenceState;
import com.collab.workspace.application.port.UserContactQueryPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
public class OfflineEmailStrategy implements NotificationRoutingStrategy {
    private final UserContactQueryPort userContacts;
    private final JavaMailSender mailSender;
    private final String from;

    public OfflineEmailStrategy(
            UserContactQueryPort userContacts,
            JavaMailSender mailSender,
            @Value("${engagement.mail.from:noreply@minidiscord.local}") String from
    ) {
        this.userContacts = userContacts;
        this.mailSender = mailSender;
        this.from = from;
    }

    @Override
    public boolean supports(UserPresenceState state, boolean viewingSameChannel) {
        return state == PresenceStatus.OFFLINE;
    }

    @Override
    public void dispatch(Long targetUserId, Long channelId, String snippet) {
        String email = userContacts.findContact(targetUserId)
                .map(UserContactQueryPort.UserContact::email)
                .orElseThrow(() -> new IllegalStateException("Mention recipient does not exist: " + targetUserId));
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(email);
        message.setSubject("Bạn được nhắc đến trong Mini Discord");
        message.setText("Bạn có một lượt @mention trong kênh #" + channelId + ":\n\n" + snippet);
        mailSender.send(message);
    }
}
