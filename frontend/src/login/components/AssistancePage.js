import { useEffect } from "react";
import { useNavigate } from "react-router-dom";
import "../styles/LandingPage.css";
import "../styles/Assistants.css";
import WebsocketNotificationPanel from "./WebsocketNotificationPanel";

export default function AssistancePage() {
  const navigate = useNavigate();
  const token = localStorage.getItem("authToken");

  useEffect(() => {
    if (!token) {
      navigate("/");
    }
  }, [token, navigate]);

  const handleLogout = () => {
    localStorage.removeItem("authToken");
    navigate("/");
  };

  return (
    <div className="landing-page">
      <div className="landing-container">
        <nav className="landing-navbar">
          <div className="navbar-brand">
            <span className="brand-dot" />
            <span className="brand-name">Energy Desk</span>
          </div>
          <div className="navbar-links">
            <button
              type="button"
              className="navbar-link"
              onClick={() => navigate("/landing")}
            >
              Dashboard
            </button>
            <button
              type="button"
              className="navbar-link"
              onClick={() => navigate("/energy-history")}
            >
              History
            </button>
            <button
              type="button"
              className="navbar-link"
              onClick={() => navigate("/assistance")}
            >
              Assistance
            </button>
            <button
              type="button"
              className="navbar-link"
              onClick={() => navigate("/support")}
            >
              Support
            </button>
            <button type="button" className="navbar-logout" onClick={handleLogout}>
              Logout
            </button>
          </div>
        </nav>

        <header className="landing-header">
          <div className="landing-header-top">
            <div>
              <h1 className="landing-title">Live alerts</h1>
              <p className="landing-subtitle">
                Real-time overconsumption alerts streamed from the WebSocket service.
              </p>
            </div>
          </div>
        </header>

        <main className="landing-main single-column">
          <section className="landing-section landing-assistants-section">
            <div className="assistant-grid single-column">
              <WebsocketNotificationPanel />
            </div>
          </section>
        </main>
      </div>
    </div>
  );
}
