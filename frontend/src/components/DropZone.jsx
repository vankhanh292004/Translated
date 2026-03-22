import { useCallback, useRef, useState } from 'react';
import { ALLOWED_EXTENSIONS, MAX_FILE_SIZE, getFileExtension } from '../constants';

export default function DropZone({ onFilesAdded, disabled }) {
  const [isDragOver, setIsDragOver] = useState(false);
  const inputRef = useRef(null);

  const validateFiles = useCallback((fileList) => {
    const valid = [];
    for (const file of fileList) {
      const ext = getFileExtension(file.name);
      if (!ALLOWED_EXTENSIONS.includes(ext)) {
        alert(`"${file.name}" không được hỗ trợ. Chỉ chấp nhận: PDF, DOCX, TXT`);
        continue;
      }
      if (file.size > MAX_FILE_SIZE) {
        alert(`"${file.name}" vượt quá giới hạn 20MB.`);
        continue;
      }
      valid.push(file);
    }
    return valid;
  }, []);

  const handleDrop = useCallback((e) => {
    e.preventDefault();
    setIsDragOver(false);
    if (disabled) return;
    const valid = validateFiles(Array.from(e.dataTransfer.files));
    if (valid.length > 0) onFilesAdded(valid);
  }, [disabled, onFilesAdded, validateFiles]);

  const handleFileInput = useCallback((e) => {
    const valid = validateFiles(Array.from(e.target.files));
    if (valid.length > 0) onFilesAdded(valid);
    e.target.value = '';
  }, [onFilesAdded, validateFiles]);

  return (
    <div
      onDragOver={(e) => { e.preventDefault(); setIsDragOver(true); }}
      onDragLeave={() => setIsDragOver(false)}
      onDrop={handleDrop}
      onClick={() => !disabled && inputRef.current?.click()}
      className={`
        border-2 border-dashed rounded-xl p-8 text-center cursor-pointer transition-all
        ${isDragOver ? 'border-primary-500 bg-primary-50' : 'border-gray-200 bg-gray-50/50 hover:border-primary-500 hover:bg-primary-50'}
        ${disabled ? 'opacity-50 cursor-not-allowed' : ''}
      `}
    >
      <div className="mb-3">
        <svg className="w-12 h-12 mx-auto text-primary-500" fill="none" viewBox="0 0 48 48">
          <rect x="12" y="6" width="24" height="32" rx="3" fill="currentColor" fillOpacity="0.1" stroke="currentColor" strokeWidth="2"/>
          <path d="M20 24L24 20L28 24" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round"/>
          <path d="M24 20V32" stroke="currentColor" strokeWidth="2" strokeLinecap="round"/>
        </svg>
      </div>
      <p className="text-base font-semibold text-gray-700 mb-1">Kéo & thả tài liệu vào đây</p>
      <p className="text-xs text-gray-400 mb-4">PDF, DOCX, TXT (tối đa 20MB)</p>
      <div className="flex items-center gap-4 justify-center mb-4">
        <span className="h-px flex-1 bg-gray-200" />
        <span className="text-xs text-gray-400">hoặc</span>
        <span className="h-px flex-1 bg-gray-200" />
      </div>
      <span className="inline-block px-8 py-3 bg-gradient-to-r from-accent-500 to-accent-600 text-white text-sm font-bold rounded-full shadow-lg shadow-orange-200 hover:shadow-orange-300 transition-all">
        CHỌN FILE ĐỂ DỊCH
      </span>
      <input
        ref={inputRef}
        type="file"
        accept=".pdf,.docx,.txt"
        multiple
        hidden
        onChange={handleFileInput}
      />
    </div>
  );
}
