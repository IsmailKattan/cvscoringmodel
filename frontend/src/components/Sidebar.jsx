import React from 'react';

export default function Sidebar({ sessions, activeSessionId, onSelectSession, onNewTournament }) {
  const getStatusClass = (status) => {
    if (status === 'COMPLETED') return 'status-badge-completed';
    if (status === 'FAILED') return 'status-badge-error';
    return 'status-badge-pending';
  };

  return (
    <aside className="sidebar">
      <div className="brand-section">
        <div className="brand-logo">
          <svg viewBox="0 0 24 24">
            <path d="M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm1 17h-2v-2h2v2zm2.07-7.75l-.9.92C13.45 12.9 13 13.5 13 15h-2v-.5c0-1.1.45-2.1 1.17-2.83l1.24-1.26c.37-.36.59-.86.59-1.41 0-1.1-.9-2-2-2s-2 .9-2 2H7c0-2.76 2.24-5 5-5s5 2.24 5 5c0 1.04-.42 1.99-1.07 2.75z"/>
          </svg>
        </div>
        <span class="brand-name">Aegis CV Engine</span>
      </div>
      
      <div className="sidebar-section-title">Evaluation Sessions</div>
      <div className="history-list">
        {sessions.length === 0 ? (
          <div style={{ color: 'var(--text-muted)', textAlign: 'center', padding: '24px', fontSize: '13px' }}>
            No sessions found. Upload CVs to create a new one.
          </div>
        ) : (
          sessions.map(s => {
            const dateString = new Date(s.createdAt || Date.now()).toLocaleDateString('en-US', {
              month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit'
            });

            return (
              <div 
                className={`history-item ${activeSessionId === s.id ? 'active' : ''}`}
                key={s.id}
                onClick={() => onSelectSession(s.id)}
              >
                <div className="history-item-header">
                  <span className="history-item-id">#SESSION {s.id}</span>
                  <span className={`history-item-status ${getStatusClass(s.status)}`}>
                    {s.status}
                  </span>
                </div>
                <div className="history-item-title" title={s.positionTitle}>
                  {s.positionTitle || 'Evaluation Run'}
                </div>
                <div className="history-item-meta">
                  <span>{s.totalCandidates || 0} CVs · {s.totalGroups || 0} groups</span>
                  <span>{dateString}</span>
                </div>
              </div>
            );
          })
        )}
      </div>

      <div className="sidebar-footer">
        <button className="new-btn" onClick={onNewTournament}>
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.5" strokeLinecap="round" strokeLinejoin="round">
            <line x1="12" y1="5" x2="12" y2="19"></line>
            <line x1="5" y1="12" x2="19" y2="12"></line>
          </svg>
          New Tournament
        </button>
      </div>
    </aside>
  );
}
