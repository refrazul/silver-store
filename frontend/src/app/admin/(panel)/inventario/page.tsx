import { InventoryView } from "@/components/inventory/InventoryView";

export default async function InventoryPage({ searchParams }: PageProps<"/admin/inventario">) {
  const sp = await searchParams;
  return <InventoryView initialLowStock={Boolean(sp.lowStock)} />;
}
