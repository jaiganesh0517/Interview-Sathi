import { useEffect, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import api from "../api/axios";
import ProgressChart from "../components/ProgressChart";
import { useAuth } from "../context/AuthContext";
import BuyCredits from "../components/BuyCredits";

export default function Dashboard() {
  const { user, refreshUser } = useAuth();
  const navigate = useNavigate();
  const [resumes, setResumes] = useState([]);
  const [progress, setProgress] = useState(null);
  const [resumeId, setResumeId] = useState("");
  const [jobRole, setJobRole] = useState("");
  const [error, setError] = useState("");
  const [uploading, setUploading] = useState(false);
  const [starting, setStarting] = useState(false);
  const [activeTab, setActiveTab] = useState("start"); // start | progress | credits

  const loadResumes = async () => {
    const res = await api.get("/resumes");
    setResumes(res.data);
  };

  useEffect(() => {
    refreshUser().catch(() => {});
    loadResumes().catch(() => setError("Could not load resumes"));
    api
      .get("/progress")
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
      const res = await api.post("/interviews", {
        resumeId: Number(resumeId),
        jobRole,
      });
      navigate(`/interview/${res.data.id}`);
    } catch (err) {
      setError(err.response?.data?.message || "Could not start the interview");
    } finally {
      setStarting(false);
    }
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
    <>
      {/* Header */}
      <div className="page-header">
        <h1>Welcome back, {user?.userName} 👋</h1>
        <p>Ready for your next mock interview?</p>
      </div>

      {error && <div className="error-msg">{error}</div>}

      {/* Tabs for separation */}
      <div className="tabs">
        <button
          className={`tab ${activeTab === "start" ? "active" : ""}`}
          onClick={() => setActiveTab("start")}
        >
          🚀 Start Interview
        </button>
        <button
          className={`tab ${activeTab === "progress" ? "active" : ""}`}
          onClick={() => setActiveTab("progress")}
        >
          📊 Progress & History
        </button>
        <button
          className={`tab ${activeTab === "credits" ? "active" : ""}`}
          onClick={() => setActiveTab("credits")}
        >
          💳 Buy Credits
        </button>
      </div>

      {/* ==================== TAB: START INTERVIEW ==================== */}
      {activeTab === "start" && (
        <div className="card" style={{ maxWidth: "560px" }}>
          <h3>Start New Interview</h3>

          <div className="upload-zone">
            <p style={{ marginBottom: "0.75rem", fontWeight: 500 }}>
              1. Upload Resume (PDF)
            </p>
            <input
              type="file"
              accept="application/pdf"
              onChange={handleUpload}
              disabled={uploading}
            />
            {uploading && (
              <p className="muted" style={{ marginTop: "0.5rem" }}>
                Uploading...
              </p>
            )}
          </div>

          {resumes.length > 0 && (
            <ul className="resume-list">
              {resumes.map((r) => (
                <li key={r.id}>
                  <span>📄 {r.fileName}</span>
                  <small className="muted">{r.textLength} chars</small>
                </li>
              ))}
            </ul>
          )}

          <form onSubmit={startInterview}>
            <div className="form-group">
              <label>2. Select Resume</label>
              <select
                value={resumeId}
                onChange={(e) => setResumeId(e.target.value)}
                required
              >
                <option value="">Choose a resume</option>
                {resumes.map((r) => (
                  <option key={r.id} value={r.id}>
                    {r.fileName}
                  </option>
                ))}
              </select>
            </div>

            <div className="form-group">
              <label>3. Target Job Role</label>
              <input
                placeholder="e.g. Java Backend Intern, React Developer"
                value={jobRole}
                onChange={(e) => setJobRole(e.target.value)}
                maxLength={100}
                required
              />
            </div>

            <button
              className="btn-primary"
              disabled={starting || resumes.length === 0}
            >
              {starting ? (
                <>
                  <span className="loading-spinner"></span> Generating
                  questions...
                </>
              ) : (
                "Start Interview (1 credit)"
              )}
            </button>
          </form>
        </div>
      )}

      {/* ==================== TAB: PROGRESS & HISTORY ==================== */}
      {activeTab === "progress" && (
        <div className="card">
          <h3>Your Progress</h3>

          {progress ? (
            <>
              <div className="stats-row">
                <div className="stat-box">
                  <span className="value">{progress.completedInterviews}</span>
                  <span className="label">Completed</span>
                </div>
                <div className="stat-box">
                  <span className="value">{progress.averageScore ?? "–"}</span>
                  <span className="label">Average</span>
                </div>
                <div className="stat-box">
                  <span className="value">{progress.bestScore ?? "–"}</span>
                  <span className="label">Best Score</span>
                </div>
              </div>

              <ProgressChart points={trend} />

              <h3 style={{ marginTop: "1.75rem", marginBottom: "1rem" }}>
                Recent Interviews
              </h3>

              {progress.recent.length === 0 ? (
                <div className="empty-state">
                  <div className="icon">📝</div>
                  <p>No interviews yet. Go to “Start Interview” tab!</p>
                </div>
              ) : (
                <ul className="history-list">
                  {progress.recent.map((i) => (
                    <li key={i.id} className="history-item">
                      <div className="info">
                        <strong>{i.jobRole}</strong>
                        <small>
                          {new Date(i.createdAt).toLocaleDateString()}
                        </small>
                      </div>
                      <div
                        style={{
                          display: "flex",
                          alignItems: "center",
                          gap: "0.75rem",
                        }}
                      >
                        {i.status === "COMPLETED" ? (
                          <span className="score-badge">
                            {i.totalScore}/100
                          </span>
                        ) : (
                          <span className="muted">In progress</span>
                        )}
                        <Link to={`/interview/${i.id}`} className="link">
                          {i.status === "COMPLETED" ? "View" : "Continue"}
                        </Link>
                      </div>
                    </li>
                  ))}
                </ul>
              )}
            </>
          ) : (
            <p className="muted">Loading progress...</p>
          )}
        </div>
      )}

      {/* ==================== TAB: BUY CREDITS ==================== */}
      {activeTab === "credits" && (
        <div className="card">
          <BuyCredits onSuccess={refreshUser} />
        </div>
      )}
    </>
  );
}