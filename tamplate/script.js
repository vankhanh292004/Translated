// ===== DOM Elements =====
const dropzone = document.getElementById('dropzone');
const fileInput = document.getElementById('fileInput');
const fileList = document.getElementById('fileList');
const langSelect = document.getElementById('langSelect');
const translateBtn = document.getElementById('translateBtn');
const swapLang = document.getElementById('swapLang');
const sourceLang = document.getElementById('sourceLang');
const targetLang = document.getElementById('targetLang');
const progressArea = document.getElementById('progressArea');
const progressFill = document.getElementById('progressFill');
const progressText = document.getElementById('progressText');

const downloadArea = document.getElementById('downloadArea');
const downloadList = document.getElementById('downloadList');
const downloadAllBtn = document.getElementById('downloadAllBtn');
const translateAgainBtn = document.getElementById('translateAgainBtn');

let uploadedFiles = [];

// ===== File type icons =====
const fileIcons = {
    'application/pdf': '📕',
    'application/vnd.openxmlformats-officedocument.wordprocessingml.document': '📘',
    'application/vnd.openxmlformats-officedocument.presentationml.presentation': '📙',
    'text/plain': '📄',
};

function getFileIcon(file) {
    return fileIcons[file.type] || '📄';
}

function formatFileSize(bytes) {
    if (bytes < 1024) return bytes + ' B';
    if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB';
    return (bytes / (1024 * 1024)).toFixed(1) + ' MB';
}

// ===== Drag & Drop =====
dropzone.addEventListener('dragover', (e) => {
    e.preventDefault();
    dropzone.classList.add('dragover');
});

dropzone.addEventListener('dragleave', () => {
    dropzone.classList.remove('dragover');
});

dropzone.addEventListener('drop', (e) => {
    e.preventDefault();
    dropzone.classList.remove('dragover');
    handleFiles(e.dataTransfer.files);
});

dropzone.addEventListener('click', () => {
    fileInput.click();
});

fileInput.addEventListener('change', () => {
    handleFiles(fileInput.files);
    fileInput.value = '';
});

// ===== Handle Files =====
const MAX_FILE_SIZE = 20 * 1024 * 1024; // 20MB
const ALLOWED_TYPES = [
    'application/pdf',
    'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
    'application/vnd.openxmlformats-officedocument.presentationml.presentation',
    'text/plain',
];

function handleFiles(files) {
    for (const file of files) {
        if (!ALLOWED_TYPES.includes(file.type)) {
            alert(`"${file.name}" không được hỗ trợ. Vui lòng chọn PDF, DOCX, PPTX hoặc TXT.`);
            continue;
        }
        if (file.size > MAX_FILE_SIZE) {
            alert(`"${file.name}" vượt quá 20MB.`);
            continue;
        }
        if (uploadedFiles.some(f => f.name === file.name && f.size === file.size)) {
            continue; // skip duplicate
        }
        uploadedFiles.push(file);
    }
    renderFileList();
    updateLangVisibility();
}

function renderFileList() {
    fileList.innerHTML = '';
    uploadedFiles.forEach((file, index) => {
        const item = document.createElement('div');
        item.className = 'file-item';
        item.innerHTML = `
            <div class="file-item-info">
                <span class="file-item-icon">${getFileIcon(file)}</span>
                <div>
                    <div class="file-item-name">${escapeHtml(file.name)}</div>
                    <div class="file-item-size">${formatFileSize(file.size)}</div>
                </div>
            </div>
            <button class="file-item-remove" data-index="${index}" title="Xóa">&times;</button>
        `;
        fileList.appendChild(item);
    });

    // Attach remove handlers
    fileList.querySelectorAll('.file-item-remove').forEach(btn => {
        btn.addEventListener('click', (e) => {
            const idx = parseInt(e.currentTarget.dataset.index, 10);
            uploadedFiles.splice(idx, 1);
            renderFileList();
            updateLangVisibility();
        });
    });
}

function escapeHtml(text) {
    const div = document.createElement('div');
    div.textContent = text;
    return div.innerHTML;
}

function updateLangVisibility() {
    if (uploadedFiles.length > 0) {
        langSelect.classList.add('show');
    } else {
        langSelect.classList.remove('show');
        progressArea.classList.remove('show');
    }
}

