import axios, { AxiosError, type InternalAxiosRequestConfig } from "axios";
import { useAuthStore } from "../../stores/authStore";

const preserveSnowflakeIds = (source: string): string => {
  let output = "";
  let inString = false;
  let escaped = false;

  for (let index = 0; index < source.length; index += 1) {
    const character = source[index];
    if (inString) {
      output += character;
      if (escaped) {
        escaped = false;
      } else if (character === "\\") {
        escaped = true;
      } else if (character === '"') {
        inString = false;
      }
      continue;
    }

    if (character === '"') {
      inString = true;
      output += character;
      continue;
    }

    if (character === "-" || (character >= "0" && character <= "9")) {
      let end = index + 1;
      while (end < source.length && /[0-9.eE+-]/.test(source[end])) {
        end += 1;
      }
      const token = source.slice(index, end);
      if (/^-?\d{16,}$/.test(token) && BigInt(token) > BigInt(Number.MAX_SAFE_INTEGER)) {
        output += JSON.stringify(token);
      } else {
        output += token;
      }
      index = end - 1;
      continue;
    }
    output += character;
  }

  return output;
};

export const http = axios.create({
  baseURL: "/api",
  headers: { "Content-Type": "application/json" },
  transformResponse: [
    (data: unknown): unknown => {
      if (typeof data !== "string" || data.length === 0) {
        return data;
      }
      try {
        return JSON.parse(preserveSnowflakeIds(data)) as unknown;
      } catch {
        return data;
      }
    },
  ],
});

http.interceptors.request.use((config: InternalAxiosRequestConfig) => {
  const token = useAuthStore.getState().token;
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

http.interceptors.response.use(
  (response) => response,
  (error: AxiosError) => {
    const isAuthRequest = error.config?.url?.startsWith("/auth/");
    if (error.response?.status === 401 && !isAuthRequest) {
      useAuthStore.getState().logout();
      if (window.location.pathname !== "/login") {
        window.location.assign("/login");
      }
    }
    return Promise.reject(error);
  },
);

export const errorMessage = (error: unknown): string => {
  if (axios.isAxiosError(error)) {
    const problem = error.response?.data as { detail?: string; title?: string } | undefined;
    return problem?.detail ?? problem?.title ?? error.message;
  }
  return error instanceof Error ? error.message : "Đã xảy ra lỗi không xác định.";
};
