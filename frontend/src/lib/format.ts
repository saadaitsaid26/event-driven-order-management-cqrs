import type { OrderStatus, ProductStatus } from "@/types/api";

const currencyFormatter = new Intl.NumberFormat("fr-FR", {
  style: "currency",
  currency: "EUR",
  minimumFractionDigits: 2,
  maximumFractionDigits: 2,
});

export function formatCurrency(amount: number, currency = "EUR"): string {
  if (currency === "EUR") {
    return currencyFormatter.format(amount);
  }
  return new Intl.NumberFormat("fr-FR", {
    style: "currency",
    currency,
    minimumFractionDigits: 2,
  }).format(amount);
}

export function formatDate(value: string | null | undefined): string {
  if (!value) return "—";
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return value;
  return new Intl.DateTimeFormat("fr-FR", {
    year: "numeric",
    month: "short",
    day: "2-digit",
  }).format(date);
}

export function formatDateTime(value: string | null | undefined): string {
  if (!value) return "—";
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return value;
  return new Intl.DateTimeFormat("fr-FR", {
    year: "numeric",
    month: "short",
    day: "2-digit",
    hour: "2-digit",
    minute: "2-digit",
    second: "2-digit",
  }).format(date);
}

export function formatWindowTime(value: string | null | undefined): string {
  if (!value) return "—";
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return value;
  return new Intl.DateTimeFormat("fr-FR", {
    hour: "2-digit",
    minute: "2-digit",
    second: "2-digit",
  }).format(date);
}

export const PRODUCT_STATUS_META: Record<
  ProductStatus,
  { label: string; badgeClass: string }
> = {
  AVAILABLE: {
    label: "Disponible",
    badgeClass: "bg-emerald-50 text-emerald-700 border-emerald-200",
  },
  OUT_OF_STOCK: {
    label: "Rupture",
    badgeClass: "bg-amber-50 text-amber-700 border-amber-200",
  },
  IN_PRODUCTION: {
    label: "Production",
    badgeClass: "bg-sky-50 text-sky-700 border-sky-200",
  },
  DISCONTINUED: {
    label: "Abandonné",
    badgeClass: "bg-slate-100 text-slate-600 border-slate-200",
  },
};

export const ORDER_STATUS_META: Record<
  OrderStatus,
  { label: string; badgeClass: string }
> = {
  CREATED: {
    label: "Créée",
    badgeClass: "bg-slate-100 text-slate-700 border-slate-200",
  },
  ACTIVATED: {
    label: "Activée",
    badgeClass: "bg-blue-50 text-blue-700 border-blue-200",
  },
  ABANDONED: {
    label: "Abandonnée",
    badgeClass: "bg-rose-50 text-rose-700 border-rose-200",
  },
  IN_PREPARATION: {
    label: "En préparation",
    badgeClass: "bg-amber-50 text-amber-700 border-amber-200",
  },
  SHIPPED: {
    label: "Expédiée",
    badgeClass: "bg-indigo-50 text-indigo-700 border-indigo-200",
  },
  DELIVERED: {
    label: "Livrée",
    badgeClass: "bg-emerald-50 text-emerald-700 border-emerald-200",
  },
};
