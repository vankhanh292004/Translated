import { TARGET_LANGUAGES } from '../constants';
import { downloadFile as downloadFileApi } from '../api';
import { useState } from 'react';

export default function DownloadArea({ results, targetLang, onReset }) {
  const langName = TARGET_LANGUAGES.find(l => l.code === targetLang)?.name || targetLang;
  const successResults = results.filter(r => r.downloadUrl);
  const failedResults = results.filter(r => !r.downloadUrl);
  const [downloading, setDownloading] = useState({});

  const handleDownload = async (translatedName) => {
    try {
      setDownloading(prev => ({ ...prev, [translatedName]: true }));
      await downloadFileApi(translatedName);
    } catch (err) {
      alert('Tải file thất bại: ' + (err.message || 'Unknown error'));
    } finally {
      setDownloading(prev => ({ ...prev, [translatedName]: false }));
    }
  };

  const handleDownloadAll = async () => {
    for (const r of successResults) {
      await handleDownload(r.translatedName);
    }
  };

  return (
    <div className="animate-fade-in">
      {/* Success Header */}
      <div className="flex items-center gap-3 mb-4">
        <span className="text-2xl">✅</span>
        <h3 className="text-lg font-bold text-green-700">Dịch thành công!</h3>
      </div>

      {/* Success file list */}
      <div className="space-y-2 mb-4">
        {successResults.map((result) => (
          <div
            key={result.translatedName}
            className="flex items-center justify-between bg-green-50 border border-green-200 rounded-lg px-4 py-3"
          >
            <div className="min-w-0 flex-1">
              <p className="text-sm font-medium text-gray-800 truncate">{result.translatedName}</p>
              <p className="text-xs text-gray-400">{langName}</p>
            </div>
            <button
              onClick={() => handleDownload(result.translatedName)}
              disabled={downloading[result.translatedName]}
              className="ml-3 px-4 py-2 bg-gradient-to-r from-green-500 to-green-600 text-white text-xs font-semibold rounded-lg hover:shadow-md hover:shadow-green-200 hover:-translate-y-0.5 transition-all flex items-center gap-1.5 shrink-0 disabled:opacity-50"
            >
              {downloading[result.translatedName] ? '⏳ Đang tải...' : '⬇ Tải về'}
            </button>
          </div>
        ))}
      </div>

      {/* Failed files */}
      {failedResults.length > 0 && (
        <div className="space-y-2 mb-4">
          {failedResults.map((result) => (
            <div
              key={result.originalName}
              className="flex items-center justify-between bg-red-50 border border-red-200 rounded-lg px-4 py-3"
            >
              <div className="min-w-0">
                <p className="text-sm font-medium text-red-800 truncate">{result.originalName}</p>
                <p className="text-xs text-red-500">{result.error || 'Dịch thất bại'}</p>
              </div>
              <span className="text-red-400 text-lg shrink-0 ml-2">⚠</span>
            </div>
          ))}
        </div>
      )}

      {/* Download All */}
      {successResults.length > 1 && (
        <button
          onClick={handleDownloadAll}
          className="w-full py-3.5 bg-gradient-to-r from-green-500 to-green-600 text-white text-base font-bold rounded-xl flex items-center justify-center gap-2 hover:shadow-lg hover:shadow-green-200 hover:-translate-y-0.5 transition-all mb-3"
        >
          ⬇ TẢI TẤT CẢ ({successResults.length} file)
        </button>
      )}

      {/* Translate Again */}
      <button
        onClick={onReset}
        className="w-full py-3 border-2 border-primary-500 text-primary-500 text-sm font-semibold rounded-xl hover:bg-primary-50 transition-all"
      >
        Dịch file khác
      </button>
    </div>
  );
}
