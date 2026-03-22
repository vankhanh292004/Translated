import { useState } from 'react';
import { downloadFile as downloadFileApi } from '../api';

export default function TranslationView({ result, onReset }) {
  const [viewMode, setViewMode] = useState('side'); // 'side' | 'inline'
  const [downloading, setDownloading] = useState(false);
  const [searchTerm, setSearchTerm] = useState('');

  const paragraphs = result.paragraphs || [];

  const filteredParagraphs = searchTerm
    ? paragraphs.filter(p =>
        p.original.toLowerCase().includes(searchTerm.toLowerCase()) ||
        p.translated.toLowerCase().includes(searchTerm.toLowerCase()))
    : paragraphs;

  const handleDownload = async () => {
    try {
      setDownloading(true);
      await downloadFileApi(result.translatedFileName);
    } catch (err) {
      alert('Tải file thất bại: ' + (err.message || 'Lỗi'));
    } finally {
      setDownloading(false);
    }
  };

  return (
    <div className="animate-fade-in">
      {/* Top bar */}
      <div className="flex flex-wrap items-center justify-between gap-3 mb-4">
        <div className="flex items-center gap-2">
          <span className="text-xl">✅</span>
          <h3 className="font-bold text-green-700">Dịch thành công!</h3>
        </div>

        <div className="flex items-center gap-2">
          {/* Search */}
          <div className="relative">
            <input
              type="text"
              placeholder="Tìm kiếm..."
              value={searchTerm}
              onChange={(e) => setSearchTerm(e.target.value)}
              className="pl-7 pr-3 py-1.5 text-xs border border-gray-300 rounded-lg focus:outline-none focus:border-blue-400 w-36"
            />
            <span className="absolute left-2 top-1/2 -translate-y-1/2 text-gray-400 text-xs">🔍</span>
          </div>

          {/* View mode toggle */}
          <div className="flex border border-gray-300 rounded-lg overflow-hidden">
            <button
              onClick={() => setViewMode('side')}
              className={`px-3 py-1.5 text-xs font-medium transition-colors ${
                viewMode === 'side'
                  ? 'bg-blue-500 text-white'
                  : 'bg-white text-gray-600 hover:bg-gray-50'
              }`}
            >
              Song song
            </button>
            <button
              onClick={() => setViewMode('inline')}
              className={`px-3 py-1.5 text-xs font-medium transition-colors ${
                viewMode === 'inline'
                  ? 'bg-blue-500 text-white'
                  : 'bg-white text-gray-600 hover:bg-gray-50'
              }`}
            >
              Xen kẽ
            </button>
          </div>
        </div>
      </div>

      {/* Content area */}
      {paragraphs.length > 0 ? (
        <div className="border border-gray-200 rounded-xl overflow-hidden mb-4">
          {/* Column headers */}
          {viewMode === 'side' && (
            <div className="grid grid-cols-2 bg-gradient-to-r from-blue-50 to-indigo-50 border-b border-gray-200">
              <div className="px-4 py-2.5 text-xs font-bold text-blue-700 uppercase tracking-wide border-r border-gray-200">
                📖 Văn bản gốc
              </div>
              <div className="px-4 py-2.5 text-xs font-bold text-green-700 uppercase tracking-wide">
                🌐 Bản dịch
              </div>
            </div>
          )}

          {/* Paragraphs */}
          <div className="max-h-[450px] overflow-y-auto">
            {filteredParagraphs.length === 0 ? (
              <p className="text-center text-gray-400 text-sm py-8">
                {searchTerm ? 'Không tìm thấy kết quả' : 'Không có nội dung'}
              </p>
            ) : viewMode === 'side' ? (
              /* Side-by-side view */
              filteredParagraphs.map((p, idx) => (
                <div
                  key={idx}
                  className={`grid grid-cols-2 ${
                    idx % 2 === 0 ? 'bg-white' : 'bg-gray-50/50'
                  } hover:bg-blue-50/30 transition-colors group`}
                >
                  <div className="px-4 py-3 border-r border-gray-100 text-sm leading-relaxed text-gray-700">
                    <span className="text-[10px] text-gray-300 mr-1.5">{idx + 1}</span>
                    {highlightText(p.original, searchTerm)}
                  </div>
                  <div className="px-4 py-3 text-sm leading-relaxed text-gray-800">
                    {highlightText(p.translated, searchTerm)}
                  </div>
                </div>
              ))
            ) : (
              /* Inline view */
              filteredParagraphs.map((p, idx) => (
                <div
                  key={idx}
                  className={`px-4 py-3 ${idx % 2 === 0 ? 'bg-white' : 'bg-gray-50/50'} hover:bg-blue-50/30 transition-colors`}
                >
                  <div className="flex items-start gap-2 mb-1.5">
                    <span className="text-[10px] text-gray-400 mt-1 shrink-0">#{idx + 1}</span>
                    <p className="text-sm leading-relaxed text-gray-500 line-through decoration-gray-300">
                      {highlightText(p.original, searchTerm)}
                    </p>
                  </div>
                  <div className="pl-6">
                    <p className="text-sm leading-relaxed text-gray-800 font-medium">
                      → {highlightText(p.translated, searchTerm)}
                    </p>
                  </div>
                </div>
              ))
            )}
          </div>

          {/* Stats footer */}
          <div className="bg-gray-50 px-4 py-2 border-t border-gray-200 text-xs text-gray-500 flex justify-between">
            <span>Tổng: {paragraphs.length} đoạn</span>
            {searchTerm && <span>Tìm thấy: {filteredParagraphs.length} đoạn</span>}
          </div>
        </div>
      ) : (
        <div className="border border-green-200 bg-green-50 rounded-xl p-6 mb-4 text-center">
          <p className="text-green-700 font-medium">{result.translatedFileName}</p>
          <p className="text-sm text-green-600 mt-1">File đã được dịch thành công</p>
        </div>
      )}

      {/* Action buttons */}
      <div className="flex gap-3">
        <button
          onClick={handleDownload}
          disabled={downloading}
          className="flex-1 py-3 bg-gradient-to-r from-green-500 to-green-600 text-white text-sm font-bold rounded-xl flex items-center justify-center gap-2 hover:shadow-lg hover:shadow-green-200 hover:-translate-y-0.5 transition-all disabled:opacity-50"
        >
          {downloading ? '⏳ Đang tải...' : '⬇ TẢI FILE ĐÃ DỊCH'}
        </button>
        <button
          onClick={onReset}
          className="px-6 py-3 border-2 border-blue-500 text-blue-500 text-sm font-semibold rounded-xl hover:bg-blue-50 transition-all"
        >
          Dịch file khác
        </button>
      </div>
    </div>
  );
}

function highlightText(text, term) {
  if (!term || !text) return text;
  try {
    const parts = text.split(new RegExp(`(${escapeRegex(term)})`, 'gi'));
    return parts.map((part, i) =>
      part.toLowerCase() === term.toLowerCase() ? (
        <mark key={i} className="bg-yellow-200 rounded px-0.5">{part}</mark>
      ) : (
        part
      )
    );
  } catch {
    return text;
  }
}

function escapeRegex(string) {
  return string.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
}
