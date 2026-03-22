const features = [
  { icon: '🤖', title: 'Dịch bằng AI', desc: 'Công nghệ AI tiên tiến đảm bảo bản dịch tự nhiên, chính xác và phù hợp ngữ cảnh' },
  { icon: '📄', title: 'Giữ nguyên bố cục', desc: 'Bản dịch giữ nguyên định dạng, hình ảnh, bảng biểu và bố cục tài liệu gốc' },
  { icon: '⚡', title: 'Tốc độ nhanh', desc: 'Dịch tài liệu trong vài giây, không cần chờ đợi lâu' },
  { icon: '🔒', title: 'Bảo mật tuyệt đối', desc: 'Tài liệu được mã hóa và tự động xóa sau khi dịch xong' },
  { icon: '🌍', title: '130+ ngôn ngữ', desc: 'Hỗ trợ dịch sang hơn 130 ngôn ngữ trên toàn thế giới' },
  { icon: '📁', title: 'Nhiều định dạng', desc: 'Hỗ trợ PDF, Word, Text và nhiều định dạng khác' },
];

export default function Features() {
  return (
    <section id="features" className="py-20 bg-white">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <h2 className="text-3xl sm:text-4xl font-extrabold text-gray-900 text-center mb-14">
          Tại sao chọn TranslateDoc?
        </h2>
        <div className="grid sm:grid-cols-2 lg:grid-cols-3 gap-6">
          {features.map((f) => (
            <div
              key={f.title}
              className="bg-gray-50/80 border border-gray-100 rounded-2xl p-7 text-center hover:-translate-y-1 hover:shadow-lg hover:shadow-blue-50 transition-all"
            >
              <div className="text-4xl mb-4">{f.icon}</div>
              <h3 className="text-lg font-bold text-gray-900 mb-2">{f.title}</h3>
              <p className="text-sm text-gray-500 leading-relaxed">{f.desc}</p>
            </div>
          ))}
        </div>
      </div>
    </section>
  );
}
