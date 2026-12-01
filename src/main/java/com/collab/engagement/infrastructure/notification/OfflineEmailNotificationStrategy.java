package com.collab.engagement.infrastructure.notification;

import com.collab.engagement.domain.NotificationRoutingStrategy;
import com.collab.engagement.domain.UserPresenceState;
import com.collab.workspace.application.WorkspaceQueryPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
public class OfflineEmailNotificationStrategy implements NotificationRoutingStrategy {
    private final JavaMailSender mailSender;
    private final WorkspaceQueryPort workspaceQuery;
    private final String from;

    public OfflineEmailNotificationStrategy(JavaMailSender mailSender,
                                            WorkspaceQueryPort workspaceQuery,
                                            @Value("${engagement.mail.from:noreply@minidiscord.local}") String from) {
        this.mailSender = mailSender;
        this.workspaceQuery = workspaceQuery;
        this.from = from;
    }

    @Override
    public boolean supports(UserPresenceState presenceState, boolean viewingSameChannel) {
        return presenceState.requiresEmailFallback();
    }

    @Override
    public void dispatch(Long targetUserId, Long channelId, String snippet) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(workspaceQuery.getUserContact(targetUserId).email());
        message.setSubject("Bạn được @mention trong kênh #" + channelId);
        message.setText(snippet);
        mailSender.send(message);
    }
}
