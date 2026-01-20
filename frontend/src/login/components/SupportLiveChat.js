import { useEffect, useMemo, useRef, useState } from "react";

const buildSupportWebsocketUrl = (token) => {
  const explicit = process.env.REACT_APP_SUPPORT_WEBSOCKET_URL;
  if (explicit) {
    return explicit;
  }
  const protocol = window.location.protocol === "https:" ? "wss" : "ws";
  const host = process.env.REACT_APP_WEBSOCKET_HOST || window.location.hostname || "localhost";
  const port = process.env.REACT_APP_WEBSOCKET_PORT
    ? `:${process.env.REACT_APP_WEBSOCKET_PORT}`
    : "";
  const safeToken = token ? encodeURIComponent(token) : "";
  return `${protocol}://${host}${port}/ws/support?token=${safeToken}`;
};

export default function SupportLiveChat() {
  const token = localStorage.getItem("authToken");
  const socketRef = useRef(null);
  const chatWindowRef = useRef(null);
  const [messages, setMessages] = useState([]);
  const [status, setStatus] = useState("connecting");
  const [input, setInput] = useState("");

  useEffect(() => {
    if (!token) {
      return;
    }
    let retryTimer;
    let isActive = true;

    const connect = () => {
      const url = buildSupportWebsocketUrl(token);
      const socket = new WebSocket(url);
      socketRef.current = socket;
      setStatus("connecting");

      socket.onopen = () => {
        if (!isActive) return;
        setStatus("connected");
      };

      socket.onmessage = (event) => {
        if (!isActive) return;
        try {
          const payload = JSON.parse(event.data);
          if (payload.type === "CHAT_MESSAGE") {
            const fromRole = String(payload.fromRole || "");
            const isAdmin = fromRole.toUpperCase().includes("ADMIN");
            setMessages((previous) => [
              ...previous,
              {
                from: isAdmin ? "bot" : "user",
                text: payload.text,
                at: payload.sentAt || new Date().toISOString(),
                label: isAdmin ? "Support" : "You",
              },
            ]);
          } else if (payload.type === "ERROR") {
            setMessages((previous) => [
              ...previous,
              {
                from: "bot",
                text: payload.text || "An error occurred.",
                at: payload.sentAt || new Date().toISOString(),
                label: "System",
              },
            ]);
          }
        } catch (error) {
          console.error("Failed to parse support chat message:", error);
        }
      };

      socket.onerror = () => {
        if (!isActive) return;
        setStatus("error");
      };

      socket.onclose = () => {
        if (!isActive) return;
        setStatus("disconnected");
        retryTimer = setTimeout(() => connect(), 4000);
      };
    };

    connect();

    return () => {
      isActive = false;
      if (retryTimer) {
        clearTimeout(retryTimer);
      }
      if (socketRef.current) {
        socketRef.current.close();
      }
    };
  }, [token]);

  useEffect(() => {
    const chatWindow = chatWindowRef.current;
    if (!chatWindow) {
      return;
    }
    requestAnimationFrame(() => {
      chatWindow.scrollTo({
        top: chatWindow.scrollHeight,
        behavior: "smooth",
      });
    });
  }, [messages]);

  const statusLabel = useMemo(() => {
    switch (status) {
      case "connected":
        return "Live";
      case "connecting":
        return "Connecting";
      case "error":
        return "Error";
      default:
        return "Reconnecting";
    }
  }, [status]);

  const sendMessage = (event) => {
    event.preventDefault();
    if (!input.trim() || !socketRef.current || status !== "connected") {
      return;
    }
    socketRef.current.send(JSON.stringify({ text: input.trim() }));
    setInput("");
  };

  return (
    <div className="assistant-card chatbot-card">
      <div className="assistant-card__header">
        <div>
          <p className="assistant-card__eyebrow">Live support</p>
          <h3>Chat with an admin</h3>
          <p className="assistant-card__subtitle">
            Send a question and a support admin will reply in real time.
          </p>
        </div>
        <span className={`status-pill status-pill--${status}`}>{statusLabel}</span>
      </div>

      <div className="chat-window" ref={chatWindowRef}>
        {messages.length === 0 ? (
          <p className="notifications-empty">
            No messages yet. Send a question to start the conversation.
          </p>
        ) : (
          messages.map((message, index) => (
            <div
              key={`${message.from}-${index}`}
              className={`chat-message chat-message--${message.from}`}
            >
              <div className="chat-message__text">{message.text}</div>
              <div className="chat-message__meta">
                {message.label} | {new Date(message.at).toLocaleTimeString()}
              </div>
            </div>
          ))
        )}
      </div>

      <form className="chat-input" onSubmit={sendMessage}>
        <input
          type="text"
          placeholder="Type a support request..."
          value={input}
          onChange={(event) => setInput(event.target.value)}
          disabled={status !== "connected"}
        />
        <button type="submit" className="assistant-card__action" disabled={status !== "connected"}>
          Send
        </button>
      </form>
    </div>
  );
}
