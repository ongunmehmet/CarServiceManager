
export type ServiceStatus = "PENDING" | "IN_PROGRESS" | "DONE";

export interface CarResponse {
  id: number;
  licensePlate: string;
  brand: string;
  model: string;
  createdAt: string;
}

export interface ServiceResponse {
  id: number;
  title: string;
  description: string | null;
  status: ServiceStatus;
  carId: number;
  carLicensePlate: string;
  createdAt: string;
  version: number;
  allowedNextStatuses: ServiceStatus[];
}


export interface PagedResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}

export interface CreateCarRequest {
  licensePlate: string;
  brand: string;
  model: string;
}

export type UpdateCarRequest = CreateCarRequest;

export interface CreateServiceRequest {
  title: string;
  description?: string;
  carId: number;
}

export interface UpdateServiceRequest {
  title?: string;
  description?: string;
  status?: ServiceStatus;
  version: number;
}


export interface ProblemDetail {
  type?: string;
  title?: string;
  status: number;
  detail?: string;
  instance?: string;

  [key: string]: unknown;
}
