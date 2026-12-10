import pathlib, subprocess, threading, queue, time, sys
root=pathlib.Path.cwd()
run=root/"run"
run.mkdir(exist_ok=True)
(run/"eula.txt").write_text("eula=true\n")
(run/"server.properties").write_text("server-port=25575\nserver-ip=127.0.0.1\nview-distance=2\nsimulation-distance=2\nlevel-type=minecraft:flat\nspawn-protection=0\n")
proc=subprocess.Popen(["gradle","--no-daemon","--console=plain","runServer"],stdin=subprocess.PIPE,stdout=subprocess.PIPE,stderr=subprocess.STDOUT,text=True,bufsize=1)
q=queue.Queue()
def read():
    for line in proc.stdout:
        print(line,end="",flush=True)
        q.put(line)
    q.put(None)
threading.Thread(target=read,daemon=True).start()
def until(mark,timeout):
    end=time.monotonic()+timeout
    while time.monotonic()<end:
        try: line=q.get(timeout=min(1,max(.01,end-time.monotonic())))
        except queue.Empty: continue
        if line is None: raise RuntimeError("Server exited before "+mark)
        if mark in line:return
    raise TimeoutError(mark)
try:
    until("Done (",240)
    proc.stdin.write("bliss selftest\n");proc.stdin.flush()
    until("BLISS_SELFTEST_OK",30)
    proc.stdin.write("stop\n");proc.stdin.flush()
    if proc.wait(timeout=90)!=0:raise RuntimeError("Nonzero server exit")
finally:
    if proc.poll() is None:proc.kill()
