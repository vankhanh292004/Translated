import { LANGUAGES, TARGET_LANGUAGES } from '../constants';

export default function LanguageSelector({
  sourceLang, targetLang,
  onSourceChange, onTargetChange,
  onSwap, onTranslate, disabled
}) {
  return (
    <div className="mt-5">
      <div className="flex items-end gap-3 mb-4">
        {/* Source Language */}
        <div className="flex-1">
          <label className="block text-xs font-semibold text-gray-500 mb-1.5">Ngôn ngữ nguồn</label>
          <select
            value={sourceLang}
            onChange={(e) => onSourceChange(e.target.value)}
            disabled={disabled}
            className="w-full px-3 py-2.5 border-2 border-gray-200 rounded-lg text-sm bg-white focus:border-primary-500 focus:outline-none transition-colors disabled:opacity-50"
          >
            {LANGUAGES.map((lang) => (
              <option key={lang.code} value={lang.code}>
                {lang.flag} {lang.name}
              </option>
            ))}
          </select>
        </div>

        {/* Swap Button */}
        <button
          onClick={onSwap}
          disabled={disabled || sourceLang === 'auto'}
          className="w-10 h-10 border-2 border-gray-200 rounded-lg bg-white text-primary-500 text-lg hover:bg-primary-50 hover:border-primary-500 transition-all disabled:opacity-30 shrink-0"
          title="Hoán đổi ngôn ngữ"
        >
          ⇄
        </button>

        {/* Target Language */}
        <div className="flex-1">
          <label className="block text-xs font-semibold text-gray-500 mb-1.5">Ngôn ngữ đích</label>
          <select
            value={targetLang}
            onChange={(e) => onTargetChange(e.target.value)}
            disabled={disabled}
            className="w-full px-3 py-2.5 border-2 border-gray-200 rounded-lg text-sm bg-white focus:border-primary-500 focus:outline-none transition-colors disabled:opacity-50"
          >
            {TARGET_LANGUAGES.map((lang) => (
              <option key={lang.code} value={lang.code}>
                {lang.flag} {lang.name}
              </option>
            ))}
          </select>
        </div>
      </div>

      {/* Translate Button */}
      <button
        onClick={onTranslate}
        disabled={disabled}
        className="w-full py-3.5 bg-gradient-to-r from-primary-500 to-primary-600 text-white text-base font-bold rounded-xl flex items-center justify-center gap-2 hover:shadow-lg hover:shadow-blue-200 hover:-translate-y-0.5 transition-all disabled:opacity-50 disabled:cursor-not-allowed disabled:transform-none disabled:shadow-none"
      >
        <span>🌐</span> BẮT ĐẦU DỊCH
      </button>
    </div>
  );
}
