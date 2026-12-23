export default function ProgressChart({ points }) {
  if (points.length < 2) {
    return <p className="muted">Complete at least 2 interviews to see your trend.</p>;
  }

  const W = 320, H = 140, P = 24;
  const x = (i) => P + (i * (W - 2 * P)) / (points.length - 1);
  const y = (s) => H - P - (s / 100) * (H - 2 * P);
  const line = points.map((p, i) => `${x(i)},${y(p.score)}`).join(" ");

  return (
    <svg
      viewBox={`0 0 ${W} ${H}`}
      role="img"
      aria-label="Score trend across your completed interviews"
      className="chart"
    >
      {[0, 50, 100].map((v) => (
        <g key={v}>
          <line
            x1={P}
            x2={W - P}
            y1={y(v)}
            y2={y(v)}
            stroke="#e2e8f0"
            strokeDasharray="4 4"
          />
          <text x={P - 6} y={y(v) + 4} fontSize="10" textAnchor="end" fill="#64748b">
            {v}
          </text>
        </g>
      ))}
      <polyline points={line} fill="none" stroke="#4f46e5" strokeWidth="2.5" strokeLinecap="round" strokeLinejoin="round" />
      {points.map((p, i) => (
        <circle key={i} cx={x(i)} cy={y(p.score)} r="4.5" fill="#4f46e5">
          <title>{`${p.label}: ${p.score}/100`}</title>
        </circle>
      ))}
    </svg>
  );
}