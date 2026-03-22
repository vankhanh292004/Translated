import axios from 'axios';

const API_BASE = '/api';

/** Get stored JWT token */
const getToken = () => localStorage.getItem('token');

/** Set auth header if token exists */
const authHeader = () => {
  const token = getToken();
  return token ? { Authorization: `Bearer ${token}` } : {};
};

// ===== Auth APIs =====

export const register = async (username, email, password, fullName) => {
  const response = await axios.post(`${API_BASE}/auth/register`, {
    username, email, password, fullName,
  });
  return response.data;
};

export const login = async (username, password) => {
  const response = await axios.post(`${API_BASE}/auth/login`, { username, password });
  return response.data;
};

export const getMe = async () => {
  const response = await axios.get(`${API_BASE}/auth/me`, { headers: authHeader() });
  return response.data;
};

export const saveToken = (token) => localStorage.setItem('token', token);
export const removeToken = () => localStorage.removeItem('token');

// ===== Translate APIs =====

export const translateFile = async (file, sourceLang, targetLang, onProgress) => {
  const formData = new FormData();
  formData.append('file', file);
  formData.append('sourceLang', sourceLang);
  formData.append('targetLang', targetLang);

  const response = await axios.post(`${API_BASE}/translate`, formData, {
    headers: { 'Content-Type': 'multipart/form-data', ...authHeader() },
    onUploadProgress: (progressEvent) => {
      if (onProgress && progressEvent.total) {
        const percent = Math.round((progressEvent.loaded * 100) / progressEvent.total);
        onProgress(percent);
      }
    },
  });

  return response.data;
};

export const getDownloadUrl = (fileName) => {
  return `${API_BASE}/download/${encodeURIComponent(fileName)}`;
};

export const downloadFile = async (fileName) => {
  const response = await axios.get(`${API_BASE}/download/${encodeURIComponent(fileName)}`, {
    responseType: 'blob',
    headers: authHeader(),
  });

  const blob = new Blob([response.data]);
  const url = window.URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;

  const contentDisposition = response.headers['content-disposition'];
  let downloadName = fileName;
  if (contentDisposition) {
    const match = contentDisposition.match(/filename="?(.+?)"?$/);
    if (match) downloadName = match[1];
  }

  a.download = downloadName;
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
  window.URL.revokeObjectURL(url);
};

// ===== Preview API =====

export const previewFile = async (file) => {
  const formData = new FormData();
  formData.append('file', file);

  const response = await axios.post(`${API_BASE}/preview`, formData, {
    headers: { 'Content-Type': 'multipart/form-data', ...authHeader() },
  });
  return response.data;
};

// ===== History API =====

export const getHistory = async (page = 0, size = 20) => {
  const response = await axios.get(`${API_BASE}/history`, {
    params: { page, size },
    headers: authHeader(),
  });
  return response.data;
};

export const checkHealth = async () => {
  const response = await axios.get(`${API_BASE}/health`);
  return response.data;
};
