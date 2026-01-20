import { useEffect, useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import "../styles/EnergyHistoryPage.css";

export default function EnergyHistoryPage() {
  const navigate = useNavigate();
  const [date, setDate] = useState(() => new Date().toISOString().slice(0, 10));
  const [data, setData] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [hasData, setHasData] = useState(false);

  const token = localStorage.getItem("authToken");

  useEffect(() => {
    if (!token) {
      navigate("/");
      return;
    }
    fetchData(date);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [date, token]);

  const fetchData = async (selectedDate) => {
    if (!token) return;
    setLoading(true);
    setError("");
    setHasData(false);
    try {
      const response = await fetch(
        `http://localhost/api/monitoring/my/day?date=${selectedDate}`,
        {
          headers: {
            Authorization: `Bearer ${token}`,
          },
        }
      );
      if (response.status === 401 || response.status === 403) {
        navigate("/");
        return;
      }
      if (!response.ok) {
        throw new Error("Failed to load consumption history");
      }
      const payload = await response.json();
      setData(payload || []);
      setHasData((payload || []).some((row) => (row.consumptionKwh || 0) > 0));
    } catch (err) {
      console.error(err);
      setError("Could not load consumption data. Please try again.");
    } finally {
      setLoading(false);
    }
  };

  const totalDay = useMemo(
    () => data.reduce((sum, row) => sum + (row.consumptionKwh || 0), 0),
    [data]
  );

  const maxValue = useMemo(
    () =>
      data.reduce(
        (max, row) =>
          row.consumptionKwh && row.consumptionKwh > max
            ? row.consumptionKwh
            : max,
        0.1
      ),
    [data]
  );

  const peakHour = useMemo(
    () =>
      data.reduce(
        (peak, row) =>
          row.consumptionKwh > peak.value
            ? { hour: row.hour, value: row.consumptionKwh }
            : peak,
        { hour: 0, value: 0 }
      ),
    [data]
  );

  const totalMeterWidth = useMemo(() => {
    const dynamicTarget = Math.max(maxValue * 6, 1); // avoid a flat meter on small loads
    return Math.min(100, (totalDay / dynamicTarget) * 100);
  }, [totalDay, maxValue]);

  const chartPoints = useMemo(() => {
    const height = 100;
    const width = 100;
    const max = Math.max(maxValue, 0.001);
    return data.map((row) => {
      const x = (row.hour / 23) * width;
      const y = height - (row.consumptionKwh / max) * height;
      return { ...row, x, y };
    });
  }, [data, maxValue]);

  const buildAreaPath = (points) => {
    if (!points.length) return "";
    const height = 100;
    const start = points[0];
    const end = points[points.length - 1];
    const line = points
      .map((p, index) => `${index === 0 ? "M" : "L"} ${p.x} ${p.y}`)
      .join(" ");
    return `${line} L ${end.x} ${height} L ${start.x} ${height} Z`;
  };

  return (
    <div className="history-page">
      <div className="history-header">
        <div>
          <h1>Energy history</h1>
          <p>Select a date to see daily load curve (kWh)</p>
        </div>
        <div className="history-actions">
          <input
            type="date"
            value={date}
            onChange={(event) => setDate(event.target.value)}
          />
          <button type="button" onClick={() => navigate("/landing")}>
            Back to dashboard
          </button>
        </div>
      </div>

      {error && <div className="history-error">{error}</div>}

      <div className="history-summary">
        <div className="history-summary-card">
          <div className="summary-label">Daily total</div>
          <div className="summary-value">{totalDay.toFixed(3)} kWh</div>
          <div className="summary-meter">
            <div
              className="summary-meter-fill"
              style={{ width: `${totalMeterWidth}%` }}
            />
          </div>
          <div className="summary-meta">
            <span>Peak hour | {peakHour.hour}:00</span>
            <span>{peakHour.value.toFixed(3)} kWh</span>
          </div>
        </div>
        <div className="summary-pill">
          <div className="pill-label">Selected date</div>
          <div className="pill-value">{date}</div>
          <div className="pill-sub">Live aggregation from monitoring</div>
        </div>
      </div>

      {loading ? (
        <div className="history-card">Loading chart...</div>
      ) : (
        <div className="history-grid">
          <div className="history-card chart-card">
            <div className="chart-header">
              <div>
                <p className="chart-label">Daily load curve</p>
                <h2>{totalDay.toFixed(3)} kWh</h2>
              </div>
              <div className="chart-peaks">
                <span>Peak | {peakHour.hour}:00</span>
                <strong>{peakHour.value.toFixed(3)} kWh</strong>
              </div>
            </div>
            {hasData ? (
              <div className="chart-wrapper">
                <svg
                  viewBox="0 0 100 110"
                  preserveAspectRatio="none"
                  className="line-chart"
                >
                  <defs>
                    <linearGradient id="energyArea" x1="0" x2="0" y1="0" y2="1">
                      <stop offset="0%" stopColor="#004e92" stopOpacity="0.35" />
                      <stop offset="100%" stopColor="#00c853" stopOpacity="0.08" />
                    </linearGradient>
                    <linearGradient id="energyLine" x1="0" x2="1" y1="0" y2="0">
                      <stop offset="0%" stopColor="#004e92" />
                      <stop offset="100%" stopColor="#00c853" />
                    </linearGradient>
                  </defs>
                  <g transform="translate(0,5)">
                    <path
                      d={buildAreaPath(chartPoints)}
                      fill="url(#energyArea)"
                      stroke="none"
                    />
                    <path
                      d={
                        chartPoints
                          .map((p, index) => `${index === 0 ? "M" : "L"} ${p.x} ${p.y}`)
                          .join(" ") || ""
                      }
                      fill="none"
                      stroke="url(#energyLine)"
                      strokeWidth="1.6"
                    />
                    {chartPoints.map((point) => (
                      <circle
                        key={point.hour}
                        cx={point.x}
                        cy={point.y}
                        r={1.6}
                        fill="#0f62fe"
                        stroke="#fff"
                        strokeWidth="0.6"
                      />
                    ))}
                    {[0, 6, 12, 18, 23].map((tick) => (
                      <text
                        key={tick}
                        x={(tick / 23) * 100}
                        y={104}
                        className="chart-tick"
                      >
                        {tick}:00
                      </text>
                    ))}
                  </g>
                </svg>
              </div>
            ) : (
              <div className="history-card history-empty">
                No consumption recorded for this day. Make sure your device
                simulator is running on the correct device ID, then refresh.
              </div>
            )}
          </div>

          <div className="insight-stack">
            <div className="history-card insight-card">
              <p className="pill-label">Top 3 hours</p>
              <ul className="insight-list">
                {data
                  .slice()
                  .sort((a, b) => b.consumptionKwh - a.consumptionKwh)
                  .slice(0, 3)
                  .map((row) => (
                    <li key={row.hour}>
                      <span>{row.hour}:00</span>
                      <strong>{row.consumptionKwh.toFixed(3)} kWh</strong>
                    </li>
                  ))}
              </ul>
            </div>
            <div className="history-card insight-card">
              <p className="pill-label">Average per hour</p>
              <h3>{(totalDay / (data.length || 1)).toFixed(3)} kWh</h3>
              <p className="pill-sub">
                Calculated over {data.length || 24} hourly slots.
              </p>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
