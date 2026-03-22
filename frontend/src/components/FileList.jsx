import { formatFileSize, getFileIcon } from '../constants';

export default function FileList({ files, onRemove, disabled }) {
  if (files.length === 0) return null;

  return (
    <div className="mt-4 space-y-2">
      {files.map((file, index) => (
        <div
          key={file.name + file.size}
          className="flex items-center justify-between bg-gray-50 rounded-lg px-4 py-3 animate-fade-in"
        >
          <div className="flex items-center gap-3 min-w-0">
            <span className="text-xl shrink-0">{getFileIcon(file)}</span>
            <div className="min-w-0">
              <p className="text-sm font-medium text-gray-800 truncate">{file.name}</p>
              <p className="text-xs text-gray-400">{formatFileSize(file.size)}</p>
            </div>
          </div>
          {!disabled && (
            <button
              onClick={(e) => { e.stopPropagation(); onRemove(index); }}
              className="text-red-400 hover:text-red-600 hover:bg-red-50 rounded-md px-2 py-1 text-lg transition-colors"
              title="Xóa"
            >
              ×
            </button>
          )}
        </div>
      ))}
    </div>
  );
}
