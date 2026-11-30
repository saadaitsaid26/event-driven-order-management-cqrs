import { apiFetch } from "@/lib/api-client";
import type {
  AdjustStockPayload,
  Category,
  CategoryPayload,
  ChangeProductStatusPayload,
  CreateProductPayload,
  InventoryCommandResponse,
  Product,
  ProductStatus,
  UpdateProductPayload,
} from "@/types/api";

export function listCategories() {
  return apiFetch<Category[]>("/api/inventory/categories");
}

export function createCategory(payload: CategoryPayload) {
  return apiFetch<InventoryCommandResponse>("/api/inventory/categories", {
    method: "POST",
    body: JSON.stringify(payload),
  });
}

export function updateCategory(categoryId: string, payload: CategoryPayload) {
  return apiFetch<InventoryCommandResponse>(
    `/api/inventory/categories/${encodeURIComponent(categoryId)}`,
    {
      method: "PUT",
      body: JSON.stringify(payload),
    }
  );
}

export function listProducts(params?: {
  categoryId?: string;
  status?: ProductStatus;
  search?: string;
}) {
  const qs = new URLSearchParams();
  if (params?.categoryId) qs.set("categoryId", params.categoryId);
  if (params?.status) qs.set("status", params.status);
  if (params?.search?.trim()) qs.set("search", params.search.trim());
  const suffix = qs.toString() ? `?${qs.toString()}` : "";
  return apiFetch<Product[]>(`/api/inventory/products${suffix}`);
}

export function getProduct(productId: string) {
  return apiFetch<Product>(
    `/api/inventory/products/${encodeURIComponent(productId)}`
  );
}

export function createProduct(payload: CreateProductPayload) {
  return apiFetch<InventoryCommandResponse>("/api/inventory/products", {
    method: "POST",
    body: JSON.stringify(payload),
  });
}

export function updateProduct(productId: string, payload: UpdateProductPayload) {
  return apiFetch<InventoryCommandResponse>(
    `/api/inventory/products/${encodeURIComponent(productId)}`,
    {
      method: "PUT",
      body: JSON.stringify(payload),
    }
  );
}

export function adjustStock(productId: string, payload: AdjustStockPayload) {
  return apiFetch<InventoryCommandResponse>(
    `/api/inventory/products/${encodeURIComponent(productId)}/stock`,
    {
      method: "PATCH",
      body: JSON.stringify(payload),
    }
  );
}

export function changeProductStatus(
  productId: string,
  payload: ChangeProductStatusPayload
) {
  return apiFetch<InventoryCommandResponse>(
    `/api/inventory/products/${encodeURIComponent(productId)}/status`,
    {
      method: "PATCH",
      body: JSON.stringify(payload),
    }
  );
}
