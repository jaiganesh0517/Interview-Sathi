import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import api from "../api/axios";

export default function Interview() {
  const { id } = useParams();
  const [interview, setInterview] = useState(null);
  const [answers, setAnswers] = useState({});
  const [currentIdx, setCurrentIdx] = useState(0);
  const [error, setError] = useState("");
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    api
      .get(`/interviews/${id}`)
      .then((res) => {
        setInterview(res.data);
        // Pre-fill answers if already submitted
        if (res.data.status === "COMPLETED") {
          const prefilled = {};
          res.data.questions.forEach((q) => {
            prefilled[q.id] = q.answerText || "";
          });
          setAnswers(prefilled);
        }
      })
      .catch((err) =>
        setError(err.response?.data?.message || "Could not load the interview")
      );
  }, [id]);

  const handleSubmit = async () => {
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
      <div className="card" style={{ textAlign: "center", padding: "3rem" }}>
        {error ? (
          <div className="error-msg">{error}</div>
        ) : (
          <p className="muted">Loading interview...</p>
        )}
        <Link to="/dashboard" className="link" style={{ marginTop: "1rem", display: "inline-block" }}>
          ← Back to dashboard
        </Link>
      </div>
    );
  }

  const completed = interview.status === "COMPLETED";
  const questions = interview.questions || [];
  const currentQ = questions[currentIdx];
  const progressPercent = ((currentIdx + 1) / questions.length) * 100;

  // ========== COMPLETED VIEW ==========
  if (completed) {
    return (
      <>
        <div className="score-hero">
          <p style={{ opacity: 0.9, fontSize: "0.95rem" }}>{interview.jobRole}</p>
          <div className="big-score">{interview.totalScore}</div>
          <p style={{ fontSize: "1.1rem", opacity: 0.95 }}>out of 100</p>
          <p className="summary-text" style={{ marginTop: "1rem" }}>
            {interview.summary}
          </p>
        </div>

        <h2 style={{ marginBottom: "1rem" }}>Detailed Feedback</h2>

        {questions.map((q) => (
          <div key={q.id} className="feedback-card">
            <div className="q-title">
              Q{q.orderNo}. {q.text}
            </div>
            <div className="your-answer">{q.answerText || "(no answer)"}</div>
            <div style={{ display: "flex", alignItems: "center", gap: "0.75rem", marginTop: "0.5rem" }}>
              <span className="score-pill">{q.score}/10</span>
              <span style={{ fontSize: "0.9rem" }}>{q.feedback}</span>
            </div>
          </div>
        ))}

        <div style={{ marginTop: "1.5rem" }}>
          <Link to="/dashboard" className="btn-primary" style={{ display: "inline-block", width: "auto", padding: "0.7rem 1.5rem" }}>
            ← Back to Dashboard
          </Link>
        </div>
      </>
    );
  }

  // ========== ACTIVE INTERVIEW (Step by step) ==========
  return (
    <>
      <div className="interview-header">
        <h1>{interview.jobRole}</h1>
        <p className="muted">
          Question {currentIdx + 1} of {questions.length}
        </p>
        <div className="progress-bar-wrapper">
          <div className="progress-bar" style={{ width: `${progressPercent}%` }} />
        </div>
      </div>

      {error && <div className="error-msg">{error}</div>}

      <div className="question-card">
        <div className="question-number">Question {currentQ.orderNo}</div>
        <div className="question-text">{currentQ.text}</div>

        <textarea
          className="answer-area"
          rows={6}
          maxLength={2000}
          placeholder="Type your answer here... Be specific and structured."
          value={answers[currentQ.id] || ""}
          onChange={(e) =>
            setAnswers({ ...answers, [currentQ.id]: e.target.value })
          }
          disabled={submitting}
        />
        <div className="char-count">
          {(answers[currentQ.id] || "").length} / 2000
        </div>
      </div>

      <div className="interview-actions">
        <button
          className="btn-ghost"
          onClick={() => setCurrentIdx((i) => Math.max(0, i - 1))}
          disabled={currentIdx === 0 || submitting}
        >
          ← Previous
        </button>

        {currentIdx < questions.length - 1 ? (
          <button
            className="btn-primary"
            style={{ width: "auto", padding: "0.7rem 1.5rem" }}
            onClick={() => setCurrentIdx((i) => i + 1)}
            disabled={submitting}
          >
            Next Question →
          </button>
        ) : (
          <button
            className="btn-primary"
            style={{ width: "auto", padding: "0.7rem 1.5rem" }}
            onClick={handleSubmit}
            disabled={submitting}
          >
            {submitting ? (
              <>
                <span className="loading-spinner"></span> Evaluating...
              </>
            ) : (
              "Submit All Answers"
            )}
          </button>
        )}
      </div>

      {submitting && (
        <p className="muted" style={{ textAlign: "center", marginTop: "1rem" }}>
          This can take up to 30 seconds. Please don’t close the page.
        </p>
      )}

      <div style={{ marginTop: "2rem" }}>
        <Link to="/dashboard" className="link">
          ← Back to dashboard
        </Link>
      </div>
    </>
  );
}