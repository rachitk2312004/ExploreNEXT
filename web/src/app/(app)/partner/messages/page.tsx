"use client";

import { useState } from "react";
import { useQuery, useMutation } from "@tanstack/react-query";
import Link from "next/link";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import {
  getPartnerChats,
  getOrCreatePartnerAdminChat,
  getPartnerChatMessages,
  sendPartnerChatMessage,
} from "@/lib/api/partner";

export default function PartnerMessagesPage() {
  const [roomId, setRoomId] = useState<string | null>(null);
  const [text, setText] = useState("");

  const { data: rooms, refetch: refetchRooms } = useQuery({
    queryKey: ["partner-chats"],
    queryFn: () => getPartnerChats(),
  });

  const { data: messages, refetch } = useQuery({
    queryKey: ["partner-messages", roomId],
    queryFn: () => getPartnerChatMessages(roomId!),
    enabled: !!roomId,
  });

  const openAdminChat = useMutation({
    mutationFn: () => getOrCreatePartnerAdminChat(),
    onSuccess: (res) => {
      setRoomId(res.data!.id);
      void refetchRooms();
    },
  });

  const send = useMutation({
    mutationFn: () => sendPartnerChatMessage(roomId!, text),
    onSuccess: () => {
      setText("");
      void refetch();
      void refetchRooms();
    },
  });

  const roomList = rooms?.data ?? [];
  const msgs = messages?.data?.content ?? [];

  return (
    <div className="mx-auto flex max-w-5xl gap-4 pb-8">
      <aside className="glass w-64 shrink-0 rounded-xl p-4">
        <h2 className="font-semibold text-primary">Chats</h2>
        <Button className="mt-4 w-full" size="sm" onClick={() => openAdminChat.mutate()} disabled={openAdminChat.isPending}>
          Message admin
        </Button>
        <ul className="mt-4 space-y-2">
          {roomList.map((r) => (
            <li key={r.id}>
              <button
                type="button"
                onClick={() => setRoomId(r.id)}
                className={`w-full rounded-lg px-3 py-2 text-left text-sm ${roomId === r.id ? "bg-accent/30 text-white" : "text-text-secondary hover:bg-background"}`}
              >
                <span className="block font-medium">{r.title ?? "Chat"}</span>
                {r.lastMessage && (
                  <span className="block truncate text-xs opacity-70">{r.lastMessage}</span>
                )}
                {r.unreadCount > 0 && <span className="text-xs text-orange-400">({r.unreadCount} unread)</span>}
              </button>
            </li>
          ))}
        </ul>
        <Link href="/partner/dashboard" className="mt-6 block text-xs link-accent">
          ← Dashboard
        </Link>
      </aside>

      <section className="glass flex min-h-[400px] flex-1 flex-col rounded-xl p-4">
        {!roomId ? (
          <p className="text-text-secondary">Select or start a chat with admin support.</p>
        ) : (
          <>
            <div className="flex-1 space-y-3 overflow-y-auto">
              {msgs.length === 0 && <p className="text-sm text-text-secondary">No messages yet.</p>}
              {msgs.map((m) => (
                <div key={m.id} className="rounded-lg bg-background p-3 text-sm text-text-primary">
                  <p>{m.content}</p>
                  <p className="mt-1 text-xs text-text-secondary">{new Date(m.createdAt).toLocaleString()}</p>
                </div>
              ))}
            </div>
            <div className="mt-4 flex gap-2">
              <Input value={text} onChange={(e) => setText(e.target.value)} placeholder="Type a message..." />
              <Button onClick={() => send.mutate()} disabled={!text.trim() || send.isPending}>
                Send
              </Button>
            </div>
          </>
        )}
      </section>
    </div>
  );
}
