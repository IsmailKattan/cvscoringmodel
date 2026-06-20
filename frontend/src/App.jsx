import React, { useState, useEffect } from 'react';
import Sidebar from './components/Sidebar';
import SetupForm from './components/SetupForm';
import ProgressBar from './components/ProgressBar';
import RoundOne from './components/RoundOne';
import RoundTwo from './components/RoundTwo';
import CandidateModal from './components/CandidateModal';

export default function App() {
  const [sessions, setSessions] = useState([]);
  const [activeSessionId, setActiveSessionId] = useState(null);
  const [activeSession, setActiveSession] = useState(null);
  
  // Pipeline status logger
  const [showStatus, setShowStatus] = useState(false);
  const [statusMessage, setStatusMessage] = useState('');
  const [statusPercent, setStatusPercent] = useState(0);
  const [isError, setIsError] = useState(false);

  // Blocking action flags
  const [isInitializing, setIsInitializing] = useState(false);
  const [isRunningR1, setIsRunningR1] = useState(false);
  const [isRunningR2, setIsRunningR2] = useState(false);

  // Modal target candidate
  const [selectedCandidateId, setSelectedCandidateId] = useState(null);
  const [selectedCandidateMember, setSelectedCandidateMember] = useState(null);
  const [isModalOpen, setIsModalOpen] = useState(false);

  // Polling state
  const [isPolling, setIsPolling] = useState(false);

  // Load history list on startup
  useEffect(() => {
    fetchSessions();
  }, []);

  const fetchSessions = async () => {
    try {
      const res = await fetch('/api/v1/evaluations');
      const json = await res.json();
      if (res.ok && json.success) {
        setSessions(json.data || []);
      }
    } catch (e) {
      console.error('Failed to load session history list', e);
    }
  };

  // Fetch active session details when ID changes
  useEffect(() => {
    if (!activeSessionId) {
      setActiveSession(null);
      return;
    }
    fetchActiveSession(activeSessionId);
  }, [activeSessionId]);

  const fetchActiveSession = async (id) => {
    try {
      const res = await fetch(`/api/v1/evaluations/${id}`);
      const json = await res.json();
      if (res.ok && json.success) {
        setActiveSession(json.data);
      }
    } catch (e) {
      console.error('Failed to load active session details', e);
    }
  };

  // Polling effect: runs when isPolling is true
  useEffect(() => {
    if (!isPolling || !activeSessionId) return;

    // Direct status check helper
    const checkStatus = async () => {
      try {
        const res = await fetch(`/api/v1/evaluations/${activeSessionId}/status`);
        const json = await res.json();
        if (!res.ok || !json.success) throw new Error('Failed status API call');

        const progress = json.data;
        setStatusMessage(progress.statusLabel || 'Processing matches...');
        setStatusPercent(progress.progressPercent ?? 0);

        if (progress.status === 'ROUND_TWO' || progress.status === 'COMPLETED' || progress.status === 'FAILED') {
          setIsPolling(false);
          setIsRunningR1(false);
          setIsRunningR2(false);
          setShowStatus(false);
          fetchActiveSession(activeSessionId);
          fetchSessions();
        }
      } catch (err) {
        console.error('Status polling error', err);
      }
    };

    // First immediate check
    checkStatus();

    // Set polling interval (every 8 seconds)
    const intervalId = setInterval(checkStatus, 8000);

    return () => clearInterval(intervalId);
  }, [isPolling, activeSessionId]);

  // Actions trigger: Initialize upload
  const handleInitialize = async (formData) => {
    setIsInitializing(true);
    setIsError(false);
    setShowStatus(false);

    try {
      const res = await fetch('/api/v1/candidates/upload', {
        method: 'POST',
        body: formData
      });
      const json = await res.json();
      if (!res.ok || !json.success) throw new Error(json.message || 'Upload failed.');

      const newId = json.data.evaluationId;
      setActiveSessionId(newId);
      await fetchSessions();
    } catch (err) {
      setIsError(true);
      setStatusMessage('Initialization failed: ' + err.message);
      setShowStatus(true);
    } finally {
      setIsInitializing(false);
    }
  };

  // Actions trigger: Run Round One
  const handleRunRoundOne = async () => {
    if (!activeSessionId) return;
    setIsRunningR1(true);
    setIsError(false);
    setStatusMessage('Initiating Round One match processing...');
    setStatusPercent(5);
    setShowStatus(true);
    
    // Start polling immediately
    setIsPolling(true);

    try {
      const res = await fetch(`/api/v1/evaluations/${activeSessionId}/run-round-one`, { method: 'POST' });
      const json = await res.json();
      if (!res.ok || !json.success) throw new Error(json.message || 'Round One failed.');
      
      // Stop polling and update session instantly
      setIsPolling(false);
      setIsRunningR1(false);
      setShowStatus(false);
      await fetchActiveSession(activeSessionId);
      await fetchSessions();
    } catch (err) {
      setIsPolling(false);
      setIsRunningR1(false);
      setIsError(true);
      setStatusMessage('Round One failed: ' + err.message);
    }
  };

  // Actions trigger: Run Round Two
  const handleRunRoundTwo = async () => {
    if (!activeSessionId) return;
    setIsRunningR2(true);
    setIsError(false);
    setStatusMessage('Initiating Round Two shortlist ranking...');
    setStatusPercent(10);
    setShowStatus(true);
    
    // Start polling immediately
    setIsPolling(true);

    try {
      const res = await fetch(`/api/v1/evaluations/${activeSessionId}/run-round-two`, { method: 'POST' });
      const json = await res.json();
      if (!res.ok || !json.success) throw new Error(json.message || 'Round Two failed.');
      
      // Stop polling and update session instantly
      setIsPolling(false);
      setIsRunningR2(false);
      setShowStatus(false);
      await fetchActiveSession(activeSessionId);
      await fetchSessions();
    } catch (err) {
      setIsPolling(false);
      setIsRunningR2(false);
      setIsError(true);
      setStatusMessage('Round Two failed: ' + err.message);
    }
  };

  const handleStartNewTournament = () => {
    setActiveSessionId(null);
    setActiveSession(null);
    setShowStatus(false);
    setIsError(false);
    setIsPolling(false);
  };

  const handleSelectCandidate = (candidateId, groupMemberObj) => {
    setSelectedCandidateId(candidateId);
    setSelectedCandidateMember(groupMemberObj);
    setIsModalOpen(true);
  };

  // Get active flow stage details
  const activeTitle = activeSession ? `Tournament: ${activeSession.positionTitle}` : 'New CV Tournament';
  const activeSub = activeSession 
    ? `Session ID #${activeSession.id} · ${activeSession.totalCandidates} candidates · ${activeSession.totalGroups} brackets`
    : 'Configure scoring brackets and parse multiple candidates using local LLM engines.';

  return (
    <>
      <Sidebar 
        sessions={sessions}
        activeSessionId={activeSessionId}
        onSelectSession={setActiveSessionId}
        onNewTournament={handleStartNewTournament}
      />

      <main className="main-content">
        <header className="main-header">
          <div className="header-info">
            <h1>{activeTitle}</h1>
            <p>{activeSub}</p>
          </div>
          <ProgressBar currentStatus={activeSession ? activeSession.status : null} />
        </header>

        {/* Dynamic status log bar */}
        {showStatus && (
          <section className="run-status-container" id="statusPanel">
            <div className="status-row">
              <div className="status-message">
                {!isError && (
                  <svg className="spinner" viewBox="0 0 50 50">
                    <circle className="path" cx="25" cy="25" r="20" fill="none" strokeWidth="5"></circle>
                  </svg>
                )}
                {isError && (
                  <span style={{ color: 'var(--color-danger)', display: 'flex', alignItems: 'center', gap: '8px' }}>
                    <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.5">
                      <circle cx="12" cy="12" r="10"></circle>
                      <line x1="12" y1="8" x2="12" y2="12"></line>
                      <line x1="12" y1="16" x2="12.01" y2="16"></line>
                    </svg>
                  </span>
                )}
                <span style={{ color: isError ? 'var(--color-danger)' : 'inherit' }}>
                  {statusMessage}
                </span>
              </div>
              <div className="status-pct" style={{ color: isError ? 'var(--color-danger)' : 'var(--color-primary)' }}>
                {isError ? 'ERR' : `${statusPercent}%`}
              </div>
            </div>
            <div className="progress-bar-track">
              <div 
                className="progress-bar-fill" 
                style={{ 
                  width: `${statusPercent}%`, 
                  backgroundColor: isError ? 'var(--color-danger)' : undefined 
                }} 
              />
            </div>
          </section>
        )}

        {/* View switching panel setup */}
        {!activeSession ? (
          <SetupForm 
            onInitialize={handleInitialize} 
            isInitializing={isInitializing}
          />
        ) : (
          <>
            <RoundOne 
              groups={activeSession.groups || []}
              status={activeSession.status}
              onRunRoundOne={handleRunRoundOne}
              isRunning={isRunningR1}
              onSelectCandidate={handleSelectCandidate}
            />

            {(activeSession.status === 'ROUND_TWO' || activeSession.status === 'COMPLETED') && (
              <RoundTwo 
                status={activeSession.status}
                activeEvaluationId={activeSessionId}
                onRunRoundTwo={handleRunRoundTwo}
                isRunning={isRunningR2}
                onSelectCandidate={handleSelectCandidate}
              />
            )}
          </>
        )}
      </main>

      <CandidateModal 
        isOpen={isModalOpen}
        onClose={() => setIsModalOpen(false)}
        candidateId={selectedCandidateId}
        groupMemberObj={selectedCandidateMember}
        activeEvaluationId={activeSessionId}
      />
    </>
  );
}
