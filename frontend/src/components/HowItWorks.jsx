const steps = [
  { num: '1', title: 'Tải file lên', desc: 'Kéo thả hoặc chọn tài liệu cần dịch' },
  { num: '2', title: 'Chọn ngôn ngữ', desc: 'Chọn ngôn ngữ nguồn và ngôn ngữ đích' },
  { num: '3', title: 'Tải bản dịch', desc: 'Nhận file đã dịch với bố cục nguyên bản' },
];

export default function HowItWorks() {
  return (
    <section id="how-it-works" className="py-20 bg-gradient-to-b from-blue-50 to-white">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <h2 className="text-3xl sm:text-4xl font-extrabold text-gray-900 text-center mb-14">
          Cách hoạt động
        </h2>
        <div className="flex flex-col sm:flex-row items-center justify-center gap-6">
          {steps.map((step, i) => (
            <div key={step.num} className="flex items-center gap-6">
              <div className="text-center flex-1 max-w-[220px]">
                <div className="w-14 h-14 rounded-full bg-gradient-to-br from-primary-500 to-primary-600 text-white text-2xl font-extrabold flex items-center justify-center mx-auto mb-4 shadow-lg shadow-blue-200">
                  {step.num}
                </div>
                <h3 className="text-lg font-bold text-gray-900 mb-2">{step.title}</h3>
                <p className="text-sm text-gray-500">{step.desc}</p>
              </div>
              {i < steps.length - 1 && (
                <span className="text-3xl text-gray-300 hidden sm:block">→</span>
              )}
            </div>
          ))}
        </div>
      </div>
    </section>
  );
}
