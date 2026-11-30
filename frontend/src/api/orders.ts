import { apiFetch } from "@/lib/api-client";
import type {
  CreateOrderPayload,
  OrderCommandResponse,
  OrderDetail,
  OrderHistoryItem,
  OrderLineRequest,
  OrderStatus,
  OrderSummary,
} from "@/types/api";

export function listOrders(params?: { customerId?: string; status?: OrderStatus }) {
  const qs = new URLSearchParams();
  if (params?.customerId) qs.set("customerId", params.customerId);
  if (params?.status) qs.set("status", params.status);
  const suffix = qs.toString() ? `?${qs.toString()}` : "";
  return apiFetch<OrderSummary[]>(`/api/orders${suffix}`);
}

export function getOrder(orderId: string) {
  return apiFetch<OrderDetail>(`/api/orders/${encodeURIComponent(orderId)}`);
}

export function getOrderHistory(orderId: string) {
  return apiFetch<OrderHistoryItem[]>(
    `/api/orders/${encodeURIComponent(orderId)}/history`
  );
}

export function createOrder(payload: CreateOrderPayload) {
  return apiFetch<OrderCommandResponse>("/api/orders", {
    method: "POST",
    body: JSON.stringify(payload),
  });
}

export function addOrderLine(orderId: string, payload: OrderLineRequest) {
  return apiFetch<OrderCommandResponse>(
    `/api/orders/${encodeURIComponent(orderId)}/lines`,
    {
      method: "POST",
      body: JSON.stringify(payload),
    }
  );
}

export function activateOrder(orderId: string) {
  return apiFetch<OrderCommandResponse>(
    `/api/orders/${encodeURIComponent(orderId)}/activate`,
    { method: "POST" }
  );
}

export function abandonOrder(orderId: string, reason?: string) {
  return apiFetch<OrderCommandResponse>(
    `/api/orders/${encodeURIComponent(orderId)}/abandon`,
    {
      method: "POST",
      body: JSON.stringify({ reason: reason || undefined }),
    }
  );
}

export function prepareOrder(orderId: string) {
  return apiFetch<OrderCommandResponse>(
    `/api/orders/${encodeURIComponent(orderId)}/prepare`,
    { method: "POST" }
  );
}

export function shipOrder(orderId: string) {
  return apiFetch<OrderCommandResponse>(
    `/api/orders/${encodeURIComponent(orderId)}/ship`,
    { method: "POST" }
  );
}

export function deliverOrder(orderId: string) {
  return apiFetch<OrderCommandResponse>(
    `/api/orders/${encodeURIComponent(orderId)}/deliver`,
    { method: "POST" }
  );
}
