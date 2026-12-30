"use client";

import { createContext, useContext, type ReactNode } from "react";
import { useSession } from "./session";
import type { ConversationSummary } from "./types";
import { useLive } from "./useLive";

type Inbox = {
  conversations: ConversationSummary[] | null;
  error: string | null;
  refresh: () => void;
};

const InboxContext = createContext<Inbox | null>(null);

/** One shared poll of the inbox. The queue, the list, the menu counter and "next in line" all read from it. */
export function InboxProvider({ children }: { children: ReactNode }) {
  const { user } = useSession();
  const { data, error, refresh } = useLive<ConversationSummary[]>(user ? "/api/conversations" : null, 5000);
  return <InboxContext.Provider value={{ conversations: data, error, refresh }}>{children}</InboxContext.Provider>;
}

export function useInbox() {
  const inbox = useContext(InboxContext);
  if (!inbox) throw new Error("InboxProvider missing");
  return inbox;
}
