"""Populate missing public TDLib LFS objects from GitHub's media endpoint."""
import concurrent.futures
import hashlib
import pathlib
import subprocess
import tempfile
import urllib.parse

root = pathlib.Path(__file__).resolve().parents[1] / "tdlib"


def git(*args, **kwargs):
    return subprocess.check_output(["git", *args], cwd=root, **kwargs)


revision = git("rev-parse", "HEAD").decode().strip()


objects = pathlib.Path(git("rev-parse", "--absolute-git-dir").decode().strip()) / "lfs/objects"


def fetch(entry):
    oid, marker, path = entry.split(" ", 2)
    if marker != "-":
        return
    if not path.endswith(".so"):
        raise ValueError(path)
    url = f"https://media.githubusercontent.com/media/TGX-Android/tdlib/{revision}/{urllib.parse.quote(path)}"
    target = objects / oid[:2] / oid[2:4] / oid
    if target.exists():
        return
    target.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(dir=target.parent) as tmp:
        data = pathlib.Path(tmp) / "blob"
        subprocess.run(["curl", "-fsSL", "--retry", "2", url, "-o", data], check=True)
        with data.open("rb") as stream:
            if hashlib.file_digest(stream, "sha256").hexdigest() != oid:
                raise ValueError(f"Unexpected LFS content for {path}")
        data.rename(target)


entries = git("lfs", "ls-files", "--long").decode().splitlines()
with concurrent.futures.ThreadPoolExecutor(max_workers=4) as pool:
    list(pool.map(fetch, entries))
git("lfs", "checkout")
git("lfs", "fsck")
