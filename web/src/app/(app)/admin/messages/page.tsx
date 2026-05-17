"use client";

import { useState } from "react";
import { useQuery, useMutation } from "@tanstack/react-query";
import { useAuthStore } from "@/store/auth-store";
import { getChatRooms, getOrCreatePartnerAdminRoom, getMessages, sendMessage } from "@/lib/api/bookings";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { cn } from "@/lib/utils";

export default function AdminMessagesPage() {
  const isAdmin = useAuthStore((s) => s.hasRole("ADMIN"));
  const [roomId, setRoomId] = useState<string | null>(null);
  const [text, setText] = useState("");

  const { data: rooms, isError: roomsError } = useQuery({
    queryKey: ["admin-chat-rooms"],
    queryFn: () => getChatRooms(),
    enabled: isAdmin,
    retry: false,
  });

  const { data: messages, refetch } = useQuery({
    queryKey: ["admin-messages", roomId],
    queryFn: () => getMessages(roomId!),
    enabled: !!roomId && isAdmin,
  });

  const openPartner = useMutation({
    mutationFn: () => getOrCreatePartnerAdminRoom(),
    onSuccess: (res) => setRoomId(res.data!.id),
  });

  const send = useMutation({
    mutationFn: () => sendMessage(roomId!, text),
    onSuccess: () => {
      setText("");
      refetch();
    },
  });

  if (!isAdmin) return <p className="text-danger">Admin access required</p>;

  const roomList = rooms?.data ?? [];
  const msgs = messages?.data?.content ?? [];

  return (
    <div>
      <h1 className="font-display text-2xl font-semibold text-primary">Messaging center</h1>
      <p className="text-sm text-text-secondary">Partner ↔ Admin conversations</p>
      {roomsError && (
        <p className="mt-2 rounded-lg border border-amber-500/30 bg-amber-500/10 px-3 py-2 text-sm text-amber-800">
          Start booking-service on port 8083 to load chat rooms.
        </p>
      )}
      <div className="mt-6 flex h-[calc(100vh-12rem)] min-h-[400px] overflow-hidden rounded-[14px] border border-border">
        <aside className="w-72 shrink-0 border-r border-border bg-surface p-4">
          <Button className="w-full" size="sm" onClick={() => openPartner.mutate()}>
            New partner thread
          </Button>
          <ul className="mt-4 space-y-1 overflow-y-auto">
            {roomList.map((r) => (
              <li key={r.id}>
                <button
                  type="button"
                  onClick={() => setRoomId(r.id)}
                  className={cn(
                    "w-full rounded-[10px] px-3 py-2 text-left text-sm",
                    roomId === r.id ? "bg-primary/8 text-primary" : "text-text-secondary hover:bg-background"
                  )}
                >
                  <p className="font-medium">{r.title ?? "Partner chat"}</p>
                  {r.unreadCount > 0 && <span className="text-xs text-accent">{r.unreadCount} new</span>}
                </button>
              </li>
            ))}
          </ul>
        </aside>
        <section className="flex flex-1 flex-col bg-background">
          {!roomId ? (
            <p className="m-auto text-text-secondary">Select a conversation</p>
          ) : (
            <>
              <div className="flex-1 space-y-3 overflow-y-auto p-4">
                <p className="text-center text-xs text-text-secondary">— System: Partner application approved —</p>
                {msgs.map((m) => (
                  <div
                    key={m.id}
                    className={cn(
                      "max-w-[80%] rounded-[12px] p-3 text-sm",
                      m.senderId ? "ml-auto bg-accent/15 text-primary" : "bg-surface text-text-secondary"
                    )}
                  >
                    {m.content}
                    <p className="mt-1 text-[10px] opacity-70">{new Date(m.createdAt).toLocaleString()}</p>
                  </div>
                ))}
              </div>
              <div className="flex gap-2 border-t border-border p-4">
                <Input value={text} onChange={(e) => setText(e.target.value)} placeholder="Message partner…" />
                <Button onClick={() => send.mutate()} disabled={!text.trim()}>Send</Button>
              </div>
            </>
          )}
        </section>
      </div>
    </div>
  );
}
