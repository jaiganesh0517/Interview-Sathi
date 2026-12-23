import { Link, useNavigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";

export default function Navbar() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  const handleLogout = () => {
    logout();
    navigate("/login");
  };

  if (!user) return null;

  return (
    <nav className="navbar">
      <Link to="/dashboard" className="navbar-brand">
        🎯 Interview Sathi
      </Link>

      <div className="navbar-right">
        <span className="credits-badge">{user.credits} credits</span>
        <span style={{ fontSize: "0.9rem", color: "var(--text-muted)" }}>
          Hi, {user.userName}
        </span>
        <button className="btn-ghost" onClick={handleLogout}>
          Logout
        </button>
      </div>
    </nav>
  );
}