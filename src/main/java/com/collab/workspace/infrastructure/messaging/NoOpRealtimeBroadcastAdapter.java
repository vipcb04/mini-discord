package com.collab.workspace.infrastructure.messaging;

import com.collab.messaging.application.port.RealtimeBroadcastPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnMissingBean(RealtimeBroadcastPort.class)
public class NoOpRealtimeBroadcastAdapter implements RealtimeBroadcastPort {
    private static final Logger LOGGER = LoggerFactory.getLogger(NoOpRealtimeBroadcastAdapter.class);

    @Override
    public void broadcastToChannel(Long channelId, RealtimePacket packet) {
        LOGGER.info("Realtime broadcast adapter is unavailable; skipped {} for channel {}",
                packet.eventType(), channelId);
    }
}
