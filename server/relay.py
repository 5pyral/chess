#!/usr/bin/env python3
"""Tiny room relay for Chess internet games.

This process is not hosted by the Android release. Run it on a machine both
players can reach, then enter that host, port 47474, and a shared room code.

Protocol: each client sends one JSON line {"t":"join","room":"...","name":"..."}.
After two clients share a room, every later line is forwarded to the other client.
"""

from __future__ import annotations

import socket
import threading

HOST = "0.0.0.0"
PORT = 47474
rooms: dict[str, list[socket.socket]] = {}
lock = threading.Lock()


def send(sock: socket.socket, line: str) -> None:
    sock.sendall((line.rstrip() + "\n").encode())


def handle(sock: socket.socket) -> None:
    reader = sock.makefile("r")
    room = None
    try:
        first = reader.readline()
        if not first:
            return
        # Very small parse: look for "room":"..."
        marker = '"room"'
        if marker not in first:
            send(sock, '{"t":"error","message":"first message must join a room"}')
            return
        room = first.split('"room"', 1)[1].split(":", 1)[1].split('"', 2)[1]
        with lock:
            peers = rooms.setdefault(room, [])
            if len(peers) >= 2:
                send(sock, '{"t":"error","message":"room is full"}')
                return
            peers.append(sock)
            paired = len(peers) == 2
        send(sock, '{"t":"waiting"}' if not paired else '{"t":"paired"}')
        if paired:
            other = rooms[room][0]
            send(other, '{"t":"paired"}')
            send(sock, '{"t":"hello","name":"opponent"}')
            send(other, '{"t":"hello","name":"opponent"}')
        while True:
            line = reader.readline()
            if not line:
                break
            with lock:
                peers = list(rooms.get(room, []))
            for peer in peers:
                if peer is not sock:
                    send(peer, line)
    finally:
        with lock:
            if room and room in rooms:
                rooms[room] = [peer for peer in rooms[room] if peer is not sock]
                if not rooms[room]:
                    rooms.pop(room, None)
        sock.close()


def main() -> None:
    server = socket.socket(socket.AF_INET, socket.SOCK_STREAM)
    server.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
    server.bind((HOST, PORT))
    server.listen()
    print(f"Chess relay listening on {HOST}:{PORT}", flush=True)
    while True:
        client, _ = server.accept()
        threading.Thread(target=handle, args=(client,), daemon=True).start()


if __name__ == "__main__":
    main()
