"""Presses arrows while the app on the screen is frozen and measures how late the remote answers.
Usage: ci-hang-test.py NAME PIN"""
import asyncio
import json
import sys
import time

import websockets

LIMIT = 3.0


async def main(name, pin):
    async with websockets.connect("ws://127.0.0.1:8765/ws", ping_interval=None, origin="http://127.0.0.1:8765") as ws:
        await ws.send(json.dumps({"t": "auth", "pin": pin}))
        while json.loads(await asyncio.wait_for(ws.recv(), 5)).get("t") != "auth":
            pass
        got = []
        waits = []
        for i in range(12):
            await ws.send(json.dumps({"t": "key", "k": ["DPAD_DOWN", "DPAD_CENTER", "DPAD_UP"][i % 3], "a": "click"}))
            await ws.send(json.dumps({"t": "move", "dx": 5, "dy": 5}))
            asked = time.time()
            await ws.send(json.dumps({"t": "ping"}))
            while True:
                try:
                    m = json.loads(await asyncio.wait_for(ws.recv(), 40))
                except Exception as e:
                    print(f"HANG {name}: no answer, {e!r}")
                    return 1
                got.append(m.get("reason") or m["t"])
                if m["t"] == "pong":
                    break
            waits.append(round(time.time() - asked, 2))
            await asyncio.sleep(0.7)
        print(f"HANG {name}: slowest answer {max(waits)} s, all {waits}, got {sorted(set(got))}")
        return 0 if max(waits) < LIMIT else 1


sys.exit(asyncio.run(main(sys.argv[1], sys.argv[2])))
