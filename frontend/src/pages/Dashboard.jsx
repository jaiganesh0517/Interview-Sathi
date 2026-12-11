import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import api from "../api/axios";
import { useAuth } from "../context/AuthContext";

export default function Dashboard() {
  const { user, logout, refreshUser } = useAuth();
  const navigate = useNavigate();
  const [resumes, setResumes] = useState([]);
  const [error, setError] = useState("");
  const [uploading, setUploading] = useState(false);
  

  const [resumeId, setResumeId] = useState("");
const [jobRole, setJobRole] = useState("");
const [starting, setStarting] = useState(false);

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
  const loadResumes = async () => {
    const res = await api.get("/resumes");
    setResumes(res.data);
  };

  useEffect(() => {
    loadResumes().catch(() => setError("Could not load resumes"));
  }, []);
  useEffect(() => {
  refreshUser().catch(() => {});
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

  const handleLogout = () => {
    logout();
    navigate("/login");
  };

  return (
    <div className="dashboard">
      <h2>Welcome, {user.userName} 👋</h2>
      <p>Interview credits: {user.credits}</p>

      <h3>Your resumes</h3>
      <input type="file" accept="application/pdf" onChange={handleUpload} disabled={uploading} />
      {uploading && <p>Uploading...</p>}
      {error && <p className="error">{error}</p>}
      <ul>
        {resumes.map((r) => (
          <li key={r.id}>{r.fileName} ({r.textLength} characters)</li>
        ))}
      </ul>
      <h3>Start an interview</h3>
<form onSubmit={startInterview} className="auth-form" style={{ margin: 0, boxShadow: "none", padding: 0 }}>
  <select value={resumeId} onChange={(e) => setResumeId(e.target.value)} required>
    <option value="">Choose a resume</option>
    {resumes.map((r) => <option key={r.id} value={r.id}>{r.fileName}</option>)}
  </select>
  <input placeholder="Job role, e.g. Java Backend Intern" value={jobRole}
    onChange={(e) => setJobRole(e.target.value)} maxLength={100} required />
  <button disabled={starting}>{starting ? "Generating questions..." : "Start interview (1 credit)"}</button>
</form>
      <button onClick={handleLogout}>Logout</button>
    </div>
  );
}