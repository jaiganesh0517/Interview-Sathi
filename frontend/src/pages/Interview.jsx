import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import api from "../api/axios";

export default function Interview() {
  const { id } = useParams();
  const [interview, setInterview] = useState(null);
  const [answers, setAnswers] = useState({});
  const [error, setError] = useState("");
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    api.get(`/interviews/${id}`)
      .then((res) => setInterview(res.data))
      .catch((err) => setError(err.response?.data?.message || "Could not load the interview"));
  }, [id]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError("");
    setSubmitting(true);
    try {
      const payload = interview.questions.map((q) => ({
        questionId: q.id,
        answerText: answers[q.id] || "",
      }));
      const res = await api.post(`/interviews/${id}/submit`, { answers: payload });
      setInterview(res.data);
    } catch (err) {
      setError(err.response?.data?.message || "Could not submit your answers");
    } finally {
      setSubmitting(false);
    }
  };

  if (!interview) {
    return (
      <div className="dashboard wide">
        {error ? <p className="error">{error}</p> : <p>Loading...</p>}
        <Link to="/dashboard">Back to dashboard</Link>
      </div>
    );
  }

  const completed = interview.status === "COMPLETED";

  return (
    <div className="dashboard wide">
      <h2>{interview.jobRole} interview</h2>

      {completed && (
        <div className="summary">
          <h3>Overall score: {interview.totalScore}/100</h3>
          <p>{interview.summary}</p>
        </div>
      )}

      {error && <p className="error">{error}</p>}

      <form onSubmit={handleSubmit} className="qa-list">
        {interview.questions.map((q) => (
          <div key={q.id} className="qa">
            <p><strong>Q{q.orderNo}. {q.text}</strong></p>
            {completed ? (
              <>
                <p className="answer">{q.answerText || "(no answer)"}</p>
                <p><strong>Score: {q.score}/10</strong></p>
                <p>{q.feedback}</p>
              </>
            ) : (
              <textarea
                rows={5}
                maxLength={2000}
                placeholder="Type your answer..."
                value={answers[q.id] || ""}
                onChange={(e) => setAnswers({ ...answers, [q.id]: e.target.value })}
                disabled={submitting}
              />
            )}
          </div>
        ))}

        {!completed && (
          <button disabled={submitting}>
            {submitting ? "Evaluating your answers..." : "Submit answers"}
          </button>
        )}
      </form>

      {submitting && <p>This can take up to 30 seconds. Please don't close the page.</p>}
      <Link to="/dashboard">Back to dashboard</Link>
    </div>
  );
}