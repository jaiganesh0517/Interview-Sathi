import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";

export default function Register() {
  const { register } = useAuth();
  const navigate = useNavigate();
  const [userName, setUserName] = useState("");
  const [emailId, setEmailId] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError("");
    setLoading(true);
    try {
      await register(userName, emailId, password);
      navigate("/dashboard");
    } catch (err) {
      setError(err.response?.data?.message || "Could not reach the server");
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="landing-page">
      {/* LEFT SIDE - Intro */}
      <div className="landing-left">
        <div className="landing-content">
          <h1 className="brand-title">Interview Sathi</h1>
          <p className="brand-tagline">Your AI-powered mock interview partner</p>

          <p className="brand-desc">
            Join thousands of students preparing smarter. Upload your resume,
            practice role-specific interviews, and get instant AI feedback to improve faster.
          </p>

          <ul className="feature-list">
            <li>
              <span className="feature-icon">🚀</span>
              Start practicing in under 2 minutes
            </li>
            <li>
              <span className="feature-icon">🎯</span>
              Questions tailored to your resume & target role
            </li>
            <li>
              <span className="feature-icon">💡</span>
              Clear scores + actionable feedback every time
            </li>
            <li>
              <span className="feature-icon">📈</span>
              Track progress and see real improvement
            </li>
          </ul>
        </div>
      </div>

      {/* RIGHT SIDE - Register Form */}
      <div className="landing-right">
        <div className="auth-card">
          <h2>Create your account</h2>
          <p className="subtitle">Start your interview practice journey</p>

          {error && <div className="error-msg">{error}</div>}

          <form onSubmit={handleSubmit}>
            <div className="form-group">
              <label>Full Name</label>
              <input
                placeholder="Your name"
                value={userName}
                onChange={(e) => setUserName(e.target.value)}
                required
              />
            </div>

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
                placeholder="Min 8 characters"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                minLength={8}
                required
              />
            </div>

            <button className="btn-primary" disabled={loading}>
              {loading ? (
                <>
                  <span className="loading-spinner"></span> Creating account...
                </>
              ) : (
                "Create Account"
              )}
            </button>
          </form>

          <p style={{ marginTop: "1.25rem", textAlign: "center", fontSize: "0.9rem" }}>
            Already have an account? <Link to="/login" className="link">Login</Link>
          </p>
        </div>
      </div>
    </div>
  );
}