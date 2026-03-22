# TranslateDoc - Hệ thống dịch tài liệu

## Kiến trúc

```
User → React Frontend → Spring Boot API → Translation Engine (Google/OpenAI) → Rebuilt File → Download
```

## Cấu trúc thư mục

```
translated/
├── backend/                          # Spring Boot Backend
│   ├── pom.xml
│   └── src/main/java/com/translatedoc/
│       ├── TranslateDocApplication.java
│       ├── config/
│       │   └── WebConfig.java        # CORS config
│       ├── controller/
│       │   └── TranslateController.java  # REST API
│       ├── dto/
│       │   ├── ExtractedContent.java
│       │   ├── TranslateRequest.java
│       │   └── TranslateResponse.java
│       └── service/
│           ├── DocxService.java          # Đọc/ghi Word (.docx)
│           ├── PdfService.java           # Đọc/ghi PDF
│           ├── TxtService.java           # Đọc/ghi TXT
│           ├── TranslationEngine.java    # Interface chung
│           ├── GoogleTranslateService.java  # Google Cloud Translation
│           ├── OpenAiTranslateService.java  # OpenAI GPT-4
│           └── FileTranslationService.java  # Điều phối chính
│
├── frontend/                         # React + Tailwind Frontend
│   ├── package.json
│   ├── vite.config.js
│   ├── tailwind.config.js
│   └── src/
│       ├── App.jsx                   # Component chính
│       ├── api.js                    # Gọi API backend
│       ├── constants.js              # Cấu hình ngôn ngữ, file types
│       └── components/
│           ├── Header.jsx
│           ├── Hero.jsx
│           ├── DropZone.jsx          # Kéo thả file
│           ├── FileList.jsx          # Danh sách file đã chọn
│           ├── LanguageSelector.jsx  # Chọn ngôn ngữ
│           ├── ProgressBar.jsx       # Tiến trình dịch
│           ├── DownloadArea.jsx      # Khu vực tải file đã dịch
│           ├── Features.jsx
│           ├── HowItWorks.jsx
│           └── Footer.jsx
│
└── tamplate/                         # Giao diện HTML tĩnh (prototype)
```

## Hướng dẫn chạy

### 1. Backend (Spring Boot)

```bash
cd backend

# Cấu hình API key trong src/main/resources/application.properties
# translate.google.api-key=YOUR_KEY   (nếu dùng Google)
# translate.openai.api-key=YOUR_KEY   (nếu dùng OpenAI)

# Chạy
mvn spring-boot:run
# Server chạy tại http://localhost:8080
```

### 2. Frontend (React)

```bash
cd frontend
npm install
npm run dev
# Mở http://localhost:3000
```

### 3. Cả hai cùng lúc
- Backend: `http://localhost:8080` (API)
- Frontend: `http://localhost:3000` (tự proxy `/api` sang `8080`)

## API Endpoints

| Method | URL | Mô tả |
|--------|-----|--------|
| `POST` | `/api/translate` | Upload file + dịch. Body: `multipart/form-data` (file, sourceLang, targetLang) |
| `GET` | `/api/download/{fileName}` | Tải file đã dịch |
| `GET` | `/api/health` | Kiểm tra server |

## Chọn Translation Engine

Trong `application.properties`:

```properties
# Dùng Google Translate (mặc định)
translate.engine=google
translate.google.api-key=YOUR_KEY

# HOẶC dùng OpenAI GPT-4
translate.engine=openai
translate.openai.api-key=YOUR_KEY
translate.openai.model=gpt-4
```

## Luồng xử lý

1. **Upload**: User chọn file (PDF/DOCX/TXT) + ngôn ngữ nguồn/đích
2. **Extract**: Backend trích xuất text từng đoạn (giữ metadata: bold, italic, fontSize)
3. **Translate**: Gửi text qua Google/OpenAI API (chia batch nếu quá dài)
4. **Rebuild**: Tạo file mới với nội dung đã dịch, giữ nguyên định dạng
5. **Download**: Trả link tải file đã dịch

## Thư viện chính

| Thư viện | Mục đích |
|----------|----------|
| Apache POI 5.2.5 | Đọc/ghi Word (.docx) |
| Apache PDFBox 3.0.2 | Đọc/ghi PDF |
| Google Cloud Translate 2.37.0 | API dịch Google |
| React 18 + Vite 5 | Frontend SPA |
| Tailwind CSS 3.4 | UI styling |
| Axios | HTTP client |
