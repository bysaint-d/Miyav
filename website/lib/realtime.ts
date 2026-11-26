import type { PublicConfig } from "@/lib/catalog";

/** Joins one postgres_changes channel. Returns a closer. If the socket fails, the caller keeps polling. */
export function watchTable(
  config: PublicConfig,
  accessToken: string,
  table: string,
  filter: string,
  onChange: () => void,
): () => void {
  const url = `${config.url.replace(/^http/, "ws")}/realtime/v1/websocket?apikey=${encodeURIComponent(config.key)}&vsn=1.0.0`;
  const socket = new WebSocket(url);
  const topic = `realtime:web-${crypto.randomUUID()}`;
  socket.onopen = () => {
    socket.send(JSON.stringify({
      topic,
      event: "phx_join",
      ref: "1",
      join_ref: "1",
      payload: {
        access_token: accessToken,
        config: {
          broadcast: { ack: false, self: false },
          presence: { key: "" },
          postgres_changes: [{
            event: "*",
            schema: "public",
            table,
            ...(filter ? { filter } : {}),
          }],
          private: false,
        },
      },
    }));
  };
  socket.onmessage = (event) => {
    try {
      const message = JSON.parse(String(event.data)) as { event?: string };
      if (message.event === "postgres_changes") onChange();
    } catch {
      // Ignore malformed frames.
    }
  };
  const beat = window.setInterval(() => {
    if (socket.readyState === WebSocket.OPEN) {
      socket.send(JSON.stringify({ topic: "phoenix", event: "heartbeat", payload: {}, ref: String(Date.now()) }));
    }
  }, 25000);
  return () => {
    window.clearInterval(beat);
    socket.close();
  };
}