// ===== Swap Languages =====
swapLang.addEventListener('click', () => {
    const srcVal = sourceLang.value;
    const tgtVal = targetLang.value;
    if (srcVal === 'auto') return; // can't swap auto
    sourceLang.value = tgtVal;
    targetLang.value = srcVal;
});

// ===== Translate (simulated) =====
translateBtn.addEventListener('click', () => {
    if (uploadedFiles.length === 0) return;

    const src = sourceLang.value;
    const tgt = targetLang.value;
    if (src === tgt) {
        alert('Ngôn ngữ nguồn và ngôn ngữ đích phải khác nhau.');
        return;
    }

    translateBtn.disabled = true;
    downloadArea.classList.remove('show');
    progressArea.classList.add('show');
    progressFill.style.width = '0%';
    progressText.textContent = 'Đang dịch... 0%';

    let progress = 0;
    const interval = setInterval(() => {
        progress += Math.random() * 12 + 3;
        if (progress >= 100) {
            progress = 100;
            clearInterval(interval);
            progressFill.style.width = '100%';
            progressText.textContent = 'Hoàn tất! Đang chuẩn bị file...';
            setTimeout(() => {
                translateBtn.disabled = false;
                progressArea.classList.remove('show');
                showDownloadArea(tgt);
            }, 1000);
        } else {
            progressFill.style.width = Math.round(progress) + '%';
            progressText.textContent = `Đang dịch... ${Math.round(progress)}%`;
        }
    }, 300);
});

// ===== Download Area =====
const langNames = {
    auto: 'Auto', vi: 'Tiếng Việt', en: 'English', zh: 'Chinese',
    ja: 'Japanese', ko: 'Korean', fr: 'Français', de: 'Deutsch',
    es: 'Español', pt: 'Português', ru: 'Русский', th: 'Thai', ar: 'Arabic'
};

function showDownloadArea(targetLangCode) {
    downloadList.innerHTML = '';
    uploadedFiles.forEach((file, index) => {
        const ext = file.name.substring(file.name.lastIndexOf('.'));
        const baseName = file.name.substring(0, file.name.lastIndexOf('.'));
        const translatedName = `${baseName}_${targetLangCode}${ext}`;

        const item = document.createElement('div');
        item.className = 'download-item';
        item.innerHTML = `
            <div class="download-item-info">
                <span class="download-item-icon">${getFileIcon(file)}</span>
                <div>
                    <div class="download-item-name">${escapeHtml(translatedName)}</div>
                    <div class="download-item-meta">${formatFileSize(file.size)} · ${langNames[targetLangCode] || targetLangCode}</div>
                </div>
            </div>
            <button class="download-item-btn" data-index="${index}" data-name="${escapeHtml(translatedName)}">
                ⬇ Tải về
            </button>
        `;
        downloadList.appendChild(item);
    });

    // Individual download buttons
    downloadList.querySelectorAll('.download-item-btn').forEach(btn => {
        btn.addEventListener('click', () => {
            const idx = parseInt(btn.dataset.index, 10);
            simulateDownload(uploadedFiles[idx], btn.dataset.name);
        });
    });

    downloadArea.classList.add('show');
}

function simulateDownload(originalFile, fileName) {
    // In a real app, this would download the translated file from the server.
    // Here we simulate by downloading the original file with the new name.
    const blob = new Blob([originalFile], { type: originalFile.type });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = fileName;
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
    URL.revokeObjectURL(url);
}

// Download all
downloadAllBtn.addEventListener('click', () => {
    const tgt = targetLang.value;
    uploadedFiles.forEach((file) => {
        const ext = file.name.substring(file.name.lastIndexOf('.'));
        const baseName = file.name.substring(0, file.name.lastIndexOf('.'));
        const translatedName = `${baseName}_${tgt}${ext}`;
        simulateDownload(file, translatedName);
    });
});

// Translate again
translateAgainBtn.addEventListener('click', () => {
    uploadedFiles = [];
    renderFileList();
    updateLangVisibility();
    downloadArea.classList.remove('show');
    progressArea.classList.remove('show');
});

// ===== Smooth scroll for nav links =====
document.querySelectorAll('.nav-link').forEach(link => {
    link.addEventListener('click', (e) => {
        const href = link.getAttribute('href');
        if (href.startsWith('#')) {
            e.preventDefault();
            const target = document.querySelector(href);
            if (target) {
                target.scrollIntoView({ behavior: 'smooth' });
            }
        }
    });
});
