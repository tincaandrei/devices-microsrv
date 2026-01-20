import { useEffect, useMemo, useState } from "react";

const buildWebsocketUrl = () => {
  const explicit = process.env.REACT_APP_WEBSOCKET_URL;
  if (explicit) {
    return explicit;
  }
  const protocol = window.location.protocol === "https:" ? "wss" : "ws";
  const host = process.env.REACT_APP_WEBSOCKET_HOST || window.location.hostname || "localhost";
  const port = process.env.REACT_APP_WEBSOCKET_PORT
    ? `:${process.env.REACT_APP_WEBSOCKET_PORT}`
    : "";
  return `${protocol}://${host}${port}/ws/notifications`;
};

const maxItems = 10;

export default function WebsocketNotificationPanel() {
  const [status, setStatus] = useState("connecting");
  const [notifications, setNotifications] = useState([]);

  useEffect(() => {
    let socket;
    let retryTimer;
    let isActive = true;

    const connect = () => {
      const url = buildWebsocketUrl();
      socket = new WebSocket(url);
      setStatus("connecting");

      socket.onopen = () => {
        if (!isActive) return;
        setStatus("connected");
      };

      socket.onmessage = (event) => {
        if (!isActive) return;
        try {
          const payload = JSON.parse(event.data);
          if (!payload.deviceId) {
            return;
          }
          setNotifications((previous) => {
            const next = [
              {
                ...payload,
                receivedAt: payload.timestamp || new Date().toISOString(),
                severity:
                  payload.measuredValue && payload.threshold && payload.measuredValue > payload.threshold
                    ? "critical"
                    : "warning",
              },
              ...previous,
            ];
            return next.slice(0, maxItems);
          });
        } catch (error) {
          console.error("Failed to parse notification message:", error);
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
      if (socket && (socket.readyState === WebSocket.OPEN || socket.readyState === WebSocket.CONNECTING)) {
        socket.close();
      }
    };
  }, []);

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

  return (
    <div className="assistant-card">
      <div className="assistant-card__header">
        <div>
          <p className="assistant-card__eyebrow">Live channel</p>
          <h3>Overconsumption notifications</h3>
          <p className="assistant-card__subtitle">
            Streamed from the WebSocket microservice. Leave this tab open to see spikes in near real time.
          </p>
        </div>
        <span className={`status-pill status-pill--${status}`}>{statusLabel}</span>
      </div>

      <div className="notifications-list">
        {notifications.length === 0 ? (
          <p className="notifications-empty">
            No alerts yet. Trigger a test from the backend at <code>/api/notifications/test</code> or wait for an
            overconsumption event.
          </p>
        ) : (
          notifications.map((item, index) => (
            <div key={`${item.deviceId}-${index}`} className={`notification-item notification-${item.severity}`}>
              <div className="notification-header">
                <span className="notification-device">{item.deviceName || "Device"}</span>
                <span className="notification-time">
                  {new Date(item.receivedAt || item.timestamp || Date.now()).toLocaleTimeString()}
                </span>
              </div>
              <p className="notification-message">
                {item.message || "Overconsumption detected."}
              </p>
              <div className="notification-meta">
                <span>
                  Measured: <strong>{item.measuredValue ?? "?"} kWh</strong>
                </span>
                <span>
                  Threshold: <strong>{item.threshold ?? "?"} kWh</strong>
                </span>
              </div>
            </div>
          ))
        )}
      </div>
      <div className="assistant-card__footer">
        <div>
          <p className="assistant-card__footer-title">Channel</p>
          <p className="assistant-card__footer-subtitle">/ws/notifications</p>
        </div>
        <button
          type="button"
          className="assistant-card__action"
          onClick={() => setNotifications([])}
        >
          Clear feed
        </button>
      </div>
    </div>
  );
}
