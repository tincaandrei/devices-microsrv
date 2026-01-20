import { useEffect, useRef, useState } from "react";

export const chatbotRules = [
  {
    id: "greeting",
    title: "Greeting",
    prompt: "Hi, what can you help me with?",
    keywords: ["hello", "hi", "hey"],
    response: "Hi there! How can I help with your energy dashboard today?",
  },
  {
    id: "login",
    title: "Login issues",
    prompt: "I cannot sign in. What should I do?",
    keywords: ["login", "sign in", "auth", "token"],
    response: "If you are logged out, head to the main page and use your credentials. Tokens expire after 60 minutes.",
  },
  {
    id: "add-device",
    title: "Add a device",
    prompt: "How do I add a new device?",
    keywords: ["add device", "register device", "new device"],
    response: "To add a device, open 'My devices' and submit name, max consumption, and power. Admins can then assign it.",
  },
  {
    id: "assign-device",
    title: "Assign a device",
    prompt: "How do I assign a device to myself?",
    keywords: ["assign", "link device", "attach"],
    response: "From 'Available devices' pick a device and click 'Assign to me'. It will show up under your devices instantly.",
  },
  {
    id: "unassign-device",
    title: "Unassign/remove device",
    prompt: "How do I remove a device from my account?",
    keywords: ["unassign", "remove device", "detach"],
    response: "Use the 'Unassign' button next to the device. Admins can fully remove it if needed.",
  },
  {
    id: "consumption-threshold",
    title: "Overconsumption alerts",
    prompt: "How do overconsumption alerts work?",
    keywords: ["overconsumption", "threshold", "limit", "alert"],
    response: "Overconsumption alerts are pushed via the WebSocket feed. Keep the dashboard open to receive them live.",
  },
  {
    id: "history",
    title: "View history",
    prompt: "Where can I see my energy history?",
    keywords: ["history", "daily", "chart", "energy history"],
    response: "Navigate to Energy history to see hourly kWh aggregation for the selected date.",
  },
  {
    id: "connectivity",
    title: "Device offline",
    prompt: "Why is my device showing as offline?",
    keywords: ["offline", "disconnected", "no data"],
    response: "If a device is offline, check its simulator or gateway connection. Data pauses until the link is restored.",
  },
  {
    id: "billing",
    title: "Billing estimate",
    prompt: "How is my bill estimated?",
    keywords: ["bill", "invoice", "cost"],
    response: "Costs are estimated by multiplying kWh by your tariff. Export the history if you need to share with billing.",
  },
  {
    id: "human-handoff",
    title: "Talk to an operator",
    prompt: "Can I talk to a support agent?",
    keywords: ["contact", "agent", "support", "help"],
    response: "I can answer basics. For anything complex, drop your issue and an operator will follow up via email.",
  },
];

const friendlyHeader = "Support assistant";

export default function SupportChatbot() {
  const chatWindowRef = useRef(null);
  const [messages, setMessages] = useState([
    {
      from: "bot",
      text: "Hi! Pick one of the guided questions below and I will answer it.",
      at: Date.now(),
    },
  ]);

  useEffect(() => {
    const chatWindow = chatWindowRef.current;
    if (!chatWindow) {
      return;
    }
    requestAnimationFrame(() => {
      chatWindow.scrollTo({
        top: chatWindow.scrollHeight,
        behavior: "auto",
      });
    });
  }, [messages]);

  const handleQuickPrompt = (rule) => {
    setMessages((previous) => [...previous, { from: "user", text: rule.prompt, at: Date.now() }]);
    const reply = rule.response;
    setTimeout(() => {
      setMessages((previous) => [...previous, { from: "bot", text: reply, at: Date.now() }]);
    }, 120);
  };

  return (
    <div className="assistant-card chatbot-card">
      <div className="assistant-card__header">
        <div>
          <p className="assistant-card__eyebrow">Guided help</p>
          <h3>{friendlyHeader}</h3>
          <p className="assistant-card__subtitle">
            Tap a question button to see the guided answer.
          </p>
        </div>
      </div>

      <div className="chat-window" ref={chatWindowRef}>
        {messages.map((message, index) => (
          <div
            key={`${message.from}-${index}`}
            className={`chat-message chat-message--${message.from}`}
          >
            <div className="chat-message__text">{message.text}</div>
            <div className="chat-message__meta">
              {message.from === "bot" ? "Assistant" : "You"} |{" "}
              {new Date(message.at).toLocaleTimeString()}
            </div>
          </div>
        ))}
      </div>

      <div className="chat-quick-actions">
        {chatbotRules.map((rule) => (
          <button
            key={rule.id}
            type="button"
            className="assistant-card__action ghost"
            onClick={() => handleQuickPrompt(rule)}
          >
            {rule.prompt}
          </button>
        ))}
      </div>
    </div>
  );
}
