import { api } from "./client";
import type {
  CreateServiceRequest,
  PagedResponse,
  ServiceResponse,
  ServiceStatus,
  UpdateServiceRequest,
} from "./types";

export interface ServiceFilter {
  carId?: number;
  status?: ServiceStatus;
  title?: string;
}

export async function listServices(
  filter: ServiceFilter = {},
  page = 0,
  size = 100
): Promise<PagedResponse<ServiceResponse>> {
  const res = await api.get<PagedResponse<ServiceResponse>>("/services", {

    params: {
      carId: filter.carId,
      status: filter.status,
      title: filter.title,
      page,
      size,
      sort: "createdAt,desc",
    },
  });
  return res.data;
}

export async function createService(body: CreateServiceRequest): Promise<ServiceResponse> {
  const res = await api.post<ServiceResponse>("/services", body);
  return res.data;
}

export async function updateService(
  id: number,
  body: UpdateServiceRequest
): Promise<ServiceResponse> {
  const res = await api.put<ServiceResponse>(`/services/${id}`, body);
  return res.data;
}
