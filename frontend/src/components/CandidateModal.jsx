import React, { useState, useEffect } from 'react';

export default function CandidateModal({ isOpen, onClose, candidateId, groupMemberObj, activeEvaluationId }) {
  const [candidate, setCandidate] = useState(null);
  const [evalData, setEvalData] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    if (!isOpen || !candidateId) return;

    const fetchDetails = async () => {
      setLoading(true);
      setError('');
      setCandidate(null);
      setEvalData(groupMemberObj || null);

      try {
        // 1. Fetch Candidate Base Details (PDF filename and Raw Text)
        const cRes = await fetch(`/api/v1/candidates/${candidateId}`);
        const cJson = await cRes.res ? await cRes.json() : await cRes.json();
        if (!cRes.ok || !cJson.success) throw new Error(cJson.message || 'Failed to fetch candidate details.');
        setCandidate(cJson.data);

        // 2. Fetch evaluation details if not passed as prop
        let matchedEval = groupMemberObj;
        if (!matchedEval && activeEvaluationId) {
          const configRes = await fetch(`/api/v1/evaluations/${activeEvaluationId}`);
          const configJson = await configRes.json();
          if (configJson.success && configJson.data) {
            configJson.data.groups.forEach(g => {
              g.members.forEach(m => {
                if (m.candidateId == candidateId && m.averageScore !== null) {
                  matchedEval = m;
                }
              });
            });
          }
        }
        setEvalData(matchedEval || null);
      } catch (err) {
        setError(err.message || 'Error loading candidate details.');
      } finally {
        setLoading(false);
      }
    };

    fetchDetails();
  }, [isOpen, candidateId, groupMemberObj, activeEvaluationId]);

  if (!isOpen) return null;

  const displayName = candidate 
    ? (candidate.fullName || candidate.pdfFileName.replace(/\.pdf$/i, '').replace(/_/g, ' '))
    : 'Loading...';

  const defaultFile = candidate ? candidate.pdfFileName : `ID #${candidateId}`;
  
  const scoreDisplay = evalData && evalData.averageScore !== null 
    ? evalData.averageScore.toFixed(1) 
    : '–';

  const shortEvalText = evalData 
    ? (evalData.shortEvaluation || 'No detailed evaluation remarks.')
    : (loading ? 'Loading evaluation details...' : 'This candidate has not been processed. Run Round One first.');

  const criteria = evalData && evalData.averageScore !== null ? [
    { label: 'University & Department Score', val: evalData.scoreUniversity ?? 0 },
    { label: 'Foreign Language Competency', val: evalData.scoreForeignLanguage ?? 0 },
    { label: 'Relevant Project Portfolio', val: evalData.scoreProjects ?? 0 },
    { label: 'Work Experience / Internships', val: evalData.scoreInternships ?? 0 },
    { label: 'AI / Tech Stack Competency', val: evalData.scoreAiCompetency ?? 0 }
  ] : [];

  const getMeterColor = (val) => {
    if (val >= 85) return 'var(--color-success)';
    if (val >= 70) return 'var(--color-primary)';
    if (val >= 50) return 'var(--color-warning)';
    return 'var(--color-danger)';
  };

  return (
    <div className={`modal-overlay ${isOpen ? 'open' : ''}`} onClick={onClose}>
      <div className="modal-container" onClick={(e) => e.stopPropagation()}>
        <div className="modal-header">
          <div className="modal-title">
            <h2>{displayName}</h2>
            <p>{defaultFile}</p>
          </div>
          <button className="close-modal-btn" onClick={onClose}>
            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" strokeLinecap="round" strokeLinejoin="round">
              <line x1="18" y1="6" x2="6" y2="18"></line>
              <line x1="6" y1="6" x2="18" y2="18"></line>
            </svg>
          </button>
        </div>

        <div className="modal-body">
          {error && (
            <div style={{ color: 'var(--color-danger)', fontSize: '13px', fontWeight: '500' }}>
              Error: {error}
            </div>
          )}

          {/* Score & Summary */}
          <div className="modal-section">
            <h4 className="modal-section-title">Evaluation Summary</h4>
            <div className="modal-score-summary">
              <div className="modal-average-badge">
                <span className="modal-average-val">{scoreDisplay}</span>
                <span className="modal-average-lbl">Score</span>
              </div>
              <div className="modal-short-eval-text">{shortEvalText}</div>
            </div>
          </div>

          {/* Criteria breakdown */}
          {evalData && evalData.averageScore !== null && (
            <div className="modal-section">
              <h4 className="modal-section-title">Detailed Dimension Scores</h4>
              <div className="criteria-breakdown" style={{ backgroundColor: 'var(--bg-input)' }}>
                {criteria.map((crit, idx) => {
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
          )}

          {/* Raw Text */}
          <div className="modal-section">
            <h4 className="modal-section-title">Extracted Resume Text</h4>
            <div className="cv-text-container">
              {loading ? 'Fetching resume payload...' : (candidate ? candidate.rawText : 'No raw text available.')}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
