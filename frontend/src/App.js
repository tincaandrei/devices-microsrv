import { BrowserRouter as Router, Routes, Route } from "react-router-dom";
import Login from "./login/MainLogin.js";
import LandingPage from "./login/components/LandingPage.js";
import EnergyHistoryPage from "./login/components/EnergyHistoryPage.js";
import AssistancePage from "./login/components/AssistancePage.js";
import SupportPage from "./login/components/SupportPage.js";

function App() {
  return (
    <Router>
      <Routes>
        <Route path="/" element={<Login />} />
        <Route path="/landing" element={<LandingPage />} />
        <Route path="/energy-history" element={<EnergyHistoryPage />} />
        <Route path="/assistance" element={<AssistancePage />} />
        <Route path="/support" element={<SupportPage />} />
      </Routes>
    </Router>
  );
}

export default App;
