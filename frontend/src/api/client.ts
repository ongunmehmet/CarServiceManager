import axios, { AxiosError } from "axios";
import type { ProblemDetail } from "./types";

const baseURL = import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8080/api";

export const api = axios.create({
  baseURL,
  headers: { "Content-Type": "application/json" },
});


export class ApiError extends Error {
  status: number;
  problem?: ProblemDetail;

  constructor(message: string, status: number, problem?: ProblemDetail) {
    super(message);
    this.name = "ApiError";
    this.status = status;
    this.problem = problem;
  }
}

api.interceptors.response.use(
  (response) => response,
  (error: AxiosError<ProblemDetail>) => {
    if (error.response) {
      const problem = error.response.data;
      const message =
        problem?.detail ||
        problem?.title ||
        `İstek başarısız (HTTP ${error.response.status})`;
      return Promise.reject(new ApiError(message, error.response.status, problem));
    }

    return Promise.reject(
      new ApiError("Sunucuya ulaşılamadı. Backend çalışıyor mu?", 0)
    );
  }
);
