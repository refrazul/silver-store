import { OrdersView } from "@/components/admin/OrdersView";
import type { OrderStatus } from "@/types";

const VALID = ["PENDING", "CONFIRMED", "PREPARING", "READY", "COMPLETED", "CANCELLED", "EXPIRED"];

export default async function OrdersPage({ searchParams }: PageProps<"/admin/pedidos">) {
  const sp = await searchParams;
  const status = typeof sp.status === "string" && VALID.includes(sp.status) ? (sp.status as OrderStatus) : "";
  return <OrdersView initialStatus={status} />;
}
