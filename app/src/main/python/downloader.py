import os
import yt_dlp

def get_info(url):
    ydl_opts = {'quiet': True, 'no_warnings': True}
    with yt_dlp.YoutubeDL(ydl_opts) as ydl:
        info = ydl.extract_info(url, download=False)
        return info.get('title', 'Video Ready')

def download_media(url, mode, out_dir):
    os.makedirs(out_dir, exist_ok=True)
    if mode == "mp3":
        fmt = "bestaudio/best"
    elif mode == "720":
        fmt = "best[height<=720][ext=mp4]/best[ext=mp4]/best"
    else:
        fmt = "best[ext=mp4]/best"

    ydl_opts = {
        'format': fmt,
        'outtmpl': os.path.join(out_dir, '%(title).80s.%(ext)s'),
        'noplaylist': False,
        'ignoreerrors': True,
        'quiet': True
    }
    with yt_dlp.YoutubeDL(ydl_opts) as ydl:
        ydl.download([url])
    return "DONE"
