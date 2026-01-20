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

export default function AdminSupportChat() {
  const token = localStorage.getItem("authToken");
  const socketRef = useRef(null);
  const chatWindowRef = useRef(null);
  const [messages, setMessages] = useState([]);
  const [activeUsers, setActiveUsers] = useState([]);
  const [selectedUserId, setSelectedUserId] = useState("");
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
          if (payload.type === "ACTIVE_USERS") {
            const users = payload.users || [];
            setActiveUsers(users);
            setSelectedUserId((previous) =>
              previous || (users.length > 0 ? users[0].userId : "")
            );
            return;
          }
          if (payload.type === "USER_JOINED") {
            setActiveUsers((previous) => {
              if (previous.some((user) => user.userId === payload.fromUserId)) {
                return previous;
              }
              return [
                ...previous,
                { userId: payload.fromUserId, username: payload.fromUsername },
              ];
            });
            setSelectedUserId((previous) => previous || payload.fromUserId || "");
            return;
          }
          if (payload.type === "USER_LEFT") {
            setActiveUsers((previous) =>
              previous.filter((user) => user.userId !== payload.fromUserId)
            );
            setSelectedUserId((previous) =>
              previous === payload.fromUserId ? "" : previous
            );
            return;
          }
          if (payload.type === "CHAT_MESSAGE") {
            const fromRole = String(payload.fromRole || "");
            const isAdmin = fromRole.toUpperCase().includes("ADMIN");
            const messageUserId = isAdmin ? payload.toUserId : payload.fromUserId;
            setMessages((previous) => [
              ...previous,
              {
                userId: messageUserId,
                from: isAdmin ? "user" : "bot",
                text: payload.text,
                at: payload.sentAt || new Date().toISOString(),
                label: isAdmin ? "You" : payload.fromUsername || "User",
              },
            ]);
          }
        } catch (error) {
          console.error("Failed to parse admin support chat message:", error);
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
  }, [messages, selectedUserId]);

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

  const filteredMessages = useMemo(() => {
    if (!selectedUserId) {
      return [];
    }
    return messages.filter((message) => message.userId === selectedUserId);
  }, [messages, selectedUserId]);

  const sendMessage = (event) => {
    event.preventDefault();
    if (!input.trim() || !socketRef.current || !selectedUserId || status !== "connected") {
      return;
    }
    socketRef.current.send(
      JSON.stringify({ text: input.trim(), toUserId: selectedUserId })
    );
    setInput("");
  };

  return (
    <div className="assistant-card chatbot-card">
      <div className="assistant-card__header">
        <div>
          <p className="assistant-card__eyebrow">Admin console</p>
          <h3>Support inbox</h3>
          <p className="assistant-card__subtitle">
            Reply to active users through the WebSocket support channel.
          </p>
        </div>
        <span className={`status-pill status-pill--${status}`}>{statusLabel}</span>
      </div>

      <div className="support-chat-toolbar">
        <div className="support-chat-select">
          <label htmlFor="support-user-select">Active user</label>
          <select
            id="support-user-select"
            value={selectedUserId}
            onChange={(event) => setSelectedUserId(event.target.value)}
          >
            <option value="">Select a user</option>
            {activeUsers.map((user) => (
              <option key={user.userId} value={user.userId}>
                {user.username || user.userId}
              </option>
            ))}
          </select>
        </div>
        <div className="support-chat-count">
          {activeUsers.length} active {activeUsers.length === 1 ? "user" : "users"}
        </div>
      </div>

      <div className="chat-window" ref={chatWindowRef}>
        {!selectedUserId ? (
          <p className="notifications-empty">
            Select a user to view their conversation.
          </p>
        ) : filteredMessages.length === 0 ? (
          <p className="notifications-empty">
            No messages yet from this user.
          </p>
        ) : (
          filteredMessages.map((message, index) => (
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
          placeholder="Reply to the selected user..."
          value={input}
          onChange={(event) => setInput(event.target.value)}
          disabled={status !== "connected" || !selectedUserId}
        />
        <button
          type="submit"
          className="assistant-card__action"
          disabled={status !== "connected" || !selectedUserId}
        >
          Send
        </button>
      </form>
    </div>
  );
}
