"use client";

import { useState } from "react";
import { useQuery, useMutation } from "@tanstack/react-query";
import Link from "next/link";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { getChatRooms, getOrCreatePartnerAdminRoom, getMessages, sendMessage } from "@/lib/api/bookings";

export default function PartnerMessagesPage() {
  const [roomId, setRoomId] = useState<string | null>(null);
  const [text, setText] = useState("");

  const { data: rooms } = useQuery({
    queryKey: ["chat-rooms"],
    queryFn: () => getChatRooms(),
  });

  const { data: messages, refetch } = useQuery({
    queryKey: ["messages", roomId],
    queryFn: () => getMessages(roomId!),
    enabled: !!roomId,
  });

  const openAdminChat = useMutation({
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

  const roomList = rooms?.data ?? [];
  const msgs = messages?.data?.content ?? [];

  return (
    <div className="mx-auto flex max-w-5xl gap-4 pb-8">
        <aside className="glass w-64 shrink-0 rounded-xl p-4">
          <h2 className="font-semibold text-primary">Chats</h2>
          <Button className="mt-4 w-full" size="sm" onClick={() => openAdminChat.mutate()}>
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
                  {r.title ?? "Chat"} {r.unreadCount > 0 && `(${r.unreadCount})`}
                </button>
              </li>
            ))}
          </ul>
          <Link href="/partner/dashboard" className="mt-6 block text-xs link-accent">← Dashboard</Link>
        </aside>

        <section className="glass flex flex-1 flex-col rounded-xl p-4">
          {!roomId ? (
            <p className="text-text-secondary">Select or start a chat</p>
          ) : (
            <>
              <div className="flex-1 space-y-3 overflow-y-auto">
                {msgs.map((m) => (
                  <div key={m.id} className="rounded-lg bg-background p-3 text-sm text-text-primary">
                    <p>{m.content}</p>
                    <p className="mt-1 text-xs text-text-secondary">{new Date(m.createdAt).toLocaleString()}</p>
                  </div>
                ))}
              </div>
              <div className="mt-4 flex gap-2">
                <Input value={text} onChange={(e) => setText(e.target.value)} placeholder="Type a message..." />
                <Button onClick={() => send.mutate()} disabled={!text.trim()}>Send</Button>
              </div>
            </>
          )}
        </section>
    </div>
  );
}
