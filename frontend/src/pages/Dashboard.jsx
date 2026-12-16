import { useEffect, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import api from "../api/axios";
import ProgressChart from "../components/ProgressChart";
import { useAuth } from "../context/AuthContext";
import BuyCredits from "../components/BuyCredits";

export default function Dashboard() {
  const { user, logout, refreshUser } = useAuth();
  const navigate = useNavigate();
  const [resumes, setResumes] = useState([]);
  const [progress, setProgress] = useState(null);
  const [resumeId, setResumeId] = useState("");
  const [jobRole, setJobRole] = useState("");
  const [error, setError] = useState("");
  const [uploading, setUploading] = useState(false);
  const [starting, setStarting] = useState(false);

  const loadResumes = async () => {
    const res = await api.get("/resumes");
    setResumes(res.data);
  };

  useEffect(() => {
    refreshUser().catch(() => {});
    loadResumes().catch(() => setError("Could not load resumes"));
    api.get("/progress")
      .then((res) => setProgress(res.data))
      .catch(() => setError("Could not load your progress"));
  }, [refreshUser]);

  const handleUpload = async (e) => {
    const file = e.target.files[0];
    if (!file) return;
    setError("");
    setUploading(true);
    try {
      const form = new FormData();
      form.append("file", file);
      await api.post("/resumes", form);
      await loadResumes();
    } catch (err) {
      setError(err.response?.data?.message || "Upload failed");
    } finally {
      setUploading(false);
      e.target.value = "";
    }
  };

  const startInterview = async (e) => {
    e.preventDefault();
    setError("");
    setStarting(true);
    try {
      const res = await api.post("/interviews", { resumeId: Number(resumeId), jobRole });
      navigate(`/interview/${res.data.id}`);
    } catch (err) {
      setError(err.response?.data?.message || "Could not start the interview");
    } finally {
      setStarting(false);
    }
  };

  const handleLogout = () => {
    logout();
    navigate("/login");
  };

  const trend = progress
    ? progress.recent
        .filter((i) => i.status === "COMPLETED")
        .reverse()
        .map((i) => ({
          label: `${i.jobRole}, ${new Date(i.createdAt).toLocaleDateString()}`,
          score: i.totalScore,
        }))
    : [];

  return (
    <div className="dashboard wide">
      <h2>Welcome, {user.userName} 👋</h2>
      <p>Interview credits: {user.credits}</p>
      <BuyCredits onSuccess={refreshUser} />
      {error && <p className="error">{error}</p>}

      <h3>Your progress</h3>
      {progress && (
        <>
          <div className="stats">
            <div className="stat"><span>{progress.completedInterviews}</span>Completed</div>
            <div className="stat"><span>{progress.averageScore ?? "–"}</span>Average</div>
            <div className="stat"><span>{progress.bestScore ?? "–"}</span>Best</div>
          </div>
          <ProgressChart points={trend} />

          <h3>History</h3>
          {progress.recent.length === 0 ? (
            <p className="muted">No interviews yet. Upload a resume and start your first one.</p>
          ) : (
            <ul className="history">
              {progress.recent.map((i) => (
                <li key={i.id}>
                  <div>
                    <strong>{i.jobRole}</strong><br />
                    <small>{new Date(i.createdAt).toLocaleDateString()}</small>
                  </div>
                  <div>{i.status === "COMPLETED" ? `${i.totalScore}/100` : "In progress"}</div>
                  <Link to={`/interview/${i.id}`}>
                    {i.status === "COMPLETED" ? "View" : "Continue"}
                  </Link>
                </li>
              ))}
            </ul>
          )}
        </>
      )}

      <h3>Your resumes</h3>
      <input type="file" accept="application/pdf" onChange={handleUpload} disabled={uploading} />
      {uploading && <p>Uploading...</p>}
      <ul>
        {resumes.map((r) => (
          <li key={r.id}>{r.fileName} ({r.textLength} characters)</li>
        ))}
      </ul>

      <h3>Start an interview</h3>
      <form onSubmit={startInterview} className="auth-form"
            style={{ margin: 0, boxShadow: "none", padding: 0 }}>
        <select value={resumeId} onChange={(e) => setResumeId(e.target.value)} required>
          <option value="">Choose a resume</option>
          {resumes.map((r) => <option key={r.id} value={r.id}>{r.fileName}</option>)}
        </select>
        <input placeholder="Job role, e.g. Java Backend Intern" value={jobRole}
               onChange={(e) => setJobRole(e.target.value)} maxLength={100} required />
        <button disabled={starting}>
          {starting ? "Generating questions..." : "Start interview (1 credit)"}
        </button>
      </form>

      <button onClick={handleLogout}>Logout</button>
    </div>
  );
}