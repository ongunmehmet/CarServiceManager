import { api } from "./client";
import type {
  CarResponse,
  CreateCarRequest,
  PagedResponse,
  UpdateCarRequest,
} from "./types";

export async function listCars(page = 0, size = 100): Promise<PagedResponse<CarResponse>> {
  const res = await api.get<PagedResponse<CarResponse>>("/cars", {
    params: { page, size, sort: "createdAt,desc" },
  });
  return res.data;
}

export async function createCar(body: CreateCarRequest): Promise<CarResponse> {
  const res = await api.post<CarResponse>("/cars", body);
  return res.data;
}

export async function updateCar(id: number, body: UpdateCarRequest): Promise<CarResponse> {
  const res = await api.put<CarResponse>(`/cars/${id}`, body);
  return res.data;
}
