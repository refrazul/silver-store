"use client";

import { createContext, useContext } from "react";
import type { Me } from "@/types";

export type Session = { me: Me; can: (permission: string) => boolean; reload: () => Promise<void> };

export const SessionContext = createContext<Session | null>(null);

export function useSession(): Session {
  const s = useContext(SessionContext);
  if (!s) throw new Error("useSession fuera del panel");
  return s;
}
