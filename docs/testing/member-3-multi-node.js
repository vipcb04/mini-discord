import { check } from "k6";
import ws from "k6/ws";

export const options = {
  scenarios: {
    multi_node_websocket: {
      executor: "constant-vus",
      vus: 40,
      duration: "60s",
    },
  },
};

const endpoint = __ENV.WS_URL || "ws://localhost:8080/ws";
const token = __ENV.TOKEN;
const channelId = __ENV.CHANNEL_ID;

export default function () {
  if (!token || !channelId) {
    throw new Error("Set TOKEN and CHANNEL_ID before running the WebSocket check.");
  }

  let connected = false;
  const response = ws.connect(`${endpoint}?token=${encodeURIComponent(token)}`, {}, (socket) => {
    socket.on("open", () => {
      socket.send("CONNECT\naccept-version:1.2\nheart-beat:10000,10000\n\n\u0000");
    });
    socket.on("message", (data) => {
      if (String(data).startsWith("CONNECTED")) {
        connected = true;
        socket.send(`SUBSCRIBE\nid:load-${__VU}\ndestination:/topic/channel.${channelId}\nack:auto\n\n\u0000`);
      }
    });
    socket.setTimeout(() => {
      check(connected, { "STOMP connection established": (value) => value });
      socket.close();
    }, 5000);
  });
  check(response, { "websocket upgrade succeeded": (result) => result && result.status === 101 });
}
