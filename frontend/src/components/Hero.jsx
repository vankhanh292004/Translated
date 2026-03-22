export default function Hero() {
  return (
    <div>
      <h1 className="text-4xl sm:text-5xl font-extrabold text-gray-900 leading-tight mb-5">
        Chuyển đổi ngôn ngữ<br />tài liệu chuyên nghiệp
      </h1>
      <p className="text-lg text-gray-500 mb-8 max-w-md">
        Dịch tài liệu sang hơn 130 ngôn ngữ một cách dễ dàng, nhanh chóng và chính xác
      </p>
      <ul className="space-y-3">
        {[
          'Giữ nguyên định dạng gốc của tài liệu',
          'Dịch nhanh và chính xác bằng AI',
          'Hỗ trợ PDF, DOCX và TXT',
          'Dịch nhiều file cùng lúc',
        ].map((text) => (
          <li key={text} className="flex items-center gap-3 text-gray-600">
            <span className="w-6 h-6 rounded-full bg-primary-500 text-white flex items-center justify-center text-xs font-bold shrink-0">
              ✓
            </span>
            {text}
          </li>
        ))}
      </ul>
    </div>
  );
}
