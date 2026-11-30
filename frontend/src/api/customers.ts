import { apiFetch } from "@/lib/api-client";
import type {
  Customer,
  CustomerCommandResponse,
  CustomerPayload,
} from "@/types/api";

export function listCustomers(params?: { active?: boolean; search?: string }) {
  const qs = new URLSearchParams();
  if (params?.active !== undefined) qs.set("active", String(params.active));
  if (params?.search?.trim()) qs.set("search", params.search.trim());
  const suffix = qs.toString() ? `?${qs.toString()}` : "";
  return apiFetch<Customer[]>(`/api/customers${suffix}`);
}

export function getCustomer(customerId: string) {
  return apiFetch<Customer>(`/api/customers/${encodeURIComponent(customerId)}`);
}

export function createCustomer(payload: CustomerPayload) {
  return apiFetch<CustomerCommandResponse>("/api/customers", {
    method: "POST",
    body: JSON.stringify(payload),
  });
}

export function updateCustomer(customerId: string, payload: CustomerPayload) {
  return apiFetch<CustomerCommandResponse>(
    `/api/customers/${encodeURIComponent(customerId)}`,
    {
      method: "PUT",
      body: JSON.stringify(payload),
    }
  );
}

export function deactivateCustomer(customerId: string) {
  return apiFetch<CustomerCommandResponse>(
    `/api/customers/${encodeURIComponent(customerId)}`,
    {
      method: "DELETE",
    }
  );
}
