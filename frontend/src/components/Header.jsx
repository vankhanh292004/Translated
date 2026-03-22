import { useState } from 'react';
import { useAuth } from '../context/AuthContext';
import AuthModal from './AuthModal';
import TranslationHistory from './TranslationHistory';

export default function Header() {
  const { user, logout } = useAuth();
  const [showAuth, setShowAuth] = useState(false);
  const [showHistory, setShowHistory] = useState(false);

  return (
    <>
      <header className="bg-white/80 backdrop-blur-md border-b border-gray-100 sticky top-0 z-50">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 h-16 flex items-center justify-between">
          <div className="flex items-center gap-3">
            <svg className="w-8 h-6" viewBox="0 0 40 30" fill="none">
              <path d="M2 22L12 6L22 22" stroke="#FF3B30" strokeWidth="4" strokeLinecap="round" strokeLinejoin="round"/>
              <path d="M18 22L28 6L38 22" stroke="#FF3B30" strokeWidth="4" strokeLinecap="round" strokeLinejoin="round"/>
            </svg>
            <span className="text-xl font-extrabold text-gray-900">TranslateDoc</span>
          </div>

          <div className="flex items-center gap-4">
            <nav className="hidden sm:flex gap-8">
              <a href="#features" className="text-sm font-medium text-gray-500 hover:text-primary-500 transition-colors">Tính năng</a>
              <a href="#how-it-works" className="text-sm font-medium text-gray-500 hover:text-primary-500 transition-colors">Cách hoạt động</a>
            </nav>

            {user ? (
              <div className="flex items-center gap-3">
                <button
                  onClick={() => setShowHistory(true)}
                  className="text-sm font-medium text-gray-600 hover:text-primary-500 transition-colors flex items-center gap-1"
                >
                  <svg className="w-4 h-4" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                    <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2}
                      d="M12 8v4l3 3m6-3a9 9 0 11-18 0 9 9 0 0118 0z" />
                  </svg>
                  Lịch sử
                </button>
                <div className="flex items-center gap-2 pl-3 border-l border-gray-200">
                  <div className="w-8 h-8 bg-primary-500 rounded-full flex items-center justify-center text-white text-sm font-bold">
                    {user.fullName?.charAt(0)?.toUpperCase() || 'U'}
                  </div>
                  <span className="text-sm font-medium text-gray-700 hidden sm:block">{user.fullName}</span>
                  <button
                    onClick={logout}
                    className="text-sm text-gray-400 hover:text-red-500 transition-colors ml-1"
                    title="Đăng xuất"
                  >
                    <svg className="w-5 h-5" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2}
                        d="M17 16l4-4m0 0l-4-4m4 4H7m6 4v1a3 3 0 01-3 3H6a3 3 0 01-3-3V7a3 3 0 013-3h4a3 3 0 013 3v1" />
                    </svg>
                  </button>
                </div>
              </div>
            ) : (
              <button
                onClick={() => setShowAuth(true)}
                className="px-4 py-2 bg-primary-500 text-white text-sm font-semibold rounded-lg hover:bg-primary-600 transition-colors"
              >
                Đăng nhập
              </button>
            )}
          </div>
        </div>
      </header>

      <AuthModal isOpen={showAuth} onClose={() => setShowAuth(false)} />
      <TranslationHistory isOpen={showHistory} onClose={() => setShowHistory(false)} />
    </>
  );
}
