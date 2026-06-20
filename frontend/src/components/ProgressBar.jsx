import React from 'react';

export default function ProgressBar({ currentStatus }) {
  // Determine states: active, completed, or pending for each step
  // status: 'PENDING', 'ROUND_ONE', 'ROUND_TWO', 'COMPLETED', 'FAILED'
  const isUploadDone = currentStatus !== null;
  const isR1Done = currentStatus === 'ROUND_TWO' || currentStatus === 'COMPLETED';
  const isR2Done = currentStatus === 'COMPLETED';

  const isR1Active = currentStatus === 'PENDING' || currentStatus === 'ROUND_ONE';
  const isR2Active = currentStatus === 'ROUND_TWO';

  return (
    <div className="steps-container" id="stepsProgress">
      <div className={`step-item ${isUploadDone ? 'completed' : 'active'}`}>
        <div className="step-number">1</div>
        <div className="step-label">
          <span className="step-title">Configure</span>
          <span className="step-subtitle">Upload CVs</span>
        </div>
      </div>
      
      <div className={`step-divider ${isR1Done ? 'completed' : ''}`} />
      
      <div className={`step-item ${isR1Done ? 'completed' : (isR1Active ? 'active' : '')}`}>
        <div className="step-number">2</div>
        <div className="step-label">
          <span className="step-title">Round One</span>
          <span className="step-subtitle">Group Scoring</span>
        </div>
      </div>
      
      <div className={`step-divider ${isR2Done ? 'completed' : ''}`} />
      
      <div className={`step-item ${isR2Done ? 'completed' : (isR2Active ? 'active' : '')}`}>
        <div className="step-number">3</div>
        <div className="step-label">
          <span className="step-title">Round Two</span>
          <span className="step-subtitle">Leaderboard</span>
        </div>
      </div>
    </div>
  );
}
