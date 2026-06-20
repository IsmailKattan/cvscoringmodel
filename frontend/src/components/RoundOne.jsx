import React from 'react';

export default function RoundOne({ groups, status, onRunRoundOne, isRunning, onSelectCandidate }) {
  const isPending = status === 'PENDING';

  return (
    <section className="dashboard-panel" id="panel-round1">
      <div className="panel-header">
        <div className="panel-title">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="var(--color-primary)" strokeWidth="2.5">
            <path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M23 21v-2a4 4 0 0 0-3-3.87"/><path d="M16 3.13a4 4 0 0 1 0 7.75"/>
          </svg>
          <h2>2. Round One: Group Bracket Matches</h2>
        </div>
        <span className={`panel-title-badge ${isPending ? 'status-badge-pending' : 'status-badge-completed'}`}>
          {isPending ? 'Awaiting Match 1' : 'Completed'}
        </span>
      </div>

      <div className="groups-grid">
        {groups.map(g => (
          <div className="group-card" key={g.groupId}>
            <div className="group-header">
              <span className="group-number">Bracket Group #{g.groupNumber}</span>
              {g.completed ? (
                <span className="group-completed-badge">
                  <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.5" style={{ marginRight: '4px' }}>
                    <polyline points="20 6 9 17 4 12"></polyline>
                  </svg>
                  Complete
                </span>
              ) : (
                <span style={{ fontSize: '10px', color: 'var(--text-muted)', fontWeight: '600' }}>PENDING</span>
              )}
            </div>
            
            <div className="member-list">
              {[...g.members].sort((a, b) => {
                if (a.rankInGroup !== null && b.rankInGroup !== null) return a.rankInGroup - b.rankInGroup;
                if (a.averageScore !== null && b.averageScore !== null) return b.averageScore - a.averageScore;
                return a.membershipId - b.membershipId;
              }).map(m => {
                const defaultName = m.pdfFileName.replace(/\.pdf$/i, '').replace(/_/g, ' ');
                const nameString = m.isRandomFiller ? `${defaultName} (filler)` : defaultName;
                const scoreDisplay = m.averageScore !== null ? m.averageScore.toFixed(1) : '–';
                const rankDisplay = m.rankInGroup !== null ? m.rankInGroup : '–';

                return (
                  <div 
                    className={`member-row ${m.isWinner ? 'winner' : ''} ${m.isRandomFiller ? 'filler' : ''}`}
                    key={m.membershipId}
                    onClick={() => onSelectCandidate(m.candidateId, m)}
                  >
                    <div className="member-rank">{rankDisplay}</div>
                    <div className="member-details">
                      <span className="member-name" title={nameString}>{nameString}</span>
                      <span className="member-file" title={m.pdfFileName}>{m.pdfFileName}</span>
                    </div>
                    <div className="member-score-badge">{scoreDisplay}</div>
                  </div>
                );
              })}
            </div>
          </div>
        ))}
      </div>

      {isPending && (
        <div className="panel-actions">
          <div style={{ flexGrow: 1 }} />
          <button className="action-btn" onClick={onRunRoundOne} disabled={isRunning}>
            {isRunning ? (
              <>
                <svg className="spinner" viewBox="0 0 50 50">
                  <circle class="path" cx="25" cy="25" r="20" fill="none" strokeWidth="5"></circle>
                </svg>
                <span>Evaluating brackets...</span>
              </>
            ) : (
              <>
                <span>Run Round One</span>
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
