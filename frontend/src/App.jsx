import { useState, useCallback } from 'react';
import Header from './components/Header';
import Hero from './components/Hero';
import DropZone from './components/DropZone';
import FileList from './components/FileList';
import FilePreview from './components/FilePreview';
import LanguageSelector from './components/LanguageSelector';
import ProgressBar from './components/ProgressBar';
import TranslationView from './components/TranslationView';
import Features from './components/Features';
import HowItWorks from './components/HowItWorks';
import Footer from './components/Footer';
import { translateFile, previewFile } from './api';

export default function App() {
  const [files, setFiles] = useState([]);
  const [sourceLang, setSourceLang] = useState('vi');
  const [targetLang, setTargetLang] = useState('en');
  const [status, setStatus] = useState('idle'); // idle | previewing | preview | translating | completed | error
  const [progress, setProgress] = useState(0);
  const [preview, setPreview] = useState(null);
  const [translationResult, setTranslationResult] = useState(null);
  const [errorMsg, setErrorMsg] = useState('');

  const handleFilesAdded = useCallback(async (newFiles) => {
    setFiles((prev) => {
      const existing = new Set(prev.map(f => f.name + f.size));
      const unique = newFiles.filter(f => !existing.has(f.name + f.size));
      return [...prev, ...unique];
    });
    setStatus('idle');
    setPreview(null);
    setTranslationResult(null);
    setErrorMsg('');

    // Auto-preview the first file
    if (newFiles.length > 0) {
      try {
        setStatus('previewing');
        const data = await previewFile(newFiles[0]);
        setPreview(data);
        setStatus('preview');
      } catch (err) {
        console.warn('Preview failed:', err);
        setStatus('idle');
      }
    }
  }, []);

  const handleFileRemove = useCallback((index) => {
    setFiles((prev) => {
      const updated = prev.filter((_, i) => i !== index);
      if (updated.length === 0) {
        setPreview(null);
        setStatus('idle');
      }
      return updated;
    });
  }, []);

  const handleSwapLang = useCallback(() => {
    if (sourceLang === 'auto') return;
    setSourceLang(targetLang);
    setTargetLang(sourceLang);
  }, [sourceLang, targetLang]);

  const handleTranslate = useCallback(async () => {
    if (files.length === 0) return;
    if (sourceLang === targetLang) {
      setErrorMsg('Ngôn ngữ nguồn và đích phải khác nhau.');
      return;
    }

    setStatus('translating');
    setProgress(0);
    setTranslationResult(null);
    setErrorMsg('');

    try {
      // Translate the first file (main flow)
      const result = await translateFile(
        files[0],
        sourceLang,
        targetLang,
        (uploadPercent) => {
          // Upload phase = 0-30%, translation = 30-100%
          setProgress(Math.round(uploadPercent * 0.3));
        }
      );

      setProgress(100);

      if (result.status === 'completed') {
        setTranslationResult(result);
        setStatus('completed');
      } else {
        setErrorMsg(result.message || 'Dịch thất bại');
        setStatus('error');
      }
    } catch (err) {
      setErrorMsg(err.response?.data?.message || err.message || 'Không thể dịch file');
      setStatus('error');
    }
  }, [files, sourceLang, targetLang]);

  const handleReset = useCallback(() => {
    setFiles([]);
    setStatus('idle');
    setProgress(0);
    setPreview(null);
    setTranslationResult(null);
    setErrorMsg('');
  }, []);

  const isPreviewReady = status === 'preview' || status === 'idle';
  const showUploadArea = status === 'idle' || status === 'previewing' || status === 'preview';
  const showTranslationView = status === 'completed' && translationResult;

  return (
    <div className="min-h-screen bg-gradient-to-b from-white to-blue-50">
      <Header />

      <section className="py-12 lg:py-20">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">

          {/* Upload + Preview layout */}
          {!showTranslationView && (
            <div className={`grid ${preview ? 'lg:grid-cols-2' : 'lg:grid-cols-2'} gap-8 lg:gap-12 items-start`}>
              {/* Left side: Hero or Preview */}
              {preview ? (
                <div className="animate-fade-in">
                  <h2 className="text-lg font-bold text-gray-800 mb-3 flex items-center gap-2">
                    👁 Xem trước nội dung file
                  </h2>
                  <FilePreview preview={preview} fileName={files[0]?.name || ''} />
                </div>
              ) : (
                <Hero />
              )}

              {/* Right side: Upload + Language + Translate */}
              <div className="bg-white rounded-2xl shadow-xl shadow-blue-100/50 p-6 sm:p-8">
                {/* Drop Zone */}
                {showUploadArea && (
                  <DropZone
                    onFilesAdded={handleFilesAdded}
                    disabled={status === 'translating' || status === 'previewing'}
                  />
                )}

                {/* Loading preview */}
                {status === 'previewing' && (
                  <div className="mt-4 flex items-center justify-center gap-2 text-blue-600 text-sm">
                    <svg className="animate-spin h-4 w-4" viewBox="0 0 24 24">
                      <circle className="opacity-25" cx="12" cy="12" r="10" stroke="currentColor" strokeWidth="4" fill="none" />
                      <path className="opacity-75" fill="currentColor" d="M4 12a8 8 0 018-8v4a4 4 0 00-4 4H4z" />
                    </svg>
                    Đang đọc file...
                  </div>
                )}

                {/* File List */}
                {files.length > 0 && status !== 'completed' && (
                  <FileList
                    files={files}
                    onRemove={handleFileRemove}
                    disabled={status === 'translating'}
                  />
                )}

                {/* Language Selector + Translate Button */}
                {files.length > 0 && isPreviewReady && (
                  <LanguageSelector
                    sourceLang={sourceLang}
                    targetLang={targetLang}
                    onSourceChange={setSourceLang}
                    onTargetChange={setTargetLang}
                    onSwap={handleSwapLang}
                    onTranslate={handleTranslate}
                    disabled={status === 'translating'}
                  />
                )}

                {/* Progress */}
                {status === 'translating' && (
                  <div className="mt-4">
                    <ProgressBar progress={progress} />
                    <p className="text-xs text-gray-500 text-center mt-2">
                      Đang dịch từng đoạn văn... Vui lòng đợi
                    </p>
                  </div>
                )}

                {/* Error */}
                {errorMsg && (
                  <div className="mt-4 p-3 bg-red-50 border border-red-200 rounded-lg text-red-700 text-sm">
                    {errorMsg}
                    <button
                      onClick={() => { setErrorMsg(''); setStatus(preview ? 'preview' : 'idle'); }}
                      className="ml-2 underline text-red-600 hover:text-red-800"
                    >
                      Thử lại
                    </button>
                  </div>
                )}
              </div>
            </div>
          )}

          {/* Translation Result - Full width side-by-side */}
          {showTranslationView && (
            <div className="max-w-5xl mx-auto">
              <div className="bg-white rounded-2xl shadow-xl shadow-blue-100/50 p-6 sm:p-8">
                <TranslationView result={translationResult} onReset={handleReset} />
              </div>
            </div>
          )}
        </div>
      </section>

      <Features />
      <HowItWorks />
      <Footer />
    </div>
  );
}
