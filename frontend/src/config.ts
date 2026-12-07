// URL base del backend (Spring Boot). Se configura en frontend/.env
export const API_URL: string =
  import.meta.env.VITE_API_URL ?? 'http://localhost:8080'
