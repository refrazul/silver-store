"use client";

import { useCallback, useSyncExternalStore } from "react";
import type { CartItem } from "@/types";

/** "Mi lista": productos seleccionados, guardados en el navegador hasta enviar la solicitud. */
const KEY = "silverstore.cart.v1";
const EMPTY: CartItem[] = [];
const listeners = new Set<() => void>();
let cache: CartItem[] | null = null;

function read(): CartItem[] {
  if (cache) return cache;
  try {
    cache = JSON.parse(localStorage.getItem(KEY) ?? "[]") as CartItem[];
  } catch {
    cache = [];
  }
  return cache;
}

function write(items: CartItem[]) {
  cache = items;
  localStorage.setItem(KEY, JSON.stringify(items));
  listeners.forEach((l) => l());
}

function subscribe(listener: () => void) {
  listeners.add(listener);
  const onStorage = (e: StorageEvent) => {
    if (e.key === KEY) {
      cache = null;
      listener();
    }
  };
  window.addEventListener("storage", onStorage);
  return () => {
    listeners.delete(listener);
    window.removeEventListener("storage", onStorage);
  };
}

export function useCart() {
  const items = useSyncExternalStore(subscribe, read, () => EMPTY);

  const add = useCallback((item: CartItem) => {
    const current = read();
    const existing = current.find((i) => i.variantId === item.variantId);
    if (existing) {
      write(current.map((i) => i.variantId === item.variantId
        ? { ...i, quantity: Math.min(i.quantity + item.quantity, item.maxAvailable), maxAvailable: item.maxAvailable }
        : i));
    } else {
      write([...current, { ...item, quantity: Math.min(item.quantity, item.maxAvailable) }]);
    }
  }, []);

  const setQuantity = useCallback((variantId: number, quantity: number) => {
    write(read()
      .map((i) => (i.variantId === variantId ? { ...i, quantity: Math.max(0, Math.min(quantity, i.maxAvailable)) } : i))
      .filter((i) => i.quantity > 0));
  }, []);

  const clear = useCallback(() => write([]), []);

  const count = items.reduce((s, i) => s + i.quantity, 0);
  const total = items.reduce((s, i) => s + i.quantity * i.unitPrice, 0);
  return { items, add, setQuantity, clear, count, total };
}
