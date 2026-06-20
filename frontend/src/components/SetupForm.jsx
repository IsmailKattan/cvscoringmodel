import React, { useState, useRef } from 'react';

export default function SetupForm({ onInitialize, isInitializing }) {
  const [positionTitle, setPositionTitle] = useState('Software Engineer');
  const [groupSize, setGroupSize] = useState(3);
  const [winnersPerGroup, setWinnersPerGroup] = useState(2);
  const [finalTopCount, setFinalTopCount] = useState(2);
  const [selectedFiles, setSelectedFiles] = useState([]);
  const [dragOver, setDragOver] = useState(false);
  const [error, setError] = useState('');
  
  const fileInputRef = useRef(null);

  const handleDragOver = (e) => {
    e.preventDefault();
    setDragOver(true);
  };

  const handleDragLeave = () => {
    setDragOver(false);
  };

  const handleDrop = (e) => {
    e.preventDefault();
    setDragOver(false);
    addFiles(e.dataTransfer.files);
  };

  const addFiles = (fileList) => {
    const newFiles = [...selectedFiles];
    for (const f of fileList) {
      if (f.type === 'application/pdf' && !newFiles.some(sf => sf.name === f.name)) {
        newFiles.push(f);
      }
    }
    setSelectedFiles(newFiles);
  };

  const removeFile = (name) => {
    setSelectedFiles(selectedFiles.filter(f => f.name !== name));
  };

  const handleSubmit = (e) => {
    e.preventDefault();
    setError('');

    if (selectedFiles.length === 0) {
      setError('Please add at least one candidate resume PDF file.');
      return;
    }
    if (!positionTitle.trim()) {
      setError('Please specify the Position Title.');
      return;
    }

    const formData = new FormData();
    selectedFiles.forEach(file => formData.append('files', file));
    formData.append('positionTitle', positionTitle.trim());
    formData.append('groupSize', groupSize);
    formData.append('winnersPerGroup', winnersPerGroup);
    formData.append('finalTopCount', finalTopCount);

    onInitialize(formData);
  };

  return (
    <section className="dashboard-panel" id="panel-configure">
      <div className="panel-header">
        <div className="panel-title">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="var(--color-primary)" strokeWidth="2.5">
            <path d="M12 2v20M17 5H9.5a3.5 3.5 0 0 0 0 7h5a3.5 3.5 0 0 1 0 7H6"/>
          </svg>
          <h2>1. Setup Tournament</h2>
        </div>
        <span className="panel-title-badge">Parameters</span>
      </div>

      <div className="stage1-grid">
        {/* Params form */}
        <div className="config-card">
          <div className="form-group">
            <label htmlFor="positionTitle">Job Position Title</label>
            <input 
              type="text" 
              id="positionTitle" 
              placeholder="e.g. Software Engineer" 
              value={positionTitle}
              onChange={(e) => setPositionTitle(e.target.value)}
            />
            <span className="input-hint">The title used as LLM prompt context to calibrate scoring expectations.</span>
          </div>

          <div className="form-row">
            <div class="form-group">
              <label htmlFor="groupSize">Group Size</label>
              <input 
                type="number" 
                id="groupSize" 
                min="2" 
                value={groupSize}
                onChange={(e) => setGroupSize(parseInt(e.target.value) || 0)}
              />
              <span className="input-hint">Number of candidates per evaluation bracket.</span>
            </div>
            <div class="form-group">
              <label htmlFor="winnersPerGroup">Winners / Group</label>
              <input 
                type="number" 
                id="winnersPerGroup" 
                min="1" 
                value={winnersPerGroup}
                onChange={(e) => setWinnersPerGroup(parseInt(e.target.value) || 0)}
              />
              <span className="input-hint">Number of winners advancing from each group.</span>
            </div>
          </div>

          <div className="form-group">
            <label htmlFor="finalTopCount">Final Shortlist Size</label>
            <input 
              type="number" 
              id="finalTopCount" 
              min="1" 
              value={finalTopCount}
              onChange={(e) => setFinalTopCount(parseInt(e.target.value) || 0)}
            />
            <span className="input-hint">Maximum number of final winners recommended in Round 2.</span>
          </div>
        </div>

        {/* File Dropzone */}
        <div className="dropzone-container">
          <label>Candidate Resumes (PDFs)</label>
          <div 
            className={`dropzone ${dragOver ? 'dragover' : ''}`}
            onDragOver={handleDragOver}
            onDragLeave={handleDragLeave}
            onDrop={handleDrop}
            onClick={() => fileInputRef.current.click()}
          >
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" strokeLinejoin="round">
              <path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"></path>
              <polyline points="17 8 12 3 7 8"></polyline>
              <line x1="12" y1="3" x2="12" y2="15"></line>
            </svg>
            <div className="dropzone-text">Drag & drop resume PDF files here or click to browse</div>
            <div className="dropzone-hint">Accepts multiple PDF files</div>
            <input 
              type="file" 
              ref={fileInputRef}
              onChange={(e) => addFiles(e.target.files)}
              accept="application/pdf" 
              multiple 
              style={{ display: 'none' }}
            />
          </div>
          <div className="file-list">
            {selectedFiles.map((f, idx) => (
              <div className="file-item" key={idx}>
                <div className="file-item-info">
                  <svg className="file-icon" width="18" height="18" fill="none" stroke="currentColor" strokeWidth="2" viewBox="0 0 24 24">
                    <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"></path>
                    <polyline points="14 2 14 8 20 8"></polyline>
                    <line x1="16" y1="13" x2="8" y2="13"></line>
                    <line x1="16" y1="17" x2="8" y2="17"></line>
                    <polyline points="10 9 9 9 8 9"></polyline>
                  </svg>
                  <span className="file-name" title={f.name}>
                    {f.name} ({(f.size / 1024).toFixed(1)} KB)
                  </span>
                </div>
                <button 
                  className="remove-file-btn" 
                  onClick={(e) => { e.stopPropagation(); removeFile(f.name); }}
                >
                  ✕
                </button>
              </div>
            ))}
          </div>
        </div>
      </div>

      <div className="panel-actions">
        {error && (
          <span style={{ color: 'var(--color-danger)', fontSize: '13px', fontWeight: '500' }}>
            {error}
          </span>
        )}
        <div style={{ flexGrow: 1 }} />
        <button className="action-btn" onClick={handleSubmit} disabled={isInitializing}>
          {isInitializing ? (
            <>
              <svg className="spinner" viewBox="0 0 50 50">
                <circle class="path" cx="25" cy="25" r="20" fill="none" strokeWidth="5"></circle>
              </svg>
              <span>Processing Uploads...</span>
            </>
          ) : (
            <>
              <span>Initialize Tournament</span>
              <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" strokeLinecap="round" strokeLinejoin="round">
                <polyline points="9 18 15 12 9 6"></polyline>
              </svg>
            </>
          )}
        </button>
      </div>
    </section>
  );
}
