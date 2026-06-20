import React, { useState, useEffect } from 'react';

export default function RoundTwo({ status, activeEvaluationId, onRunRoundTwo, isRunning, onSelectCandidate }) {
  const [candidates, setCandidates] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const isR1Completed = status === 'ROUND_TWO';
  const isR2Completed = status === 'COMPLETED';

  useEffect(() => {
    if (!isR2Completed || !activeEvaluationId) {
      setCandidates([]);
      return;
    }

    const loadFinalResults = async () => {
      setLoading(true);
      setError('');
      try {
        const response = await fetch(`/api/v1/evaluations/${activeEvaluationId}/result`);
        const json = await response.json();
        if (!response.ok || !json.success) throw new Error(json.message || 'Failed to fetch final results.');
        setCandidates(json.data.topCandidates || []);
      } catch (err) {
        setError(err.message || 'Error loading leaderboard data.');
      } finally {
        setLoading(false);
      }
    };

    loadFinalResults();
  }, [isR2Completed, activeEvaluationId]);

  const getMeterColor = (val) => {
    if (val >= 85) return 'var(--color-success)';
    if (val >= 70) return 'var(--color-primary)';
    if (val >= 50) return 'var(--color-warning)';
    return 'var(--color-danger)';
  };

  return (
    <section className="dashboard-panel" id="panel-round2">
      <div className="panel-header">
        <div className="panel-title">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="var(--color-warning)" strokeWidth="2.5">
            <circle cx="12" cy="8" r="7"/><polyline points="8.21 13.89 7 23 12 20 17 23 15.79 13.88"/>
          </svg>
          <h2>3. Round Two: Final Shortlist</h2>
        </div>
        <span className={`panel-title-badge ${isR2Completed ? 'status-badge-completed' : 'status-badge-pending'}`}>
          {isR2Completed ? 'Shortlist Computed' : (isR1Completed ? 'Awaiting Final Match' : 'Pending')}
        </span>
      </div>

      {isR1Completed && (
        <div className="podium-container">
          <div style={{ textSelf: 'center', padding: '48px', color: 'var(--text-muted)', border: '1px dashed var(--border-color)', borderRadius: '12px', backgroundColor: 'var(--bg-sidebar)', textAlign: 'center' }}>
            <svg width="32" height="32" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" style={{ marginBottom: '12px', color: 'var(--color-warning)' }}>
              <circle cx="12" cy="8" r="7"/><polyline points="8.21 13.89 7 23 12 20 17 23 15.79 13.88"/>
            </svg>
            <h4 style={{ fontFamily: 'Plus Jakarta Sans, sans-serif', fontSize: '15px', marginBottom: '4px', fontWeight: '700' }}>
              Group Winners Qualified!
            </h4>
            <p style={{ fontSize: '12.5px' }}>Click "Evaluate Final Leaderboard" to run Round Two and rank the winners.</p>
          </div>
        </div>
      )}

      {isR2Completed && (
        <div className="podium-container">
          {loading && (
            <div style={{ textAlign: 'center', padding: '24px', color: 'var(--text-muted)' }}>
              Loading final rankings...
            </div>
          )}
          {error && (
            <div style={{ textAlign: 'center', padding: '24px', color: 'var(--color-danger)' }}>
              Error: {error}
            </div>
          )}
          {!loading && !error && candidates.length === 0 && (
            <div style={{ textAlign: 'center', padding: '24px', color: 'var(--text-muted)' }}>
              No candidates finished successfully in the final round.
            </div>
          )}
          {!loading && !error && candidates.length > 0 && (
            <div className="podium-grid">
              {[...candidates].sort((a, b) => a.rank - b.rank).map((c, index) => {
                let rankClass = 'rank-other';
                if (c.rank === 1) rankClass = 'rank-1';
                else if (c.rank === 2) rankClass = 'rank-2';

                const detailedScores = c.detailedScores || {};
                const criteriaList = [
                  { label: 'University & Dept', val: detailedScores.universityAndDepartment ?? 0 },
                  { label: 'Internships', val: detailedScores.internships ?? 0 },
                  { label: 'Projects', val: detailedScores.projects ?? 0 },
                  { label: 'AI/ML Competency', val: detailedScores.aiCompetency ?? 0 },
                  { label: 'Languages', val: detailedScores.foreignLanguages ?? 0 }
                ];

                const defaultName = c.candidateName || c.pdfFileName.replace(/\.pdf$/i, '').replace(/_/g, ' ');

                return (
                  <div 
                    className={`podium-card ${rankClass}`} 
                    key={c.candidateId}
                    onClick={() => onSelectCandidate(c.candidateId, null)}
                  >
                    <div className="rank-ribbon">RANK {c.rank}</div>
                    <div className="podium-card-top">
                      <div className="podium-card-title">
                        <h3>{defaultName}</h3>
                        <span>{c.pdfFileName}</span>
                      </div>
                      <div className="podium-score">{c.averageScore.toFixed(1)}</div>
                    </div>
                    <div className="podium-short-evaluation" title={c.shortEvaluation}>
                      "{c.shortEvaluation || 'No evaluation comment provided.'}"
                    </div>
                    
                    <div className="criteria-breakdown">
                      {criteriaList.map((crit, idx) => {
                        const color = getMeterColor(crit.val);
                        return (
                          <div className="criteria-row" key={idx}>
                            <div className="criteria-info">
                              <span className="criteria-label">{crit.label}</span>
                              <span className="criteria-value" style={{ color }}>{crit.val}</span>
                            </div>
                            <div className="criteria-meter-track">
                              <div className="criteria-meter-fill" style={{ width: `${crit.val}%`, backgroundColor: color }} />
                            </div>
                          </div>
                        );
                      })}
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </div>
      )}

      {isR1Completed && (
        <div className="panel-actions">
          <div style={{ flexGrow: 1 }} />
          <button 
            className="action-btn" 
            onClick={onRunRoundTwo} 
            disabled={isRunning}
            style={{ 
              background: 'linear-gradient(135deg, var(--color-warning), #d97706)', 
              boxShadow: '0 4px 12px rgba(245, 158, 11, 0.2)' 
            }}
          >
            {isRunning ? (
              <>
                <svg className="spinner" viewBox="0 0 50 50">
                  <circle class="path" cx="25" cy="25" r="20" fill="none" strokeWidth="5"></circle>
                </svg>
                <span>Evaluating final shortlist...</span>
              </>
            ) : (
              <>
                <span>Evaluate Final Leaderboard</span>
                <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" strokeLinecap="round" strokeLinejoin="round">
                  <polygon points="5 3 19 12 5 21 5 3"></polygon>
                </svg>
              </>
            )}
          </button>
        </div>
      )}
    </section>
  );
}
