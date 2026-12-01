import asyncio
async def pipe(r,w):
    try:
        while (d:=await r.read(65536)): w.write(d); await w.drain()
    except Exception: pass
    finally:
        try: w.close()
        except Exception: pass
async def h(r,w):
    try: ur,uw=await asyncio.open_connection('127.0.0.1',43383)
    except Exception: w.close(); return
    await asyncio.gather(pipe(r,uw),pipe(ur,w))
async def main():
    s=await asyncio.start_server(h,'0.0.0.0',3128); await s.serve_forever()
asyncio.run(main())
