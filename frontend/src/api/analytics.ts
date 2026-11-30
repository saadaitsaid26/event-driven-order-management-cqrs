import { apiFetch } from "@/lib/api-client";
import type { OrderWindow } from "@/types/api";

export function getAnalyticsWindows(limit = 20) {
  return apiFetch<OrderWindow[]>(
    `/api/analytics/orders/windows?limit=${encodeURIComponent(String(limit))}`
  );
}

export function getLatestAnalyticsWindow() {
  return apiFetch<OrderWindow>("/api/analytics/orders/latest");
}
