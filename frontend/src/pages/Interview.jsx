import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import api from "../api/axios";

export default function Interview() {
  const { id } = useParams();
  const [interview, setInterview] = useState(null);
  const [error, setError] = useState("");

  useEffect(() => {
    api.get(`/interviews/${id}`)
      .then((res) => setInterview(res.data))
      .catch((err) => setError(err.response?.data?.message || "Could not load the interview"));
  }, [id]);

  if (error) return <div className="dashboard"><p className="error">{error}</p><Link to="/dashboard">Back</Link></div>;
  if (!interview) return <div className="dashboard"><p>Loading...</p></div>;

  return (
    <div className="dashboard">
      <h2>{interview.jobRole} interview</h2>
      <ol>
        {interview.questions.map((q) => <li key={q.id}>{q.text}</li>)}
      </ol>
      <Link to="/dashboard">Back to dashboard</Link>
    </div>
  );
}