import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";

export default function Login() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const [emailId, setEmailId] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError("");
    setLoading(true);
    try {
      await login(emailId, password);
      navigate("/dashboard");
    } catch (err) {
      setError(err.response?.data?.message || "Could not reach the server");
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="landing-page">
      {/* LEFT SIDE - Intro / Branding */}
      <div className="landing-left">
        <div className="landing-content">
          <h1 className="brand-title">Interview Sathi</h1>
          <p className="brand-tagline">Your AI-powered mock interview partner</p>

          <p className="brand-desc">
            Practice real interview questions tailored to your resume and target role.
            Get instant scores, detailed feedback, and track your progress — all in one place.
          </p>

          <ul className="feature-list">
            <li>
              <span className="feature-icon">📄</span>
              Upload your resume & get personalized questions
            </li>
            <li>
              <span className="feature-icon">🎯</span>
              Role-specific interviews (Java, React, DSA & more)
            </li>
            <li>
              <span className="feature-icon">📊</span>
              Instant scoring + detailed feedback after every attempt
            </li>
            <li>
              <span className="feature-icon">📈</span>
              Track your improvement over time
            </li>
          </ul>
        </div>
      </div>

      {/* RIGHT SIDE - Login Form */}
      <div className="landing-right">
        <div className="auth-card">
          <h2>Welcome back 👋</h2>
          <p className="subtitle">Log in to continue your interview practice</p>

          {error && <div className="error-msg">{error}</div>}

          <form onSubmit={handleSubmit}>
            <div className="form-group">
              <label>Email</label>
              <input
                type="email"
                placeholder="you@example.com"
                value={emailId}
                onChange={(e) => setEmailId(e.target.value)}
                required
              />
            </div>

            <div className="form-group">
              <label>Password</label>
              <input
                type="password"
                placeholder="••••••••"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                required
              />
            </div>

            <button className="btn-primary" disabled={loading}>
              {loading ? (
                <>
                  <span className="loading-spinner"></span> Logging in...
                </>
              ) : (
                "Login"
              )}
            </button>
          </form>

          <p style={{ marginTop: "1.25rem", textAlign: "center", fontSize: "0.9rem" }}>
            New here? <Link to="/register" className="link">Create an account</Link>
          </p>
        </div>
      </div>
    </div>
  );
}