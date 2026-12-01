package com.collab.messaging.infrastructure;

import com.collab.messaging.application.port.RealtimeBroadcastPort;
import com.collab.messaging.infrastructure.redis.RedisPubSubMessageListener;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.DefaultMessage;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class RedisPubSubMessageListenerTest {

    @Test
    void forwardsRedisPubSubPacketToLocalStompChannelTopic() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        SimpMessagingTemplate template = mock(SimpMessagingTemplate.class);
        RedisPubSubMessageListener listener = new RedisPubSubMessageListener(mapper, template);

        RealtimeBroadcastPort.RealtimePacket packet = new RealtimeBroadcastPort.RealtimePacket(
                "MESSAGE_CREATED",
                555L,
                Map.of("id", "999", "rawContent", "Hello across nodes")
        );
        byte[] body = mapper.writeValueAsString(packet).getBytes(StandardCharsets.UTF_8);

        listener.onMessage(new DefaultMessage("collab:ws:broadcast".getBytes(), body), null);

        verify(template).convertAndSend(eq("/topic/channel.555"), eq(packet));
    }
}
