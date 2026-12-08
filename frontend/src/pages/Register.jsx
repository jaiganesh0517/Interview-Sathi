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
    <form onSubmit={handleSubmit} className="auth-form">
      <h2>Create account</h2>
      {error && <p className="error">{error}</p>}
      <input placeholder="Name" value={userName}
        onChange={(e) => setUserName(e.target.value)} required />
      <input type="email" placeholder="Email" value={emailId}
        onChange={(e) => setEmailId(e.target.value)} required />
      <input type="password" placeholder="Password (min 8 characters)" value={password}
        onChange={(e) => setPassword(e.target.value)} minLength={8} required />
      <button disabled={loading}>{loading ? "Creating..." : "Register"}</button>
      <p>Already registered? <Link to="/login">Login</Link></p>
    </form>
  );
}