import axios from 'axios'

const apiBaseUrl = import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8082'

export const api = axios.create({
  baseURL: apiBaseUrl,
  timeout: 15000,
  headers: { 'Content-Type': 'application/json' },
})

export interface ApiError {
  code: string
  message: string
  traceId: string
}

export function errorMessage(error: unknown): string {
  const maybe = error as { response?: { data?: ApiError } }
  return maybe?.response?.data?.message ?? `The interest engine is unreachable. Check that the API is running at ${apiBaseUrl}.`
}
