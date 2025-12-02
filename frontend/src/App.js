import { BrowserRouter as Router, Routes, Route } from "react-router-dom";
import Login from "./login/MainLogin.js";
import LandingPage from "./login/components/LandingPage.js";
import EnergyHistoryPage from "./login/components/EnergyHistoryPage.js";

function App() {
  return (
    <Router>
      <Routes>
        <Route path="/" element={<Login />} />
        <Route path="/landing" element={<LandingPage />} />
        <Route path="/energy-history" element={<EnergyHistoryPage />} />
      </Routes>
    </Router>
  );
}

export default App;
