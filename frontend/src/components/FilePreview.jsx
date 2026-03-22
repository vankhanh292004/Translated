import { useState } from 'react';

export default function FilePreview({ preview, fileName }) {
  const [searchTerm, setSearchTerm] = useState('');

  if (!preview || !preview.paragraphs) return null;

  const filteredParagraphs = searchTerm
    ? preview.paragraphs.filter(p =>
        p.text.toLowerCase().includes(searchTerm.toLowerCase()))
    : preview.paragraphs;

  return (
    <div className="bg-white rounded-xl border border-gray-200 overflow-hidden">
      {/* Header */}
      <div className="bg-gradient-to-r from-blue-50 to-indigo-50 px-5 py-3 border-b border-gray-200 flex items-center justify-between">
        <div className="flex items-center gap-2">
          <span className="text-lg">📄</span>
          <h3 className="font-semibold text-gray-800 text-sm truncate max-w-xs" title={fileName}>
            {fileName}
          </h3>
          <span className="text-xs text-gray-500 bg-white px-2 py-0.5 rounded-full">
            {preview.totalParagraphs} đoạn
          </span>
        </div>
        <div className="relative">
          <input
            type="text"
            placeholder="Tìm kiếm..."
            value={searchTerm}
            onChange={(e) => setSearchTerm(e.target.value)}
            className="pl-7 pr-3 py-1.5 text-xs border border-gray-300 rounded-lg focus:outline-none focus:border-blue-400 w-40"
          />
          <span className="absolute left-2 top-1/2 -translate-y-1/2 text-gray-400 text-xs">🔍</span>
        </div>
      </div>

      {/* Content */}
      <div className="max-h-[400px] overflow-y-auto p-5 space-y-2">
        {filteredParagraphs.length === 0 ? (
          <p className="text-gray-400 text-sm text-center py-8">
            {searchTerm ? 'Không tìm thấy kết quả' : 'File trống'}
          </p>
        ) : (
          filteredParagraphs.map((p, idx) => (
            <p
              key={idx}
              className={`text-sm leading-relaxed text-gray-700 ${
                p.bold ? 'font-bold' : ''
              } ${p.italic ? 'italic' : ''}`}
              style={p.fontSize > 12 ? { fontSize: `${Math.min(p.fontSize, 20)}px` } : undefined}
            >
              {highlightText(p.text, searchTerm)}
            </p>
          ))
        )}
      </div>
    </div>
  );
}

function highlightText(text, term) {
  if (!term) return text;
  const parts = text.split(new RegExp(`(${escapeRegex(term)})`, 'gi'));
  return parts.map((part, i) =>
    part.toLowerCase() === term.toLowerCase() ? (
      <mark key={i} className="bg-yellow-200 rounded px-0.5">{part}</mark>
    ) : (
      part
    )
  );
}

function escapeRegex(string) {
  return string.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
}
