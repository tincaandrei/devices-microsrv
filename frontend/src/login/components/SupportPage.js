import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import "../styles/LandingPage.css";
import "../styles/Assistants.css";
import AdminSupportChat from "./AdminSupportChat";
import SupportChatbot from "./SupportChatbot";
import SupportLiveChat from "./SupportLiveChat";

export default function SupportPage() {
  const navigate = useNavigate();
  const token = localStorage.getItem("authToken");
  const [credential, setCredential] = useState(null);

  useEffect(() => {
    if (!token) {
      navigate("/");
    }
  }, [token, navigate]);

  useEffect(() => {
    if (!token) {
      return;
    }
    const loadCredential = async () => {
      try {
        const response = await fetch("http://localhost/auth/me", {
          headers: {
            Authorization: `Bearer ${token}`,
          },
        });
        if (response.status === 401 || response.status === 403) {
          navigate("/");
          return;
        }
        if (!response.ok) {
          return;
        }
        const payload = await response.json();
        setCredential(payload);
      } catch (error) {
        console.error("Failed to load credential info:", error);
      }
    };
    loadCredential();
  }, [token, navigate]);

  const handleLogout = () => {
    localStorage.removeItem("authToken");
    navigate("/");
  };

  const isAdmin = credential?.role === "ADMIN";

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
              <h1 className="landing-title">Support</h1>
              <p className="landing-subtitle">
                Guided help for common questions, device steps, and troubleshooting.
              </p>
            </div>
          </div>
        </header>

        <main className="landing-main single-column">
          <section className="landing-section landing-assistants-section">
            <div className="assistant-grid single-column">
              <SupportChatbot />
            </div>
          </section>
          <section className="landing-section landing-assistants-section">
            <div className="assistant-grid single-column">
              {isAdmin ? <AdminSupportChat /> : <SupportLiveChat />}
            </div>
          </section>
        </main>
      </div>
    </div>
  );
}
