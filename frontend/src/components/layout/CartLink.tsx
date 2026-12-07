"use client";

import Link from "next/link";
import { useCart } from "@/hooks/useCart";

export function CartLink() {
  const { count } = useCart();
  return (
    <Link href="/lista" className="cart-link" aria-label={`Mi lista, ${count} piezas`}>
      Mi lista
      {count > 0 && <span className="cart-count">{count}</span>}
    </Link>
  );
}
