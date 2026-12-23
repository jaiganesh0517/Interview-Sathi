import { useEffect, useState } from "react";
import api from "../api/axios";

export default function CreditHistory() {
  const [entries, setEntries] = useState(null);
  const [error, setError] = useState("");

  useEffect(() => {
    api.get("/credits/history")
      .then((res) => setEntries(res.data))
      .catch(() => setError("Could not load credit history"));
  }, []);

  const label = (e) => (e.reason === "PURCHASE" ? "Credits purchased" : `Interview #${e.reference}`);

  if (error) return <p className="error">{error}</p>;
  if (entries === null) return null;

  return (
    <div>
      <h3>Credit history</h3>
      {entries.length === 0 ? (
        <p className="muted">No credit activity yet.</p>
      ) : (
        <ul className="history">
          {entries.map((e) => (
            <li key={e.id}>
              <div>
                {label(e)}<br />
                <small>{new Date(e.createdAt).toLocaleString()}</small>
              </div>
              <strong>{e.delta > 0 ? `+${e.delta}` : e.delta}</strong>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}