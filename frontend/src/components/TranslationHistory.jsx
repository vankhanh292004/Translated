import { useState, useEffect } from 'react';
import { getHistory, downloadFile } from '../api';

export default function TranslationHistoryPanel({ isOpen, onClose }) {
  const [history, setHistory] = useState([]);
  const [loading, setLoading] = useState(false);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);

  useEffect(() => {
    if (isOpen) {
      fetchHistory(0);
    }
  }, [isOpen]);

  const fetchHistory = async (pageNum) => {
    setLoading(true);
    try {
      const data = await getHistory(pageNum, 10);
      setHistory(data.content || []);
      setTotalPages(data.totalPages || 0);
      setPage(pageNum);
    } catch {
      setHistory([]);
    } finally {
      setLoading(false);
    }
  };

  const handleDownload = async (item) => {
    if (item.downloadUrl) {
      const fileName = item.downloadUrl.split('/').pop();
      try {
        await downloadFile(fileName);
      } catch {
        alert('File đã hết hạn hoặc không tồn tại');
      }
    }
  };

  const statusLabel = (status) => {
    switch (status) {
      case 'COMPLETED': return { text: 'Thành công', cls: 'bg-green-100 text-green-700' };
      case 'PROCESSING': return { text: 'Đang xử lý', cls: 'bg-yellow-100 text-yellow-700' };
      case 'ERROR': return { text: 'Lỗi', cls: 'bg-red-100 text-red-700' };
      default: return { text: status, cls: 'bg-gray-100 text-gray-700' };
    }
  };

  const formatDate = (dateStr) => {
    if (!dateStr) return '';
    const d = new Date(dateStr);
    return d.toLocaleDateString('vi-VN') + ' ' + d.toLocaleTimeString('vi-VN', { hour: '2-digit', minute: '2-digit' });
  };

  if (!isOpen) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 backdrop-blur-sm">
      <div className="bg-white rounded-2xl shadow-2xl w-full max-w-3xl mx-4 max-h-[80vh] flex flex-col overflow-hidden">
        {/* Header */}
        <div className="bg-gradient-to-r from-primary-500 to-primary-600 px-6 py-5 text-white flex justify-between items-center">
          <div>
            <h2 className="text-xl font-bold">Lịch sử dịch thuật</h2>
            <p className="text-sm text-white/80 mt-1">Xem lại các file đã dịch</p>
          </div>
          <button onClick={onClose} className="text-white/80 hover:text-white text-2xl leading-none">&times;</button>
        </div>

        {/* Content */}
        <div className="flex-1 overflow-y-auto p-6">
          {loading ? (
            <div className="text-center py-12 text-gray-500">Đang tải...</div>
          ) : history.length === 0 ? (
            <div className="text-center py-12 text-gray-400">
              <svg className="w-16 h-16 mx-auto mb-4 text-gray-300" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.5}
                  d="M9 12h6m-6 4h6m2 5H7a2 2 0 01-2-2V5a2 2 0 012-2h5.586a1 1 0 01.707.293l5.414 5.414a1 1 0 01.293.707V19a2 2 0 01-2 2z" />
              </svg>
              <p>Chưa có lịch sử dịch thuật</p>
            </div>
          ) : (
            <div className="space-y-3">
              {history.map((item) => {
                const st = statusLabel(item.status);
                return (
                  <div key={item.id} className="border border-gray-200 rounded-xl p-4 hover:shadow-md transition-shadow">
                    <div className="flex items-start justify-between gap-3">
                      <div className="flex-1 min-w-0">
                        <p className="font-medium text-gray-900 truncate">{item.originalFileName}</p>
                        <div className="flex items-center gap-3 mt-1 text-sm text-gray-500">
                          <span className="uppercase">{item.fileType}</span>
                          <span>•</span>
                          <span>{item.sourceLang} → {item.targetLang}</span>
                          <span>•</span>
                          <span>{formatDate(item.createdAt)}</span>
                        </div>
                        {item.errorMessage && (
                          <p className="text-sm text-red-600 mt-1">{item.errorMessage}</p>
                        )}
                        {item.expiresAt && item.status === 'COMPLETED' && (
                          <p className="text-xs text-gray-400 mt-1">
                            Hết hạn: {formatDate(item.expiresAt)}
                          </p>
                        )}
                      </div>
                      <div className="flex items-center gap-2 shrink-0">
                        <span className={`px-2.5 py-1 rounded-full text-xs font-medium ${st.cls}`}>
                          {st.text}
                        </span>
                        {item.downloadUrl && (
                          <button
                            onClick={() => handleDownload(item)}
                            className="px-3 py-1.5 bg-primary-500 text-white text-sm rounded-lg hover:bg-primary-600 transition-colors"
                          >
                            Tải về
                          </button>
                        )}
                      </div>
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </div>

        {/* Pagination */}
        {totalPages > 1 && (
          <div className="border-t border-gray-200 px-6 py-3 flex justify-center gap-2">
            <button
              onClick={() => fetchHistory(page - 1)}
              disabled={page === 0}
              className="px-3 py-1.5 text-sm rounded-lg border border-gray-300 hover:bg-gray-50 disabled:opacity-40"
            >
              Trước
            </button>
            <span className="px-3 py-1.5 text-sm text-gray-600">
              Trang {page + 1} / {totalPages}
            </span>
            <button
              onClick={() => fetchHistory(page + 1)}
              disabled={page >= totalPages - 1}
              className="px-3 py-1.5 text-sm rounded-lg border border-gray-300 hover:bg-gray-50 disabled:opacity-40"
            >
              Sau
            </button>
          </div>
        )}
      </div>
    </div>
  );
}
