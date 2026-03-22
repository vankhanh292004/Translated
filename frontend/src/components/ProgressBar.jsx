export default function ProgressBar({ progress }) {
  return (
    <div className="mt-5">
      <div className="h-2 bg-gray-200 rounded-full overflow-hidden">
        <div
          className="h-full bg-gradient-to-r from-primary-500 to-primary-600 rounded-full transition-all duration-500 ease-out"
          style={{ width: `${progress}%` }}
        />
      </div>
      <p className="text-center text-sm text-gray-500 mt-2 font-medium">
        {progress < 100 ? `Đang dịch... ${progress}%` : 'Hoàn tất! Đang chuẩn bị file...'}
      </p>
    </div>
  );
}
